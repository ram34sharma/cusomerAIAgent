package com.acme.supportagent.agent.orchestrator;

import com.acme.supportagent.agent.dto.AgentStatus;
import com.acme.supportagent.agent.dto.PendingActionDto;
import com.acme.supportagent.agent.dto.ToolExecutionDto;

import java.util.List;

/** The outcome of one user turn (one HTTP request) through the agent loop. */
public class AgentTurnResult {

    private final String conversationId;
    private final AgentStatus status;
    private final String reply;
    private final List<ToolExecutionDto> toolExecutions;
    private final PendingActionDto pendingAction;

    public AgentTurnResult(String conversationId, AgentStatus status, String reply,
                           List<ToolExecutionDto> toolExecutions, PendingActionDto pendingAction) {
        this.conversationId = conversationId;
        this.status = status;
        this.reply = reply;
        this.toolExecutions = toolExecutions;
        this.pendingAction = pendingAction;
    }

    public String getConversationId() { return conversationId; }
    public AgentStatus getStatus() { return status; }
    public String getReply() { return reply; }
    public List<ToolExecutionDto> getToolExecutions() { return toolExecutions; }
    public PendingActionDto getPendingAction() { return pendingAction; }
}
