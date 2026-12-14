package com.acme.supportagent.tool;

import com.acme.supportagent.llm.model.ToolDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The allow-list of tools. Spring injects every AgentTool bean; nothing else can ever be executed.
 * If the model asks for a name that is not here, the orchestrator returns an error to the model.
 */
@Component
public class ToolRegistry {

    private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);
    private static final String NAME_PATTERN = "[a-z][a-z0-9_]{1,63}";

    private final Map<String, AgentTool> toolsByName;

    public ToolRegistry(List<AgentTool> tools) {
        Map<String, AgentTool> map = new LinkedHashMap<String, AgentTool>();
        for (AgentTool tool : tools) {
            if (!tool.name().matches(NAME_PATTERN)) {
                throw new IllegalStateException("Invalid tool name: " + tool.name());
            }
            if (map.put(tool.name(), tool) != null) {
                throw new IllegalStateException("Duplicate tool name: " + tool.name());
            }
        }
        this.toolsByName = Collections.unmodifiableMap(map);
        log.info("Registered agent tools: {}", toolsByName.keySet());
    }

    public Optional<AgentTool> find(String name) {
        return Optional.ofNullable(name == null ? null : toolsByName.get(name));
    }

    public List<ToolDefinition> definitions() {
        List<ToolDefinition> defs = new ArrayList<ToolDefinition>();
        for (AgentTool tool : toolsByName.values()) {
            defs.add(tool.definition());
        }
        return defs;
    }
}
