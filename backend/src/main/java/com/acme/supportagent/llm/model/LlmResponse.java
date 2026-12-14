package com.acme.supportagent.llm.model;

import java.util.List;

/** The model's reply. assistantMessage is appended to the history as-is. */
public class LlmResponse {

    private final StopReason stopReason;
    private final LlmMessage assistantMessage;

    public LlmResponse(StopReason stopReason, LlmMessage assistantMessage) {
        this.stopReason = stopReason;
        this.assistantMessage = assistantMessage;
    }

    public StopReason getStopReason() { return stopReason; }
    public LlmMessage getAssistantMessage() { return assistantMessage; }
    public String getText() { return assistantMessage.getJoinedText(); }
    public List<ToolCall> getToolCalls() { return assistantMessage.getToolCalls(); }
}
