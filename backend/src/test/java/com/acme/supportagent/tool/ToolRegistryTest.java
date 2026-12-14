package com.acme.supportagent.tool;

import com.acme.supportagent.faq.service.FaqService;
import com.acme.supportagent.ticket.service.TicketService;
import com.acme.supportagent.tool.impl.CheckTicketStatusTool;
import com.acme.supportagent.tool.impl.CreateTicketTool;
import com.acme.supportagent.tool.impl.SearchFaqTool;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class ToolRegistryTest {

    private final ObjectMapper om = new ObjectMapper();
    private final TicketService ticketService = mock(TicketService.class);

    @Test
    void registersToolsAndExposesDefinitions() {
        ToolRegistry registry = new ToolRegistry(Arrays.<AgentTool>asList(
                new SearchFaqTool(mock(FaqService.class), om),
                new CheckTicketStatusTool(ticketService, om),
                new CreateTicketTool(ticketService, om)));

        assertThat(registry.definitions()).extracting("name")
                .containsExactly("search_faq", "check_ticket_status", "create_support_ticket");
        assertThat(registry.find("create_support_ticket").get().requiresConfirmation()).isTrue();
        assertThat(registry.find("search_faq").get().requiresConfirmation()).isFalse();
        assertThat(registry.find("drop_database")).isEmpty();
        assertThat(registry.find(null)).isEmpty();
    }

    @Test
    void rejectsDuplicateNames() {
        List<AgentTool> tools = Arrays.<AgentTool>asList(
                new CheckTicketStatusTool(ticketService, om), new CheckTicketStatusTool(ticketService, om));
        assertThatThrownBy(() -> new ToolRegistry(tools)).hasMessageContaining("Duplicate tool name");
    }
}
