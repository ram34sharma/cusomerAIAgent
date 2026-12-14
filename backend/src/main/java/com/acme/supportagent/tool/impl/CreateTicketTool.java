package com.acme.supportagent.tool.impl;

import com.acme.supportagent.ticket.dto.CreateTicketRequest;
import com.acme.supportagent.ticket.dto.TicketDto;
import com.acme.supportagent.ticket.entity.TicketPriority;
import com.acme.supportagent.ticket.service.TicketService;
import com.acme.supportagent.tool.AgentTool;
import com.acme.supportagent.tool.ToolInputException;
import com.acme.supportagent.tool.ToolResult;
import com.acme.supportagent.tool.ToolSchemas;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates a ticket. requiresConfirmation() = true, so the orchestrator NEVER calls execute()
 * directly after the model asks for it: it stores a PendingAction and waits for the human to
 * click Confirm (POST /api/agent/actions/{id}/confirm).
 */
@Component
public class CreateTicketTool implements AgentTool {

    public static final String NAME = "create_support_ticket";

    private final TicketService ticketService;
    private final ObjectMapper objectMapper;

    public CreateTicketTool(TicketService ticketService, ObjectMapper objectMapper) {
        this.ticketService = ticketService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description() {
        return "Create a new support ticket for a problem the FAQ cannot solve (bugs, outages, account "
                + "issues needing staff). Only use it when the user describes a concrete problem or asks for a "
                + "ticket. The user will be shown the ticket and must approve it before it is created; the result "
                + "tells you whether it was created or declined.";
    }

    @Override
    public Map<String, Object> inputSchema() {
        Map<String, Object> props = new LinkedHashMap<String, Object>();
        props.put("subject", ToolSchemas.string("One-line summary of the problem (5-120 characters)"));
        props.put("description", ToolSchemas.string(
                "Full description in the user's words: what happened, steps, error messages (10-2000 characters)"));
        props.put("priority", ToolSchemas.enumString(
                "HIGH = user is blocked or data loss; MEDIUM = feature broken with workaround; LOW = minor",
                Arrays.asList("LOW", "MEDIUM", "HIGH")));
        return ToolSchemas.object(props, "subject", "description", "priority");
    }

    @Override
    public boolean requiresConfirmation() {
        return true;
    }

    @Override
    public void validateInput(Map<String, Object> input) {
        toRequest(input);
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        TicketDto ticket = ticketService.createTicket(toRequest(input));
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("created", Boolean.TRUE);
        body.put("ticketId", ticket.getTicketId());
        body.put("status", ticket.getStatus());
        body.put("priority", ticket.getPriority());
        return ToolResult.success(toJson(body), "Created ticket " + ticket.getTicketId());
    }

    @Override
    public String describeAction(Map<String, Object> input) {
        CreateTicketRequest r = toRequest(input);
        return "Create " + r.getPriority() + " priority ticket: " + r.getSubject();
    }

    private static CreateTicketRequest toRequest(Map<String, Object> input) {
        ToolSchemas.rejectUnknownKeys(input, "subject", "description", "priority");
        String subject = ToolSchemas.requiredString(input, "subject", 5, 120);
        String description = ToolSchemas.requiredString(input, "description", 10, 2000);
        String priorityText = ToolSchemas.requiredString(input, "priority", 3, 6).toUpperCase();
        TicketPriority priority;
        try {
            priority = TicketPriority.valueOf(priorityText);
        } catch (IllegalArgumentException e) {
            throw new ToolInputException("'priority' must be one of LOW, MEDIUM, HIGH");
        }
        return new CreateTicketRequest(subject, description, priority);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize tool result", e);
        }
    }
}
