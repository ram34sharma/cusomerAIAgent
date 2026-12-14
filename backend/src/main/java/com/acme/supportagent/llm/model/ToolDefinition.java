package com.acme.supportagent.llm.model;

import java.util.Map;

/** What the model is told about a tool: name, when to use it, and a JSON Schema for its input. */
public class ToolDefinition {

    private final String name;
    private final String description;
    private final Map<String, Object> inputSchema;

    public ToolDefinition(String name, String description, Map<String, Object> inputSchema) {
        this.name = name;
        this.description = description;
        this.inputSchema = inputSchema;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Map<String, Object> getInputSchema() { return inputSchema; }
}
