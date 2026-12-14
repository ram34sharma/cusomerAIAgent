package com.acme.supportagent.tool.impl;

import com.acme.supportagent.common.exception.ResourceNotFoundException;
import com.acme.supportagent.ticket.dto.TicketDto;
import com.acme.supportagent.ticket.service.TicketService;
import com.acme.supportagent.tool.AgentTool;
import com.acme.supportagent.tool.ToolInputException;
import com.acme.supportagent.tool.ToolResult;
import com.acme.supportagent.tool.ToolSchemas;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CheckTicketStatusTool implements AgentTool {

    public static final String NAME = "check_ticket_status";

    private final TicketService ticketService;
    private final ObjectMapper objectMapper;

    public CheckTicketStatusTool(TicketService ticketService, ObjectMapper objectMapper) {
        this.ticketService = ticketService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description() {
        return "Look up an existing support ticket by its ID (format TCK-1234) and return its current "
                + "status, priority, subject and last update time. Use this whenever the user mentions a "
                + "ticket ID or asks about the progress of a ticket. If the user did not give an ID, ask for it "
                + "instead of guessing.";
    }

    @Override
    public Map<String, Object> inputSchema() {
        Map<String, Object> props = new LinkedHashMap<String, Object>();
        Map<String, Object> ticketId = ToolSchemas.string("Ticket ID, e.g. TCK-1002");
        ticketId.put("pattern", "^TCK-[0-9]{1,9}$");
        props.put("ticketId", ticketId);
        return ToolSchemas.object(props, "ticketId");
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public void validateInput(Map<String, Object> input) {
        ToolSchemas.rejectUnknownKeys(input, "ticketId");
        parseTicketId(input);
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        String ticketId = parseTicketId(input);
        try {
            TicketDto ticket = ticketService.getTicket(ticketId);
            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("ticketId", ticket.getTicketId());
            body.put("subject", ticket.getSubject());
            body.put("status", ticket.getStatus());
            body.put("priority", ticket.getPriority());
            body.put("createdAt", ticket.getCreatedAt());
            body.put("updatedAt", ticket.getUpdatedAt());
            return ToolResult.success(toJson(body), ticket.getTicketId() + " is " + ticket.getStatus());
        } catch (ResourceNotFoundException e) {
            // "Not found" is a normal business answer - give it to the model as an error result.
            return ToolResult.error(toJson(Collections.singletonMap("error", e.getMessage())),
                    ticketId + " not found");
        }
    }

    @Override
    public String describeAction(Map<String, Object> input) {
        return "Check status of " + input.get("ticketId");
    }

    private static String parseTicketId(Map<String, Object> input) {
        String id = ToolSchemas.requiredString(input, "ticketId", 5, 13).toUpperCase();
        if (!id.matches(TicketService.TICKET_ID_PATTERN)) {
            throw new ToolInputException("'ticketId' must look like TCK-1234");
        }
        return id;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize tool result", e);
        }
    }
}
