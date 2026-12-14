package com.acme.supportagent.agent.confirmation;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;
import javax.persistence.Version;
import java.time.Instant;

/**
 * A side-effecting tool call the model requested, parked until a human decides.
 * The stored input is what gets executed - never a fresh LLM output.
 */
@Entity
@Table(name = "pending_actions")
public class PendingAction {

    @Id
    @Column(length = 40)
    private String id;

    @Column(name = "conversation_id", nullable = false, length = 36)
    private String conversationId;

    @Column(name = "tool_call_id", nullable = false, length = 100)
    private String toolCallId;

    @Column(name = "tool_name", nullable = false, length = 64)
    private String toolName;

    @Lob
    @Column(name = "input_json", nullable = false)
    private String inputJson;

    /** Results of the OTHER tool calls from the same model response (sent back together later). */
    @Lob
    @Column(name = "sibling_results_json", nullable = false)
    private String siblingResultsJson;

    @Column(nullable = false, length = 300)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PendingActionStatus status;

    /** Optimistic locking: two simultaneous "Confirm" clicks cannot both succeed. */
    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected PendingAction() {
    }

    public PendingAction(String id, String conversationId, String toolCallId, String toolName,
                         String inputJson, String siblingResultsJson, String summary) {
        this.id = id;
        this.conversationId = conversationId;
        this.toolCallId = toolCallId;
        this.toolName = toolName;
        this.inputJson = inputJson;
        this.siblingResultsJson = siblingResultsJson;
        this.summary = summary;
        this.status = PendingActionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void resolve(PendingActionStatus newStatus) {
        this.status = newStatus;
        this.resolvedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getConversationId() { return conversationId; }
    public String getToolCallId() { return toolCallId; }
    public String getToolName() { return toolName; }
    public String getInputJson() { return inputJson; }
    public String getSiblingResultsJson() { return siblingResultsJson; }
    public String getSummary() { return summary; }
    public PendingActionStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
}
