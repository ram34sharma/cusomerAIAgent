package com.acme.supportagent.llm.anthropic;

import com.acme.supportagent.common.exception.LlmUnavailableException;
import com.acme.supportagent.config.LlmProperties;
import com.acme.supportagent.llm.LlmClient;
import com.acme.supportagent.llm.model.ContentPart;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;
import com.acme.supportagent.llm.model.LlmRole;
import com.acme.supportagent.llm.model.StopReason;
import com.acme.supportagent.llm.model.ToolCall;
import com.acme.supportagent.llm.model.ToolDefinition;
import com.acme.supportagent.llm.model.ToolResultPart;
import com.anthropic.client.AnthropicClient;
import com.anthropic.core.JsonValue;
import com.anthropic.core.ObjectMappers;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaContentBlock;
import com.anthropic.models.beta.messages.BetaContentBlockParam;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaMessageParam;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlockParam;
import com.anthropic.models.beta.messages.BetaTool;
import com.anthropic.models.beta.messages.BetaToolResultBlockParam;
import com.anthropic.models.beta.messages.BetaToolUseBlock;
import com.anthropic.models.beta.messages.BetaToolUseBlockParam;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Claude implementation of LlmClient, using the official Anthropic Java SDK (Messages API, tool use).
 * This is the ONLY class that knows Anthropic's types; swapping providers means writing another
 * LlmClient, not touching the orchestrator or the tools.
 *
 * Two Claude-specific details handled here:
 *  1. Claude thinks before answering, and the API requires its assistant turns (including thinking
 *     blocks) to be sent back unchanged. We store the exact assistant message as JSON in
 *     LlmMessage.providerPayload and replay it.
 *  2. Server-side refusal fallbacks are enabled by default (agent.llm.fallbacks-enabled): if the model's
 *     safety system declines a request, the API retries on a fallback model automatically.
 */
public class AnthropicLlmClient implements LlmClient {

