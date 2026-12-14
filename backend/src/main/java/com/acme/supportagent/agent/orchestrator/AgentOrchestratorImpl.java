package com.acme.supportagent.agent.orchestrator;

import com.acme.supportagent.agent.confirmation.PendingAction;
import com.acme.supportagent.agent.confirmation.PendingActionService;
import com.acme.supportagent.agent.confirmation.PendingActionStatus;
import com.acme.supportagent.agent.conversation.ConversationService;
import com.acme.supportagent.agent.dto.AgentStatus;
import com.acme.supportagent.agent.dto.PendingActionDto;
import com.acme.supportagent.agent.dto.ToolExecutionDto;
import com.acme.supportagent.common.exception.InvalidActionStateException;
import com.acme.supportagent.config.AgentProperties;
import com.acme.supportagent.llm.LlmClient;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;
import com.acme.supportagent.llm.model.StopReason;
import com.acme.supportagent.llm.model.ToolCall;
import com.acme.supportagent.llm.model.ToolResultPart;
import com.acme.supportagent.tool.AgentTool;
import com.acme.supportagent.tool.ToolInputException;
import com.acme.supportagent.tool.ToolRegistry;
import com.acme.supportagent.tool.ToolResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * THE AGENT LOOP.
 *
 *   history += user message
 *   repeat (max N times):
 *       response = LLM(system prompt, history, tool definitions)
 *       history += response
 *       if the model is done           -> return its answer          (COMPLETED)
 *       for each requested tool call:
 *           unknown / invalid           -> error result for the model
 *           needs human confirmation    -> park it, return to the UI  (AWAITING_CONFIRMATION)
 *           otherwise                   -> run it (with timeout)
 *       history += all tool results
 *   limit reached                       -> stop safely               (FAILED)
 *
 * Deliberately NOT @Transactional: an LLM call can take many seconds and must not hold a DB transaction.
 * Each service call below runs in its own short transaction.
 */
