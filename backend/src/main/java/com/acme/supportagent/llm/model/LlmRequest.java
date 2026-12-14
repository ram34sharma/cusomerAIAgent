package com.acme.supportagent.llm.model;

import java.util.List;

public class LlmRequest {

    private final String systemPrompt;
    private final List<LlmMessage> messages;
    private final List<ToolDefinition> tools;

    public LlmRequest(String systemPrompt, List<LlmMessage> messages, List<ToolDefinition> tools) {
        this.systemPrompt = systemPrompt;
        this.messages = messages;
        this.tools = tools;
    }

    public String getSystemPrompt() { return systemPrompt; }
    public List<LlmMessage> getMessages() { return messages; }
    public List<ToolDefinition> getTools() { return tools; }
}
