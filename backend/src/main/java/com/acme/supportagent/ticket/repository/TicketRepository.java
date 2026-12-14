package com.acme.supportagent.ticket.repository;

import com.acme.supportagent.ticket.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data generates the implementation at startup - no DAO class, no JDBC boilerplate. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByTicketNumber(String ticketNumber);
}
