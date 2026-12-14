package com.acme.supportagent.agent.controller;

import com.acme.supportagent.agent.dto.ChatRequest;
import com.acme.supportagent.agent.dto.ChatResponse;
import com.acme.supportagent.agent.orchestrator.AgentOrchestrator;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;

/** Thin web layer: validate, delegate to the orchestrator, map to DTO. No agent logic here. */
@RestController
@RequestMapping("/api/agent")
@Validated
public class AgentController {

    private static final String ACTION_ID = "^PA-[0-9a-f]{12}$";
    private static final String CONVERSATION_ID = "^[0-9a-f-]{36}$";

    private final AgentOrchestrator orchestrator;

    public AgentController(AgentOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return ChatResponse.from(orchestrator.handleUserMessage(request.getConversationId(), request.getMessage()));
    }

    @PostMapping("/actions/{actionId}/confirm")
    public ChatResponse confirm(@PathVariable @Pattern(regexp = ACTION_ID) String actionId) {
        return ChatResponse.from(orchestrator.confirmAction(actionId));
    }

    @PostMapping("/actions/{actionId}/reject")
    public ChatResponse reject(@PathVariable @Pattern(regexp = ACTION_ID) String actionId) {
        return ChatResponse.from(orchestrator.rejectAction(actionId));
    }

    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<Void> clear(@PathVariable @Pattern(regexp = CONVERSATION_ID) String conversationId) {
        orchestrator.clearConversation(conversationId);
        return ResponseEntity.noContent().build();
    }
}
