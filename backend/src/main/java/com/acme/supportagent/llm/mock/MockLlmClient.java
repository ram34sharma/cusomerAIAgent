package com.acme.supportagent.llm.mock;

import com.acme.supportagent.llm.LlmClient;
import com.acme.supportagent.llm.model.ContentPart;
import com.acme.supportagent.llm.model.LlmMessage;
import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;
import com.acme.supportagent.llm.model.LlmRole;
import com.acme.supportagent.llm.model.StopReason;
import com.acme.supportagent.llm.model.ToolCall;
import com.acme.supportagent.llm.model.ToolResultPart;
import com.acme.supportagent.tool.impl.CheckTicketStatusTool;
import com.acme.supportagent.tool.impl.CreateTicketTool;
import com.acme.supportagent.tool.impl.SearchFaqTool;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based stand-in for a real LLM. It produces exactly the same LlmResponse shapes (tool calls,
 * final text) so the whole agent - loop, tools, confirmation, UI - runs offline, free and
 * deterministically. It is NOT intelligent: it only recognizes a few keyword patterns.
 */
public class MockLlmClient implements LlmClient {

    private static final Pattern TICKET_ID = Pattern.compile("(?i)\\bTCK-\\d{1,9}\\b");
    private static final Pattern CREATE_INTENT = Pattern.compile(
            "(?i)\\b(create|raise|open|log|file|submit)\\b.*\\bticket\\b"
          + "|\\b(broken|crash(es|ed|ing)?|not working|fails?|failing|bug|error)\\b");
    private static final Pattern HOW_TO = Pattern.compile("(?i)\\b(how|what|where|why|can i)\\b");
    private static final Pattern GREETING = Pattern.compile("(?i)^\\s*(hi|hello|hey|good (morning|afternoon|evening))\\b.{0,20}$");
    private static final Pattern URGENT = Pattern.compile("(?i)\\b(urgent|asap|down|crash(es|ed|ing)?|data loss|blocked|cannot work)\\b");

    private final ObjectMapper objectMapper;

    public MockLlmClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String providerName() {
        return "mock";
    }

    @Override
    public LlmResponse chat(LlmRequest request) {
        List<LlmMessage> history = request.getMessages();
        LlmMessage last = history.get(history.size() - 1);

        List<ToolResultPart> results = new ArrayList<ToolResultPart>();
        String userText = null;
        for (ContentPart p : last.getParts()) {
            if (p.getType() == ContentPart.Type.TOOL_RESULT) {
                results.add(p.getToolResult());
            } else if (p.getType() == ContentPart.Type.TEXT) {
                userText = p.getText();
            }
        }
        // A new question after tool results (merged into one user message) -> plan for the question.
        if (userText != null) {
            return plan(userText);
        }
        return summarize(results, findCalls(history));
    }

    // ------------------------------------------------------------------ "intent detection"

    private LlmResponse plan(String text) {
        if (GREETING.matcher(text).find()) {
            return answer("Hello! I can search our FAQ, check a ticket (e.g. TCK-1002), or create a support ticket. "
                    + "How can I help?");
        }
        List<ToolCall> calls = new ArrayList<ToolCall>();
        Set<String> ticketIds = new LinkedHashSet<String>();
        Matcher m = TICKET_ID.matcher(text);
        while (m.find()) {
            ticketIds.add(m.group().toUpperCase(Locale.ROOT));
        }
        for (String id : ticketIds) {
            calls.add(call(CheckTicketStatusTool.NAME, Collections.<String, Object>singletonMap("ticketId", id)));
        }
        if (ticketIds.isEmpty() && CREATE_INTENT.matcher(text).find()) {
            Map<String, Object> input = new LinkedHashMap<String, Object>();
            input.put("subject", subjectFrom(text));
            input.put("description", text.length() >= 10 ? text : text + " (no further details)");
            input.put("priority", URGENT.matcher(text).find() ? "HIGH" : "MEDIUM");
            calls.add(call(CreateTicketTool.NAME, input));
            return toolUse("I've prepared a support ticket for you. Please review it and click Confirm to create it.", calls);
        }
        if (calls.isEmpty() || HOW_TO.matcher(text).find()) {
            calls.add(call(SearchFaqTool.NAME, Collections.<String, Object>singletonMap("query", truncate(text, 200))));
        }
        return toolUse("", calls);
    }

