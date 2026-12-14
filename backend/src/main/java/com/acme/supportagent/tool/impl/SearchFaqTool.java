package com.acme.supportagent.tool.impl;

import com.acme.supportagent.faq.dto.FaqSearchResultDto;
import com.acme.supportagent.faq.service.FaqService;
import com.acme.supportagent.tool.AgentTool;
import com.acme.supportagent.tool.ToolResult;
import com.acme.supportagent.tool.ToolSchemas;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class SearchFaqTool implements AgentTool {

    public static final String NAME = "search_faq";
    private static final int MAX_RESULTS = 3;

    private final FaqService faqService;
    private final ObjectMapper objectMapper;

    public SearchFaqTool(FaqService faqService, ObjectMapper objectMapper) {
        this.faqService = faqService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public String description() {
        return "Search Acme's FAQ knowledge base for how-to questions and general product information "
                + "(passwords, login, billing, exports, account settings). Use this before answering any "
                + "product question from memory. Returns up to 3 matching articles; an empty list means "
                + "no article matched.";
    }

    @Override
    public Map<String, Object> inputSchema() {
        Map<String, Object> props = new LinkedHashMap<String, Object>();
        props.put("query", ToolSchemas.string("Short search phrase, e.g. 'reset password' (2-200 characters)"));
        return ToolSchemas.object(props, "query");
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public void validateInput(Map<String, Object> input) {
        ToolSchemas.rejectUnknownKeys(input, "query");
        ToolSchemas.requiredString(input, "query", 2, 200);
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        String query = ToolSchemas.requiredString(input, "query", 2, 200);
        List<FaqSearchResultDto> hits = faqService.search(query, MAX_RESULTS);

        List<Map<String, Object>> articles = new ArrayList<Map<String, Object>>();
        for (FaqSearchResultDto hit : hits) {
            Map<String, Object> a = new LinkedHashMap<String, Object>();
            a.put("faqId", hit.getFaqId());
            a.put("question", hit.getQuestion());
            a.put("answer", hit.getAnswer());
            articles.add(a);
        }
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("query", query);
        body.put("resultCount", articles.size());
        body.put("results", articles);
        return ToolResult.success(toJson(body), "Found " + articles.size() + " FAQ article(s)");
    }

    @Override
    public String describeAction(Map<String, Object> input) {
        return "Search FAQ for '" + input.get("query") + "'";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize tool result", e);
        }
    }
}
