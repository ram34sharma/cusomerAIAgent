package com.acme.supportagent.tool;

import com.acme.supportagent.ticket.service.TicketService;
import com.acme.supportagent.tool.impl.CreateTicketTool;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class CreateTicketToolTest {

    private final TicketService ticketService = mock(TicketService.class);
    private final CreateTicketTool tool = new CreateTicketTool(ticketService, new ObjectMapper());

    @Test
    void acceptsValidInput() {
        assertThatCode(() -> tool.validateInput(input("Export fails", "PDF export fails for big invoices", "HIGH")))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsBadPriority() {
        assertThatThrownBy(() -> tool.validateInput(input("Export fails", "PDF export fails for big invoices", "CRITICAL")))
                .isInstanceOf(ToolInputException.class).hasMessageContaining("priority");
    }

    @Test
    void rejectsExtraFieldsSmuggledByTheModel() {
        Map<String, Object> in = input("Export fails", "PDF export fails for big invoices", "LOW");
        in.put("status", "CLOSED");
        assertThatThrownBy(() -> tool.validateInput(in)).hasMessageContaining("Unknown input field 'status'");
    }

    @Test
    void validationNeverTouchesTheDatabase() {
        tool.validateInput(input("Export fails", "PDF export fails for big invoices", "LOW"));
        verifyNoInteractions(ticketService);
    }

    private static Map<String, Object> input(String subject, String description, String priority) {
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("subject", subject);
        m.put("description", description);
        m.put("priority", priority);
        return m;
    }
}
