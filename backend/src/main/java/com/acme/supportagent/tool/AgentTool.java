package com.acme.supportagent.tool;

import com.acme.supportagent.llm.model.ToolDefinition;

import java.util.Map;

/**
 * A capability the agent may use. This is the Command pattern: the LLM chooses WHICH command
 * and WHAT input; the orchestrator decides WHETHER and WHEN it actually runs.
 *
 * Rules for implementations:
 *  - Validate every input field (the model is not trusted).
 *  - Call services, never repositories, SQL, shell or reflection.
 *  - Return facts as JSON; never return instructions for the model.
 */
public interface AgentTool {

    /** Unique name the model uses, e.g. "search_faq". Pattern: [a-z_]+ */
    String name();

    /** Tells the model WHEN to use this tool. This text is effectively part of the program. */
    String description();

    /** JSON Schema of the input object. */
    Map<String, Object> inputSchema();

    /** True for tools with side effects: the orchestrator then asks a human before execute(). */
    boolean requiresConfirmation();

    /** Throws ToolInputException when the input is invalid. Called before confirmation and before execute. */
    void validateInput(Map<String, Object> input);

    /** Runs the tool. Only ever called with input that passed validateInput. */
    ToolResult execute(Map<String, Object> input);

    /** One line shown on the confirmation card, e.g. "Create HIGH priority ticket: PDF export crashes". */
    String describeAction(Map<String, Object> input);

    default ToolDefinition definition() {
        return new ToolDefinition(name(), description(), inputSchema());
    }
}
