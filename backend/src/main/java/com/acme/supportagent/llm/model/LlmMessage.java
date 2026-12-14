package com.acme.supportagent.llm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.ArrayList;
import java.util.List;

/**
 * One entry of the conversation history in a provider-independent shape.
 *
 * providerPayload: an optional, opaque copy of the message exactly as the provider returned it
 * (e.g. Claude's thinking blocks). Providers that need their own blocks replayed unchanged read it;
 * everything else in the application ignores it.
 */
public class LlmMessage {

    private LlmRole role;
    private List<ContentPart> parts = new ArrayList<ContentPart>();
    private String provider;
    private String providerPayload;

    public LlmMessage() {
    }

    public LlmMessage(LlmRole role, List<ContentPart> parts) {
        this.role = role;
        this.parts = parts;
    }

    public static LlmMessage userText(String text) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        parts.add(ContentPart.text(text));
        return new LlmMessage(LlmRole.USER, parts);
    }

    public static LlmMessage toolResults(List<ToolResultPart> results) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        for (ToolResultPart r : results) {
            parts.add(ContentPart.toolResult(r));
        }
        return new LlmMessage(LlmRole.USER, parts);
    }

    /** All text parts joined - convenient for displaying an assistant reply. */
    @JsonIgnore
    public String getJoinedText() {
        StringBuilder sb = new StringBuilder();
        for (ContentPart p : parts) {
            if (p.getType() == ContentPart.Type.TEXT && p.getText() != null) {
                if (sb.length() > 0) {
                    sb.append("\n\n");
                }
                sb.append(p.getText());
            }
        }
        return sb.toString();
    }

    @JsonIgnore
    public List<ToolCall> getToolCalls() {
        List<ToolCall> calls = new ArrayList<ToolCall>();
        for (ContentPart p : parts) {
            if (p.getType() == ContentPart.Type.TOOL_CALL) {
                calls.add(p.getToolCall());
            }
        }
        return calls;
    }

    public LlmRole getRole() { return role; }
    public void setRole(LlmRole role) { this.role = role; }
    public List<ContentPart> getParts() { return parts; }
    public void setParts(List<ContentPart> parts) { this.parts = parts; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getProviderPayload() { return providerPayload; }
    public void setProviderPayload(String providerPayload) { this.providerPayload = providerPayload; }
}
