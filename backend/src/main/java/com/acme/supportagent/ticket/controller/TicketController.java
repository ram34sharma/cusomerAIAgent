package com.acme.supportagent.ticket.controller;

import com.acme.supportagent.ticket.dto.CreateTicketRequest;
import com.acme.supportagent.ticket.dto.TicketDto;
import com.acme.supportagent.ticket.service.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;

/** Plain (non-AI) ticket API. Same TicketService as the agent tools. */
@RestController
@RequestMapping("/api/tickets")
@Validated
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/{ticketId}")
    public TicketDto getTicket(@PathVariable
                               @Pattern(regexp = "(?i)" + TicketService.TICKET_ID_PATTERN,
                                        message = "must look like TCK-1001") String ticketId) {
        return ticketService.getTicket(ticketId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }
}
