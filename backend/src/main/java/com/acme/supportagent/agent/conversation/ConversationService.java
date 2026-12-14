package com.acme.supportagent.agent.conversation;

import com.acme.supportagent.common.exception.ResourceNotFoundException;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server-side conversation memory. The browser only holds the conversationId.
 * (Compare: HttpSession - but persisted, so any server instance can continue the conversation.)
 */
@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationMessageRepository messageRepository;
    private final ObjectMapper objectMapper;

    public ConversationService(ConversationRepository conversationRepository,
                               ConversationMessageRepository messageRepository,
                               ObjectMapper objectMapper) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public String createConversation() {
        return conversationRepository.save(new Conversation(UUID.randomUUID().toString())).getId();
    }

    @Transactional(readOnly = true)
    public void requireExists(String conversationId) {
        if (conversationId == null || !conversationRepository.existsById(conversationId)) {
            throw new ResourceNotFoundException("Conversation " + conversationId + " was not found");
        }
    }

    @Transactional(readOnly = true)
    public List<LlmMessage> loadHistory(String conversationId) {
        List<LlmMessage> history = new ArrayList<LlmMessage>();
        for (ConversationMessage m : messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversationId)) {
            history.add(fromJson(m.getContentJson()));
        }
        return history;
    }

    /**
     * Appends a message. Two USER messages in a row are merged into one (e.g. tool results followed by
     * the user's next question), which keeps the history in the strict user/assistant alternation
     * that LLM APIs expect.
     */
    @Transactional
    public void append(String conversationId, LlmMessage message) {
        List<ConversationMessage> existing =
                messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversationId);
        if (!existing.isEmpty()) {
            ConversationMessage last = existing.get(existing.size() - 1);
            if (last.getRole() == LlmRole.USER && message.getRole() == LlmRole.USER) {
                LlmMessage merged = fromJson(last.getContentJson());
                merged.getParts().addAll(message.getParts());
                last.setContentJson(toJson(merged));
                return;
            }
        }
        messageRepository.save(new ConversationMessage(conversationId, existing.size() + 1,
                message.getRole(), toJson(message)));
    }

    @Transactional
    public void delete(String conversationId) {
        requireExists(conversationId);
        messageRepository.deleteByConversationId(conversationId);
        conversationRepository.deleteById(conversationId);
    }

    private String toJson(LlmMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (IOException e) {
            throw new IllegalStateException("Could not serialize conversation message", e);
        }
    }

    private LlmMessage fromJson(String json) {
        try {
            return objectMapper.readValue(json, LlmMessage.class);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read conversation message", e);
        }
    }
}
