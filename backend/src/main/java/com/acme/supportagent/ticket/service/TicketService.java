package com.acme.supportagent.ticket.service;

import com.acme.supportagent.ticket.dto.CreateTicketRequest;
import com.acme.supportagent.ticket.dto.TicketDto;

public interface TicketService {

    /** Ticket ID format: TCK- followed by digits. */
    String TICKET_ID_PATTERN = "TCK-\\d{1,9}";

    TicketDto getTicket(String ticketId);

    TicketDto createTicket(CreateTicketRequest request);
}
