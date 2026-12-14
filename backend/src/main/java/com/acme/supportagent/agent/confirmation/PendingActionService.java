package com.acme.supportagent.agent.confirmation;

import com.acme.supportagent.common.exception.InvalidActionStateException;
import com.acme.supportagent.common.exception.ResourceNotFoundException;
import com.acme.supportagent.llm.model.ToolCall;
import com.acme.supportagent.llm.model.ToolResultPart;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class PendingActionService {

    private final PendingActionRepository repository;
    private final ObjectMapper objectMapper;

    public PendingActionService(PendingActionRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PendingAction create(String conversationId, ToolCall call, List<ToolResultPart> siblingResults,
                                String summary) {
        String id = "PA-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        PendingAction action = new PendingAction(id, conversationId, call.getId(), call.getName(),
                toJson(call.getInput()), toJson(siblingResults), truncate(summary, 300));
        return repository.save(action);
    }

    @Transactional(readOnly = true)
    public Optional<PendingAction> findPending(String conversationId) {
        return repository.findFirstByConversationIdAndStatus(conversationId, PendingActionStatus.PENDING);
    }

    /**
     * Moves a PENDING action to its final status and commits immediately, BEFORE the tool runs.
     * A second click on the same action - even a simultaneous one - gets HTTP 409, so the ticket is
     * never created twice.
     */
    @Transactional
    public PendingAction claim(String actionId, PendingActionStatus newStatus) {
        PendingAction action = repository.findById(actionId)
                .orElseThrow(() -> new ResourceNotFoundException("Action " + actionId + " was not found"));
        if (action.getStatus() != PendingActionStatus.PENDING) {
            throw new InvalidActionStateException("Action " + actionId + " is already " + action.getStatus());
        }
        action.resolve(newStatus);
        try {
            return repository.saveAndFlush(action);
        } catch (OptimisticLockingFailureException e) {
            throw new InvalidActionStateException("Action " + actionId + " was already processed");
        }
    }

    @Transactional
    public void deleteForConversation(String conversationId) {
        repository.deleteAll(repository.findByConversationId(conversationId));
    }

    public Map<String, Object> readInput(PendingAction action) {
        try {
            return objectMapper.readValue(action.getInputJson(), new TypeReference<Map<String, Object>>() { });
        } catch (IOException e) {
            throw new IllegalStateException("Corrupt pending action input", e);
        }
    }

    public List<ToolResultPart> readSiblingResults(PendingAction action) {
        try {
            return objectMapper.readValue(action.getSiblingResultsJson(),
                    new TypeReference<List<ToolResultPart>>() { });
        } catch (IOException e) {
            throw new IllegalStateException("Corrupt pending action results", e);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new IllegalStateException("Could not serialize pending action", e);
        }
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
