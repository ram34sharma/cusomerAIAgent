package com.acme.supportagent.agent.confirmation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingActionRepository extends JpaRepository<PendingAction, String> {

    Optional<PendingAction> findFirstByConversationIdAndStatus(String conversationId, PendingActionStatus status);

    List<PendingAction> findByConversationId(String conversationId);
}