    public static final String PROVIDER = "anthropic";
    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);

    private final AnthropicClient client;
    private final LlmProperties properties;
    /** The SDK's own JSON mapper - required to (de)serialize SDK types correctly. */
    private final ObjectMapper sdkMapper = ObjectMappers.jsonMapper();

    public AnthropicLlmClient(AnthropicClient client, LlmProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public String providerName() {
        return PROVIDER;
    }

    @Override
    public LlmResponse chat(LlmRequest request) {
        MessageCreateParams params = buildParams(request);
        try {
            BetaMessage message = client.beta().messages().create(params);
            log.debug("Claude usage: in={} out={}", message.usage().inputTokens(), message.usage().outputTokens());
            return toLlmResponse(message);
        } catch (UnauthorizedException e) {
            throw new LlmUnavailableException("Anthropic rejected the API key (401). Check ANTHROPIC_API_KEY.", e);
        } catch (RateLimitException e) {
            throw new LlmUnavailableException("Anthropic rate limit reached (429) after retries.", e);
        } catch (AnthropicServiceException e) {
            throw new LlmUnavailableException("Anthropic API error, HTTP " + e.statusCode(), e);
        } catch (AnthropicIoException e) {
            throw new LlmUnavailableException("Could not reach the Anthropic API (network error or timeout).", e);
        }
    }

    // ------------------------------------------------------------------ request mapping

    MessageCreateParams buildParams(LlmRequest request) {
        MessageCreateParams.Builder builder = MessageCreateParams.builder()
                .model(properties.getModel())
                .maxTokens(properties.getMaxTokens())
                .system(request.getSystemPrompt())
                .outputConfig(BetaOutputConfig.builder()
                        .effort(BetaOutputConfig.Effort.of(properties.getEffort()))
                        .build());
        if (properties.isFallbacksEnabled()) {
            builder.addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01).fallbacksDefault();
        }
        for (ToolDefinition tool : request.getTools()) {
            builder.addTool(toBetaTool(tool));
        }
        for (LlmMessage message : request.getMessages()) {
            builder.addMessage(toMessageParam(message));
        }
        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private static BetaTool toBetaTool(ToolDefinition tool) {
        Map<String, Object> schema = tool.getInputSchema();
        BetaTool.InputSchema.Properties.Builder props = BetaTool.InputSchema.Properties.builder();
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");
        for (Map.Entry<String, Object> e : properties.entrySet()) {
            props.putAdditionalProperty(e.getKey(), JsonValue.from(e.getValue()));
        }
        BetaTool.InputSchema.Builder inputSchema = BetaTool.InputSchema.builder()
                .properties(props.build())
                .required((List<String>) schema.get("required"));
        if (schema.containsKey("additionalProperties")) {
            inputSchema.putAdditionalProperty("additionalProperties", JsonValue.from(schema.get("additionalProperties")));
        }
        return BetaTool.builder()
                .name(tool.getName())
                .description(tool.getDescription())
                .inputSchema(inputSchema.build())
                .build();
    }

    BetaMessageParam toMessageParam(LlmMessage message) {
        // Replay Claude's own assistant turns byte-for-byte (keeps thinking blocks valid).
        if (message.getRole() == LlmRole.ASSISTANT && PROVIDER.equals(message.getProvider())
                && message.getProviderPayload() != null) {
            try {
                return sdkMapper.readValue(message.getProviderPayload(), BetaMessageParam.class);
            } catch (IOException e) {
                log.warn("Stored Claude message could not be replayed; rebuilding it from neutral parts", e);
            }
        }
        List<BetaContentBlockParam> blocks = new ArrayList<BetaContentBlockParam>();
        for (ContentPart part : message.getParts()) {
            switch (part.getType()) {
                case TEXT:
                    if (part.getText() != null && !part.getText().isEmpty()) {
                        blocks.add(BetaContentBlockParam.ofText(BetaTextBlockParam.builder().text(part.getText()).build()));
                    }
                    break;
                case TOOL_CALL:
                    ToolCall call = part.getToolCall();
                    BetaToolUseBlockParam.Input.Builder input = BetaToolUseBlockParam.Input.builder();
                    for (Map.Entry<String, Object> e : call.getInput().entrySet()) {
                        input.putAdditionalProperty(e.getKey(), JsonValue.from(e.getValue()));
                    }
                    blocks.add(BetaContentBlockParam.ofToolUse(BetaToolUseBlockParam.builder()
                            .id(call.getId()).name(call.getName()).input(input.build()).build()));
                    break;
                case TOOL_RESULT:
                    ToolResultPart result = part.getToolResult();
                    blocks.add(BetaContentBlockParam.ofToolResult(BetaToolResultBlockParam.builder()
                            .toolUseId(result.getToolCallId())
                            .content(result.getContent())
                            .isError(result.isError())
                            .build()));
                    break;
                default:
                    throw new IllegalStateException("Unsupported content part " + part.getType());
            }
        }
        return message.getRole() == LlmRole.USER
                ? BetaMessageParam.ofUserOfContentBlockParams(blocks)
                : BetaMessageParam.ofAssistantOfContentBlockParams(blocks);
    }

    // ------------------------------------------------------------------ response mapping

    LlmResponse toLlmResponse(BetaMessage message) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        for (BetaContentBlock block : message.content()) {
            if (block.text().isPresent()) {
                parts.add(ContentPart.text(block.text().get().text()));
            } else if (block.toolUse().isPresent()) {
                BetaToolUseBlock toolUse = block.toolUse().get();
                Map<String, Object> input = toolUse._input().convert(new TypeReference<Map<String, Object>>() { });
                parts.add(ContentPart.toolCall(new ToolCall(toolUse.id(), toolUse.name(), input)));
            }
            // thinking blocks are not shown to users; they live on in providerPayload.
        }
        LlmMessage assistant = new LlmMessage(LlmRole.ASSISTANT, parts);
        assistant.setProvider(PROVIDER);
        try {
            assistant.setProviderPayload(sdkMapper.writeValueAsString(message.toParam()));
        } catch (IOException e) {
            throw new IllegalStateException("Could not serialize Claude message", e);
        }
        return new LlmResponse(mapStopReason(message.stopReason()), assistant);
    }

    private static StopReason mapStopReason(Optional<BetaStopReason> stopReason) {
        if (!stopReason.isPresent()) {
            return StopReason.OTHER;
        }
        BetaStopReason r = stopReason.get();
        if (BetaStopReason.TOOL_USE.equals(r)) {
            return StopReason.TOOL_USE;
        }
        if (BetaStopReason.END_TURN.equals(r) || BetaStopReason.STOP_SEQUENCE.equals(r)) {
            return StopReason.END_TURN;
        }
        if (BetaStopReason.MAX_TOKENS.equals(r)) {
            return StopReason.MAX_TOKENS;
        }
        if (BetaStopReason.REFUSAL.equals(r)) {
            return StopReason.REFUSAL;
        }
        return StopReason.OTHER;
    }
}
