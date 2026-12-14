package com.acme.supportagent.ticket;

import com.acme.supportagent.common.exception.ResourceNotFoundException;
import com.acme.supportagent.ticket.dto.CreateTicketRequest;
import com.acme.supportagent.ticket.dto.TicketDto;
import com.acme.supportagent.ticket.entity.Ticket;
import com.acme.supportagent.ticket.entity.TicketPriority;
import com.acme.supportagent.ticket.entity.TicketStatus;
import com.acme.supportagent.ticket.repository.TicketRepository;
import com.acme.supportagent.ticket.service.TicketServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TicketServiceImplTest {

    private final TicketRepository repository = mock(TicketRepository.class);
    private final TicketServiceImpl service = new TicketServiceImpl(repository);

    @Test
    void getTicketNormalizesId() {
        Ticket t = new Ticket();
        t.setTicketNumber("TCK-1002");
        t.setStatus(TicketStatus.IN_PROGRESS);
        when(repository.findByTicketNumber("TCK-1002")).thenReturn(Optional.of(t));

        assertThat(service.getTicket(" tck-1002 ").getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void unknownTicketThrowsNotFound() {
        when(repository.findByTicketNumber("TCK-9999")).thenReturn(Optional.<Ticket>empty());
        assertThatThrownBy(() -> service.getTicket("TCK-9999")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void malformedIdIsRejected() {
        assertThatThrownBy(() -> service.getTicket("1 OR 1=1")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createAssignsOpenStatusAndTicketNumber() {
        when(repository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 7L);
            return t;
        });
        TicketDto dto = service.createTicket(new CreateTicketRequest("  Export fails ", "PDF export fails", TicketPriority.HIGH));

        assertThat(dto.getTicketId()).isEqualTo("TCK-1007");
        assertThat(dto.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(dto.getSubject()).isEqualTo("Export fails");
    }
}
