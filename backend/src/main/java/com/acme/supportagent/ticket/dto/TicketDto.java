package com.acme.supportagent.ticket.dto;

import com.acme.supportagent.ticket.entity.Ticket;
import com.acme.supportagent.ticket.entity.TicketPriority;
import com.acme.supportagent.ticket.entity.TicketStatus;

import java.time.Instant;

/** What the outside world (REST clients AND the LLM) sees of a ticket. Entities never leave the service layer. */
public class TicketDto {

    private String ticketId;
    private String subject;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private Instant createdAt;
    private Instant updatedAt;

    public static TicketDto from(Ticket t) {
        TicketDto dto = new TicketDto();
        dto.ticketId = t.getTicketNumber();
        dto.subject = t.getSubject();
        dto.description = t.getDescription();
        dto.status = t.getStatus();
        dto.priority = t.getPriority();
        dto.createdAt = t.getCreatedAt();
        dto.updatedAt = t.getUpdatedAt();
        return dto;
    }

    public String getTicketId() { return ticketId; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
