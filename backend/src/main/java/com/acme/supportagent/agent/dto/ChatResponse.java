package com.acme.supportagent.agent.dto;

import com.acme.supportagent.agent.orchestrator.AgentTurnResult;

import java.util.List;

public class ChatResponse {

    private final String conversationId;
    private final AgentStatus status;
    private final String reply;
    private final List<ToolExecutionDto> toolExecutions;
    private final PendingActionDto pendingAction;

    public ChatResponse(String conversationId, AgentStatus status, String reply,
                        List<ToolExecutionDto> toolExecutions, PendingActionDto pendingAction) {
        this.conversationId = conversationId;
        this.status = status;
        this.reply = reply;
        this.toolExecutions = toolExecutions;
        this.pendingAction = pendingAction;
    }

    public static ChatResponse from(AgentTurnResult r) {
        return new ChatResponse(r.getConversationId(), r.getStatus(), r.getReply(),
                r.getToolExecutions(), r.getPendingAction());
    }

    public String getConversationId() { return conversationId; }
    public AgentStatus getStatus() { return status; }
    public String getReply() { return reply; }
    public List<ToolExecutionDto> getToolExecutions() { return toolExecutions; }
    public PendingActionDto getPendingAction() { return pendingAction; }
}
