package com.acme.supportagent.llm.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** "Please run tool {name} with {input}". The id links the later tool result back to this call. */
public class ToolCall {

    private String id;
    private String name;
    private Map<String, Object> input = new LinkedHashMap<String, Object>();

    public ToolCall() {
    }

    public ToolCall(String id, String name, Map<String, Object> input) {
        this.id = id;
        this.name = name;
        this.input = input == null ? new LinkedHashMap<String, Object>() : input;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Map<String, Object> getInput() { return input; }
    public void setInput(Map<String, Object> input) { this.input = input; }
}
