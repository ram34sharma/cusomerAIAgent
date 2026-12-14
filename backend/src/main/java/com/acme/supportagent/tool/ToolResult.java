package com.acme.supportagent.tool;

/**
 * Result of running a tool.
 * content - JSON string given to the LLM (facts only, no instructions).
 * summary - short human-readable line for the UI ("Found 2 FAQ articles").
 */
public class ToolResult {

    private final boolean success;
    private final String content;
    private final String summary;

    private ToolResult(boolean success, String content, String summary) {
        this.success = success;
        this.content = content;
        this.summary = summary;
    }

    public static ToolResult success(String content, String summary) {
        return new ToolResult(true, content, summary);
    }

    public static ToolResult error(String content, String summary) {
        return new ToolResult(false, content, summary);
    }

    public boolean isSuccess() { return success; }
    public String getContent() { return content; }
    public String getSummary() { return summary; }
}
