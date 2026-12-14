package com.acme.supportagent.ticket.service;

import com.acme.supportagent.common.exception.ResourceNotFoundException;
import com.acme.supportagent.ticket.dto.CreateTicketRequest;
import com.acme.supportagent.ticket.dto.TicketDto;
import com.acme.supportagent.ticket.entity.Ticket;
import com.acme.supportagent.ticket.entity.TicketStatus;
import com.acme.supportagent.ticket.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The ONLY place ticket business rules live. Both the REST controller and the agent's tools
 * call this class, so the AI path and the non-AI path behave identically.
 */
@Service
public class TicketServiceImpl implements TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketServiceImpl.class);
    private static final long TICKET_NUMBER_OFFSET = 1000L;

    private final TicketRepository ticketRepository;

    public TicketServiceImpl(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public TicketDto getTicket(String ticketId) {
        String normalized = normalize(ticketId);
        if (!normalized.matches(TICKET_ID_PATTERN)) {
            throw new IllegalArgumentException("Ticket ID must look like TCK-1001");
        }
        Ticket ticket = ticketRepository.findByTicketNumber(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket " + normalized + " was not found"));
        return TicketDto.from(ticket);
    }

    @Override
    @Transactional
    public TicketDto createTicket(CreateTicketRequest request) {
        Ticket ticket = new Ticket();
        ticket.setSubject(request.getSubject().trim());
        ticket.setDescription(request.getDescription().trim());
        ticket.setPriority(request.getPriority());
        ticket.setStatus(TicketStatus.OPEN);
        Ticket saved = ticketRepository.save(ticket);
        // The business key is derived from the generated id; JPA dirty-checking writes it at commit.
        saved.setTicketNumber("TCK-" + (TICKET_NUMBER_OFFSET + saved.getId()));
        log.info("Created ticket {} with priority {}", saved.getTicketNumber(), saved.getPriority());
        return TicketDto.from(saved);
    }

    private static String normalize(String ticketId) {
        return ticketId == null ? "" : ticketId.trim().toUpperCase();
    }
}
