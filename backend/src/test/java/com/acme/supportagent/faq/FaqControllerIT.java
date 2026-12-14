package com.acme.supportagent.faq;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "agent.llm.provider=mock")
@AutoConfigureMockMvc
class FaqControllerIT {

    @Autowired MockMvc mvc;

    @Test
    void bestMatchFirst() throws Exception {
        mvc.perform(get("/api/faqs/search").param("query", "reset password"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("How do I reset my password?"));
    }

    @Test
    void noMatchReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/faqs/search").param("query", "quantum teleportation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void tooShortQueryIs400() throws Exception {
        mvc.perform(get("/api/faqs/search").param("query", "a")).andExpect(status().isBadRequest());
    }
}
