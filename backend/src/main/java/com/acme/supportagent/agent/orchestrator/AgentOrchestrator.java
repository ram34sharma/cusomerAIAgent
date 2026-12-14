package com.acme.supportagent.agent.orchestrator;

/** The agent's public entry points - one per user gesture in the UI. */
public interface AgentOrchestrator {

    /** User typed a message. conversationId is null for a new conversation. */
    AgentTurnResult handleUserMessage(String conversationId, String message);

    /** User clicked Confirm on a proposed action. */
    AgentTurnResult confirmAction(String actionId);

    /** User clicked Cancel on a proposed action. */
    AgentTurnResult rejectAction(String actionId);

    /** User clicked "Clear conversation". */
    void clearConversation(String conversationId);
}