@Service
public class AgentOrchestratorImpl implements AgentOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AgentOrchestratorImpl.class);

    static final String DECLINED_MESSAGE =
            "The user declined this action. Nothing was created. Do not retry unless the user asks again.";
    static final String SUPERSEDED_MESSAGE =
            "The user did not confirm this action and sent a new message instead. Nothing was created.";

    private final LlmClient llmClient;
    private final ToolRegistry toolRegistry;
    private final ConversationService conversationService;
    private final PendingActionService pendingActionService;
    private final SystemPromptProvider systemPromptProvider;
    private final AgentProperties properties;
    private final ExecutorService toolExecutor;
    private final ObjectMapper objectMapper;

    public AgentOrchestratorImpl(LlmClient llmClient, ToolRegistry toolRegistry,
                                 ConversationService conversationService,
                                 PendingActionService pendingActionService,
                                 SystemPromptProvider systemPromptProvider, AgentProperties properties,
                                 ExecutorService toolExecutor, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.toolRegistry = toolRegistry;
        this.conversationService = conversationService;
        this.pendingActionService = pendingActionService;
        this.systemPromptProvider = systemPromptProvider;
        this.properties = properties;
        this.toolExecutor = toolExecutor;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ entry points

    @Override
    public AgentTurnResult handleUserMessage(String conversationId, String message) {
        String convId;
        if (conversationId == null) {
            convId = conversationService.createConversation();
            log.info("Started conversation {}", convId);
        } else {
            convId = conversationId;
            conversationService.requireExists(convId);
        }

        List<ToolExecutionDto> executions = new ArrayList<ToolExecutionDto>();

        // An unanswered confirmation card + a new message = the user moved on. Close the open tool call
        // so the history stays valid (every tool call must get a result).
        Optional<PendingAction> open = pendingActionService.findPending(convId);
        if (open.isPresent()) {
            PendingAction action = pendingActionService.claim(open.get().getId(), PendingActionStatus.SUPERSEDED);
            List<ToolResultPart> results = pendingActionService.readSiblingResults(action);
            results.add(new ToolResultPart(action.getToolCallId(), errorJson(SUPERSEDED_MESSAGE), true));
            conversationService.append(convId, LlmMessage.toolResults(results));
            executions.add(new ToolExecutionDto(action.getToolName(), ToolExecutionDto.Status.DECLINED,
                    "Not confirmed: " + action.getSummary(), 0));
        }

        conversationService.append(convId, LlmMessage.userText(message.trim()));
        return runLoop(convId, executions);
    }

    @Override
    public AgentTurnResult confirmAction(String actionId) {
        // claim() commits CONFIRMED before the tool runs: a double click gets HTTP 409, not two tickets.
        PendingAction action = pendingActionService.claim(actionId, PendingActionStatus.CONFIRMED);
        AgentTool tool = toolRegistry.find(action.getToolName())
                .orElseThrow(() -> new InvalidActionStateException("Tool " + action.getToolName() + " no longer exists"));

        // Execute the STORED input that the human saw - not anything newly generated by the model.
        ToolCall call = new ToolCall(action.getToolCallId(), action.getToolName(), pendingActionService.readInput(action));
        List<ToolExecutionDto> executions = new ArrayList<ToolExecutionDto>();
        ToolResultPart result = executeTool(tool, call, executions);
        log.info("Action {} confirmed by user; tool {} success={}", actionId, tool.name(), !result.isError());

        List<ToolResultPart> results = pendingActionService.readSiblingResults(action);
        results.add(result);
        conversationService.append(action.getConversationId(), LlmMessage.toolResults(results));
        return runLoop(action.getConversationId(), executions);
    }

    @Override
    public AgentTurnResult rejectAction(String actionId) {
        PendingAction action = pendingActionService.claim(actionId, PendingActionStatus.REJECTED);
        log.info("Action {} rejected by user", actionId);

        List<ToolResultPart> results = pendingActionService.readSiblingResults(action);
        results.add(new ToolResultPart(action.getToolCallId(), errorJson(DECLINED_MESSAGE), true));
        conversationService.append(action.getConversationId(), LlmMessage.toolResults(results));

        List<ToolExecutionDto> executions = new ArrayList<ToolExecutionDto>();
        executions.add(new ToolExecutionDto(action.getToolName(), ToolExecutionDto.Status.DECLINED,
                "Cancelled: " + action.getSummary(), 0));
        return runLoop(action.getConversationId(), executions);
    }

    @Override
    public void clearConversation(String conversationId) {
        conversationService.requireExists(conversationId);
        pendingActionService.deleteForConversation(conversationId);
        conversationService.delete(conversationId);
        log.info("Cleared conversation {}", conversationId);
    }

    // ------------------------------------------------------------------ the loop

    private AgentTurnResult runLoop(String convId, List<ToolExecutionDto> executions) {
        int maxIterations = properties.getMaxIterations();

        for (int iteration = 1; iteration <= maxIterations; iteration++) {
            List<LlmMessage> history = conversationService.loadHistory(convId);
            LlmRequest request = new LlmRequest(systemPromptProvider.systemPrompt(), history,
                    toolRegistry.definitions());

            long start = System.currentTimeMillis();
            LlmResponse response = llmClient.chat(request);
            log.info("Iteration {}/{}: LLM stopReason={} toolCalls={} ({} ms)", iteration, maxIterations,
                    response.getStopReason(), response.getToolCalls().size(), System.currentTimeMillis() - start);

            LlmMessage assistantMessage = response.getAssistantMessage();
            assistantMessage.setProvider(llmClient.providerName());
            conversationService.append(convId, assistantMessage);

            // 1) The model is done -> final answer.
            if (response.getStopReason() != StopReason.TOOL_USE || response.getToolCalls().isEmpty()) {
                return new AgentTurnResult(convId, AgentStatus.COMPLETED, finalReply(response), executions, null);
            }

            // 2) The model wants tools.
            List<ToolResultPart> results = new ArrayList<ToolResultPart>();
            ToolCall confirmationCall = null;
            AgentTool confirmationTool = null;
            List<ToolCall> calls = response.getToolCalls();

            for (int i = 0; i < calls.size(); i++) {
                ToolCall call = calls.get(i);

                if (i >= properties.getMaxToolCallsPerResponse()) {
                    results.add(errorResult(call, "Too many tool calls in one step; this call was skipped."));
                    continue;
                }
                Optional<AgentTool> found = toolRegistry.find(call.getName());
                if (!found.isPresent()) {
                    log.warn("Model requested unknown tool '{}'", call.getName());
                    results.add(errorResult(call, "Unknown tool '" + call.getName() + "'. Use only the tools provided."));
                    executions.add(new ToolExecutionDto(String.valueOf(call.getName()),
                            ToolExecutionDto.Status.ERROR, "Unknown tool rejected", 0));
                    continue;
                }
                AgentTool tool = found.get();
                try {
                    tool.validateInput(call.getInput());
                } catch (ToolInputException e) {
                    log.warn("Invalid input for tool {}: {}", tool.name(), e.getMessage());
                    results.add(errorResult(call, "Invalid input: " + e.getMessage()));
                    executions.add(new ToolExecutionDto(tool.name(), ToolExecutionDto.Status.ERROR,
                            "Invalid input rejected", 0));
                    continue;
                }

                if (tool.requiresConfirmation()) {
                    if (confirmationCall != null) {
                        results.add(errorResult(call,
                                "Only one action needing user approval can be proposed at a time."));
                    } else {
                        confirmationCall = call;     // park it - do NOT execute
                        confirmationTool = tool;
                    }
                    continue;
                }

                results.add(executeTool(tool, call, executions));
            }

            // 3) A side-effecting action was requested -> stop and ask the human.
            if (confirmationCall != null) {
                String summary = confirmationTool.describeAction(confirmationCall.getInput());
                PendingAction action = pendingActionService.create(convId, confirmationCall, results, summary);
                log.info("Action {} ({}) awaiting user confirmation", action.getId(), action.getToolName());
                executions.add(new ToolExecutionDto(confirmationTool.name(),
                        ToolExecutionDto.Status.AWAITING_CONFIRMATION, summary, 0));
                String reply = response.getText().trim().isEmpty()
                        ? "I've prepared this for you. Please review it and confirm."
                        : response.getText();
                PendingActionDto dto = new PendingActionDto(action.getId(), action.getToolName(), summary,
                        confirmationCall.getInput());
                return new AgentTurnResult(convId, AgentStatus.AWAITING_CONFIRMATION, reply, executions, dto);
            }

            // 4) Give all results back to the model and loop again.
            conversationService.append(convId, LlmMessage.toolResults(results));
        }

        // 5) Safety net: the model kept calling tools. Stop instead of looping (and billing) forever.
        log.warn("Conversation {} hit the iteration limit of {}", convId, maxIterations);
        return new AgentTurnResult(convId, AgentStatus.FAILED,
                "Sorry, I couldn't complete that request. Please rephrase it or ask me to create a support ticket.",
                executions, null);
    }

    // ------------------------------------------------------------------ helpers

    /** Runs one tool with a timeout. Never throws: every failure becomes an error result for the model. */
    private ToolResultPart executeTool(final AgentTool tool, final ToolCall call, List<ToolExecutionDto> executions) {
        long start = System.currentTimeMillis();
        final Map<String, String> mdc = MDC.getCopyOfContextMap();
        Future<ToolResult> future = toolExecutor.submit(new Callable<ToolResult>() {
            @Override
            public ToolResult call() {
                if (mdc != null) {
                    MDC.setContextMap(mdc);    // keep the correlation id in the tool thread's logs
                }
                try {
                    return tool.execute(call.getInput());
                } finally {
                    MDC.clear();
                }
            }
        });

        ToolResultPart part;
        ToolExecutionDto.Status status;
        String summary;
        try {
            ToolResult result = future.get(properties.getToolTimeoutSeconds(), TimeUnit.SECONDS);
            part = new ToolResultPart(call.getId(), result.getContent(), !result.isSuccess());
            status = result.isSuccess() ? ToolExecutionDto.Status.SUCCESS : ToolExecutionDto.Status.ERROR;
            summary = result.getSummary();
        } catch (TimeoutException e) {
            future.cancel(true);
            log.error("Tool {} timed out after {} s", tool.name(), properties.getToolTimeoutSeconds());
            part = errorResult(call, "The tool timed out. Tell the user to try again later.");
            status = ToolExecutionDto.Status.ERROR;
            summary = "Timed out";
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof ToolInputException) {
                part = errorResult(call, "Invalid input: " + cause.getMessage());
            } else {
                // Log the real error; tell the model only that it failed (no stack traces / internals).
                log.error("Tool {} failed", tool.name(), cause);
                part = errorResult(call, "The tool failed due to an internal error.");
            }
            status = ToolExecutionDto.Status.ERROR;
            summary = "Failed";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            part = errorResult(call, "The tool was interrupted.");
            status = ToolExecutionDto.Status.ERROR;
            summary = "Interrupted";
        }
        long duration = System.currentTimeMillis() - start;
        log.info("Tool {} finished: status={} ({} ms)", tool.name(), status, duration);
        executions.add(new ToolExecutionDto(tool.name(), status, summary, duration));
        return part;
    }

    private String finalReply(LlmResponse response) {
        String text = response.getText().trim();
        if (response.getStopReason() == StopReason.REFUSAL) {
            return "I'm sorry, I can't help with that request. I can search our FAQ, check a ticket, "
                    + "or create a support ticket for you.";
        }
        if (text.isEmpty()) {
            return "Sorry, I don't have an answer for that. Could you rephrase your question?";
        }
        if (response.getStopReason() == StopReason.MAX_TOKENS) {
            return text + "\n\n(My answer was cut short. Ask me to continue if you need more.)";
        }
        return text;
    }

    private ToolResultPart errorResult(ToolCall call, String message) {
        return new ToolResultPart(call.getId(), errorJson(message), true);
    }

    private String errorJson(String message) {
        try {
            return objectMapper.writeValueAsString(Collections.singletonMap("error", message));
        } catch (JsonProcessingException e) {
            return "{\"error\":\"internal error\"}";
        }
    }
}
