package com.acme.supportagent.agent.dto;

/** One line in the UI's "tool activity" list. Never contains raw tool output. */
public class ToolExecutionDto {

    public enum Status { SUCCESS, ERROR, AWAITING_CONFIRMATION, DECLINED }

    private final String toolName;
    private final Status status;
    private final String summary;
    private final long durationMs;

    public ToolExecutionDto(String toolName, Status status, String summary, long durationMs) {
        this.toolName = toolName;
        this.status = status;
        this.summary = summary;
        this.durationMs = durationMs;
    }

    public String getToolName() { return toolName; }
    public Status getStatus() { return status; }
    public String getSummary() { return summary; }
    public long getDurationMs() { return durationMs; }
}
