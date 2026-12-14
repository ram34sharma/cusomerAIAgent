package com.acme.supportagent.agent.conversation;

import com.acme.supportagent.llm.model.LlmRole;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Lob;
import javax.persistence.Table;
import java.time.Instant;

/** One history entry. The whole LlmMessage is stored as JSON - simple and provider-independent. */
@Entity
@Table(name = "conversation_messages",
       indexes = @Index(name = "idx_conv_msg_conversation", columnList = "conversation_id, sequence_number"))
public class ConversationMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false, length = 36)
    private String conversationId;

    @Column(name = "sequence_number", nullable = false)
    private int sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LlmRole role;

    @Lob
    @Column(name = "content_json", nullable = false)
    private String contentJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ConversationMessage() {
    }

    public ConversationMessage(String conversationId, int sequenceNumber, LlmRole role, String contentJson) {
        this.conversationId = conversationId;
        this.sequenceNumber = sequenceNumber;
        this.role = role;
        this.contentJson = contentJson;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getConversationId() { return conversationId; }
    public int getSequenceNumber() { return sequenceNumber; }
    public LlmRole getRole() { return role; }
    public String getContentJson() { return contentJson; }
    public void setContentJson(String contentJson) { this.contentJson = contentJson; }
}
