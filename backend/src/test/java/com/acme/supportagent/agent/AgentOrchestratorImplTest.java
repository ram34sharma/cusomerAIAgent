package com.acme.supportagent.agent;

import com.acme.supportagent.agent.dto.AgentStatus;
import com.acme.supportagent.agent.dto.ToolExecutionDto;
import com.acme.supportagent.agent.orchestrator.AgentOrchestrator;
import com.acme.supportagent.agent.orchestrator.AgentTurnResult;
import com.acme.supportagent.agent.conversation.ConversationService;
import com.acme.supportagent.llm.LlmClient;
import com.acme.supportagent.llm.model.ContentPart;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;
import com.acme.supportagent.llm.model.LlmRole;
import com.acme.supportagent.llm.model.StopReason;
import com.acme.supportagent.llm.model.ToolCall;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Drives the real orchestrator with a scripted (Mockito) LLM to test the loop's guard rails. */
@SpringBootTest(properties = {"agent.llm.provider=mock", "agent.max-iterations=3"})
class AgentOrchestratorImplTest {

    @MockBean LlmClient llmClient;
    @Autowired AgentOrchestrator orchestrator;
    @Autowired ConversationService conversationService;

    @Test
    void stopsAfterMaxIterationsWhenModelNeverFinishes() {
        when(llmClient.providerName()).thenReturn("scripted");
        when(llmClient.chat(any(LlmRequest.class)))
                .thenAnswer(inv -> toolUse(new ToolCall("c" + System.nanoTime(), "search_faq",
                        input("query", "password"))));

        AgentTurnResult result = orchestrator.handleUserMessage(null, "loop forever please");

        assertThat(result.getStatus()).isEqualTo(AgentStatus.FAILED);
        verify(llmClient, times(3)).chat(any(LlmRequest.class));   // agent.max-iterations=3
    }

    @Test
    void unknownToolIsRejectedAndModelGetsAnError() {
        when(llmClient.providerName()).thenReturn("scripted");
        when(llmClient.chat(any(LlmRequest.class)))
                .thenReturn(toolUse(new ToolCall("c1", "delete_all_tickets", input("confirm", "yes"))))
                .thenReturn(endTurn("I can't do that."));

        AgentTurnResult result = orchestrator.handleUserMessage(null, "delete everything");

        assertThat(result.getStatus()).isEqualTo(AgentStatus.COMPLETED);
        assertThat(result.getToolExecutions()).hasSize(1);
        assertThat(result.getToolExecutions().get(0).getStatus()).isEqualTo(ToolExecutionDto.Status.ERROR);

        // The second LLM call must contain an error tool_result for call c1.
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeastOnce()).chat(captor.capture());
        List<LlmMessage> history = conversationService.loadHistory(result.getConversationId());
        LlmMessage toolResults = history.get(2);
        assertThat(toolResults.getRole()).isEqualTo(LlmRole.USER);
        assertThat(toolResults.getParts().get(0).getToolResult().isError()).isTrue();
        assertThat(toolResults.getParts().get(0).getToolResult().getContent()).contains("Unknown tool");
    }

    @Test
    void invalidToolInputIsRejectedBeforeExecution() {
        when(llmClient.providerName()).thenReturn("scripted");
        when(llmClient.chat(any(LlmRequest.class)))
                .thenReturn(toolUse(new ToolCall("c1", "check_ticket_status", input("ticketId", "1; DROP TABLE tickets"))))
                .thenReturn(endTurn("Please give me a valid ticket ID."));

        AgentTurnResult result = orchestrator.handleUserMessage(null, "check my ticket");

        assertThat(result.getStatus()).isEqualTo(AgentStatus.COMPLETED);
        assertThat(result.getToolExecutions().get(0).getSummary()).isEqualTo("Invalid input rejected");
    }

    // --- helpers -----------------------------------------------------------------

    private static Map<String, Object> input(String key, Object value) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put(key, value);
        return m;
    }

    private static LlmResponse toolUse(ToolCall call) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        parts.add(ContentPart.toolCall(call));
        return new LlmResponse(StopReason.TOOL_USE, new LlmMessage(LlmRole.ASSISTANT, parts));
    }

    private static LlmResponse endTurn(String text) {
        return new LlmResponse(StopReason.END_TURN, new LlmMessage(LlmRole.ASSISTANT,
                new ArrayList<ContentPart>(Collections.singletonList(ContentPart.text(text)))));
    }
}
