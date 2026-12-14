package com.acme.supportagent.agent.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public class ChatRequest {

    /** Null/absent on the first message; afterwards the id returned by the server. */
    @Pattern(regexp = "^[0-9a-f-]{36}$", message = "must be a conversation id returned by the server")
    private String conversationId;

    @NotBlank
    @Size(max = 2000)
    private String message;

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
