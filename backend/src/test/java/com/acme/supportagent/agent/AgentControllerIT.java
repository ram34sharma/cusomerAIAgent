package com.acme.supportagent.agent;

import com.acme.supportagent.ticket.repository.TicketRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack: HTTP -> controller -> orchestrator -> MockLlmClient -> tools -> services -> H2. */
@SpringBootTest(properties = "agent.llm.provider=mock")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AgentControllerIT {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired TicketRepository ticketRepository;

    @Test
    void checksTicketStatusThroughTheAgent() throws Exception {
        mvc.perform(chat(null, "What is the status of ticket TCK-1002?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.conversationId").isNotEmpty())
                .andExpect(jsonPath("$.reply").value(org.hamcrest.Matchers.containsString("IN_PROGRESS")))
                .andExpect(jsonPath("$.toolExecutions[0].toolName").value("check_ticket_status"))
                .andExpect(jsonPath("$.toolExecutions[0].status").value("SUCCESS"));
    }

    @Test
    void answersFromFaq() throws Exception {
        mvc.perform(chat(null, "How do I reset my password?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.reply").value(org.hamcrest.Matchers.containsString("Forgot password")))
                .andExpect(jsonPath("$.toolExecutions[0].toolName").value("search_faq"));
    }

    @Test
    void createsTicketOnlyAfterConfirmation() throws Exception {
        long before = ticketRepository.count();

        JsonNode proposal = json(mvc.perform(chat(null,
                "PDF export crashes every time for invoices over 50 pages. Please raise a ticket."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWAITING_CONFIRMATION"))
                .andExpect(jsonPath("$.pendingAction.toolName").value("create_support_ticket"))
                .andExpect(jsonPath("$.pendingAction.details.priority").value("HIGH"))
                .andReturn());

        assertThat(ticketRepository.count()).as("nothing written before confirmation").isEqualTo(before);

        String actionId = proposal.get("pendingAction").get("actionId").asText();
        mvc.perform(post("/api/agent/actions/" + actionId + "/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.reply").value(org.hamcrest.Matchers.containsString("TCK-1004")))
                .andExpect(jsonPath("$.toolExecutions[0].status").value("SUCCESS"));

        assertThat(ticketRepository.count()).isEqualTo(before + 1);

        // A second click on the same card must not create a second ticket.
        mvc.perform(post("/api/agent/actions/" + actionId + "/confirm"))
                .andExpect(status().isConflict());
        assertThat(ticketRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void rejectedActionCreatesNothing() throws Exception {
        long before = ticketRepository.count();
        JsonNode proposal = json(mvc.perform(chat(null, "The dashboard is broken, please create a ticket"))
                .andExpect(jsonPath("$.status").value("AWAITING_CONFIRMATION")).andReturn());
        String actionId = proposal.get("pendingAction").get("actionId").asText();

        mvc.perform(post("/api/agent/actions/" + actionId + "/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.toolExecutions[0].status").value("DECLINED"));
        assertThat(ticketRepository.count()).isEqualTo(before);
    }

    @Test
    void newMessageSupersedesOpenConfirmation() throws Exception {
        JsonNode proposal = json(mvc.perform(chat(null, "Export is broken, raise a ticket"))
                .andExpect(jsonPath("$.status").value("AWAITING_CONFIRMATION")).andReturn());
        String conversationId = proposal.get("conversationId").asText();
        String actionId = proposal.get("pendingAction").get("actionId").asText();

        mvc.perform(chat(conversationId, "Actually, how do I export invoices to PDF?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.toolExecutions[0].status").value("DECLINED"));

        mvc.perform(post("/api/agent/actions/" + actionId + "/confirm")).andExpect(status().isConflict());
    }

    @Test
    void rejectsBlankMessage() throws Exception {
        mvc.perform(chat(null, "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.startsWith("message")));
    }

    @Test
    void unknownConversationIs404() throws Exception {
        mvc.perform(chat("00000000-0000-0000-0000-000000000000", "hello"))
                .andExpect(status().isNotFound());
    }

    @Test
    void clearConversation() throws Exception {
        JsonNode r = json(mvc.perform(chat(null, "hello")).andReturn());
        String id = r.get("conversationId").asText();
        mvc.perform(delete("/api/agent/conversations/" + id)).andExpect(status().isNoContent());
        mvc.perform(chat(id, "hello again")).andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.RequestBuilder chat(String conversationId, String message)
            throws Exception {
        java.util.Map<String, String> body = new java.util.HashMap<String, String>();
        body.put("conversationId", conversationId);
        body.put("message", message);
        return post("/api/agent/chat").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