    // ------------------------------------------------------------------ "reasoning over tool results"

    private LlmResponse summarize(List<ToolResultPart> results, Map<String, ToolCall> callsById) {
        List<String> paragraphs = new ArrayList<String>();
        for (ToolResultPart result : results) {
            ToolCall call = callsById.get(result.getToolCallId());
            String tool = call == null ? "" : call.getName();
            Map<String, Object> data = parse(result.getContent());
            if (CheckTicketStatusTool.NAME.equals(tool)) {
                paragraphs.add(result.isError()
                        ? "I couldn't find that ticket: " + data.get("error") + " Please check the ID."
                        : "Ticket " + data.get("ticketId") + " (\"" + data.get("subject") + "\") is currently "
                          + data.get("status") + " with " + data.get("priority") + " priority. Last updated "
                          + data.get("updatedAt") + ".");
            } else if (SearchFaqTool.NAME.equals(tool)) {
                paragraphs.add(faqParagraph(result, data));
            } else if (CreateTicketTool.NAME.equals(tool)) {
                paragraphs.add(result.isError()
                        ? "Okay, I have not created the ticket. Let me know if you need anything else."
                        : "Done! Your ticket " + data.get("ticketId") + " has been created with "
                          + data.get("priority") + " priority. Our team will get back to you soon.");
            } else if (result.isError()) {
                paragraphs.add("Something went wrong: " + data.get("error"));
            }
        }
        if (paragraphs.isEmpty()) {
            paragraphs.add("Sorry, I couldn't find anything useful. Would you like me to create a support ticket?");
        }
        StringBuilder sb = new StringBuilder();
        for (String p : paragraphs) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(p);
        }
        return answer(sb.toString());
    }

    @SuppressWarnings("unchecked")
    private static String faqParagraph(ToolResultPart result, Map<String, Object> data) {
        if (result.isError()) {
            return "The FAQ search failed: " + data.get("error");
        }
        List<Map<String, Object>> articles = (List<Map<String, Object>>) data.get("results");
        if (articles == null || articles.isEmpty()) {
            return "I couldn't find an FAQ article about that. Would you like me to create a support ticket?";
        }
        Map<String, Object> best = articles.get(0);
        return "Here's what I found in our FAQ:\n\n**" + best.get("question") + "**\n" + best.get("answer");
    }

    // ------------------------------------------------------------------ helpers

    private static Map<String, ToolCall> findCalls(List<LlmMessage> history) {
        Map<String, ToolCall> byId = new HashMap<String, ToolCall>();
        for (LlmMessage m : history) {
            if (m.getRole() == LlmRole.ASSISTANT) {
                for (ToolCall c : m.getToolCalls()) {
                    byId.put(c.getId(), c);
                }
            }
        }
        return byId;
    }

    private Map<String, Object> parse(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() { });
        } catch (IOException e) {
            return Collections.<String, Object>singletonMap("error", "unreadable tool result");
        }
    }

    private static ToolCall call(String name, Map<String, Object> input) {
        return new ToolCall("mock_" + UUID.randomUUID().toString().substring(0, 8), name,
                new LinkedHashMap<String, Object>(input));
    }

    private static LlmResponse answer(String text) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        parts.add(ContentPart.text(text));
        return new LlmResponse(StopReason.END_TURN, new LlmMessage(LlmRole.ASSISTANT, parts));
    }

    private static LlmResponse toolUse(String text, List<ToolCall> calls) {
        List<ContentPart> parts = new ArrayList<ContentPart>();
        if (!text.isEmpty()) {
            parts.add(ContentPart.text(text));
        }
        for (ToolCall c : calls) {
            parts.add(ContentPart.toolCall(c));
        }
        return new LlmResponse(StopReason.TOOL_USE, new LlmMessage(LlmRole.ASSISTANT, parts));
    }

    private static String subjectFrom(String text) {
        String firstSentence = text.split("[.!?\\n]")[0].trim();
        String subject = truncate(firstSentence.isEmpty() ? text.trim() : firstSentence, 100);
        return subject.length() < 5 ? "Support request: " + subject : subject;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
