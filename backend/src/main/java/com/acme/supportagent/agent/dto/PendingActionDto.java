package com.acme.supportagent.agent.dto;

import java.util.Map;

/** What the confirmation card shows. */
public class PendingActionDto {

    private final String actionId;
    private final String toolName;
    private final String summary;
    private final Map<String, Object> details;

    public PendingActionDto(String actionId, String toolName, String summary, Map<String, Object> details) {
        this.actionId = actionId;
        this.toolName = toolName;
        this.summary = summary;
        this.details = details;
    }

    public String getActionId() { return actionId; }
    public String getToolName() { return toolName; }
    public String getSummary() { return summary; }
    public Map<String, Object> getDetails() { return details; }
}
