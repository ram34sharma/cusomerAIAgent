package com.acme.supportagent.llm;

import com.acme.supportagent.config.LlmProperties;
import com.acme.supportagent.llm.anthropic.AnthropicLlmClient;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;
import com.acme.supportagent.llm.model.StopReason;
import com.acme.supportagent.llm.model.ToolCall;
import com.acme.supportagent.llm.model.ToolResultPart;
import com.acme.supportagent.tool.ToolSchemas;
import com.acme.supportagent.llm.model.ToolDefinition;
import com.anthropic.core.ObjectMappers;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.MessageCreateParams;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline test of the Claude mapping (no network, no API key): a realistic API response is parsed,
 * mapped to our neutral model, stored as JSON and replayed into the next request.
 */
class AnthropicLlmClientTest {

    private static final String CLAUDE_RESPONSE = "{"
            + "\"id\":\"msg_01\",\"type\":\"message\",\"role\":\"assistant\",\"model\":\"claude-opus-5-5\","
            + "\"content\":["
            + "  {\"type\":\"thinking\",\"thinking\":\"\",\"signature\":\"sig-abc\"},"
            + "  {\"type\":\"text\",\"text\":\"Let me check that ticket.\"},"
            + "  {\"type\":\"tool_use\",\"id\":\"toolu_01\",\"name\":\"check_ticket_status\",\"input\":{\"ticketId\":\"TCK-1002\"}}"
            + "],"
            + "\"stop_reason\":\"tool_use\",\"stop_sequence\":null,"
            + "\"usage\":{\"input_tokens\":120,\"output_tokens\":40}}";

    private final AnthropicLlmClient client = new AnthropicLlmClient(null, new LlmProperties());

    @Test
    void mapsToolUseResponseAndReplaysItUnchanged() throws Exception {
        BetaMessage message = ObjectMappers.jsonMapper().readValue(CLAUDE_RESPONSE, BetaMessage.class);

        LlmResponse response = invoke("toLlmResponse", BetaMessage.class, message);

        assertThat(response.getStopReason()).isEqualTo(StopReason.TOOL_USE);
        assertThat(response.getText()).isEqualTo("Let me check that ticket.");
        ToolCall call = response.getToolCalls().get(0);
        assertThat(call.getId()).isEqualTo("toolu_01");
        assertThat(call.getName()).isEqualTo("check_ticket_status");
        assertThat(call.getInput()).containsEntry("ticketId", "TCK-1002");

        // Next request: user question, Claude's turn (replayed), then our tool result.
        List<LlmMessage> history = new ArrayList<LlmMessage>();
        history.add(LlmMessage.userText("Status of TCK-1002?"));
        history.add(response.getAssistantMessage());
        history.add(LlmMessage.toolResults(Collections.singletonList(
                new ToolResultPart("toolu_01", "{\"status\":\"IN_PROGRESS\"}", false))));

        Map<String, Object> props = new LinkedHashMap<String, Object>();
        props.put("ticketId", ToolSchemas.string("Ticket ID"));
        LlmRequest request = new LlmRequest("system prompt", history, Collections.singletonList(
                new ToolDefinition("check_ticket_status", "Look up a ticket", ToolSchemas.object(props, "ticketId"))));

        MessageCreateParams params = invoke("buildParams", LlmRequest.class, request);
        String body = ObjectMappers.jsonMapper().writeValueAsString(params._body());

        assertThat(params.messages()).hasSize(3);
        assertThat(body).contains("\"signature\":\"sig-abc\"");          // thinking block replayed
        assertThat(body).contains("\"tool_use_id\":\"toolu_01\"");       // result linked to the call
        assertThat(body).contains("\"model\":\"claude-opus-5-5\"");
        assertThat(body).contains("\"additionalProperties\":false");
        assertThat(body).contains("\"fallbacks\":\"default\"");
        assertThat(body).contains("\"effort\":\"medium\"");
    }

    @SuppressWarnings("unchecked")
    private <T> T invoke(String method, Class<?> argType, Object arg) throws Exception {
        Method m = AnthropicLlmClient.class.getDeclaredMethod(method, argType);
        m.setAccessible(true);
        return (T) m.invoke(client, arg);
    }
}
