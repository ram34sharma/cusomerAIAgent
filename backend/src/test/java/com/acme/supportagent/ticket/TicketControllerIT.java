package com.acme.supportagent.ticket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "agent.llm.provider=mock")
@AutoConfigureMockMvc
class TicketControllerIT {

    @Autowired MockMvc mvc;

    @Test
    void getsSeededTicket() throws Exception {
        mvc.perform(get("/api/tickets/TCK-1001"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.ticketId").value("TCK-1001"))
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    @Test
    void unknownTicketIs404() throws Exception {
        mvc.perform(get("/api/tickets/TCK-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ticket TCK-9999 was not found"));
    }

    @Test
    void malformedIdIs400() throws Exception {
        mvc.perform(get("/api/tickets/ABC")).andExpect(status().isBadRequest());
    }

    @Test
    void createValidatesBody() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"x\",\"description\":\"\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void createsTicket() throws Exception {
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Cannot upload logo\",\"description\":\"Upload fails with error 413\",\"priority\":\"LOW\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value(org.hamcrest.Matchers.startsWith("TCK-")))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }
}
