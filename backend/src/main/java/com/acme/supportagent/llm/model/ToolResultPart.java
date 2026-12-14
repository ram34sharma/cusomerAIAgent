package com.acme.supportagent.llm.model;

/** The outcome of one tool call, sent back to the model. content is a JSON string. */
public class ToolResultPart {

    private String toolCallId;
    private String content;
    private boolean error;

    public ToolResultPart() {
    }

    public ToolResultPart(String toolCallId, String content, boolean error) {
        this.toolCallId = toolCallId;
        this.content = content;
        this.error = error;
    }

    public String getToolCallId() { return toolCallId; }
    public void setToolCallId(String toolCallId) { this.toolCallId = toolCallId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isError() { return error; }
    public void setError(boolean error) { this.error = error; }
}
