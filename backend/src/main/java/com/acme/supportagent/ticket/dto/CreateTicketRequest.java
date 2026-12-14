package com.acme.supportagent.ticket.dto;

import com.acme.supportagent.ticket.entity.TicketPriority;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/** Input for creating a ticket - used by POST /api/tickets and by CreateTicketTool. */
public class CreateTicketRequest {

    @NotBlank
    @Size(min = 5, max = 120)
    private String subject;

    @NotBlank
    @Size(min = 10, max = 2000)
    private String description;

    @NotNull
    private TicketPriority priority = TicketPriority.MEDIUM;

    public CreateTicketRequest() {
    }

    public CreateTicketRequest(String subject, String description, TicketPriority priority) {
        this.subject = subject;
        this.description = description;
        this.priority = priority;
    }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public TicketPriority getPriority() { return priority; }
    public void setPriority(TicketPriority priority) { this.priority = priority; }
}
