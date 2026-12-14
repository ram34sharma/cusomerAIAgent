package com.acme.supportagent.agent.conversation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {

    List<ConversationMessage> findByConversationIdOrderBySequenceNumberAsc(String conversationId);

    void deleteByConversationId(String conversationId);
}
