package com.acme.supportagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.util.Arrays;
import java.util.List;

/** Guard rails of the agent loop, bound from the "agent.*" keys in application.yml. */
@Validated
@ConfigurationProperties(prefix = "agent")
public class AgentProperties {

    /** Max LLM calls per user turn - the infinite-loop guard. */
    @Min(1) @Max(10)
    private int maxIterations = 5;

    /** Max tool calls accepted from ONE model response; extra calls get an error result. */
    @Min(1) @Max(10)
    private int maxToolCallsPerResponse = 4;

    /** Each tool execution is cancelled after this many seconds. */
    @Min(1) @Max(60)
    private int toolTimeoutSeconds = 10;

    /** Browser origins allowed to call the API (the Vite dev server by default). */
    private List<String> corsAllowedOrigins = Arrays.asList("http://localhost:5173");

    public int getMaxIterations() { return maxIterations; }
    public void setMaxIterations(int maxIterations) { this.maxIterations = maxIterations; }
    public int getMaxToolCallsPerResponse() { return maxToolCallsPerResponse; }
    public void setMaxToolCallsPerResponse(int v) { this.maxToolCallsPerResponse = v; }
    public int getToolTimeoutSeconds() { return toolTimeoutSeconds; }
    public void setToolTimeoutSeconds(int toolTimeoutSeconds) { this.toolTimeoutSeconds = toolTimeoutSeconds; }
    public List<String> getCorsAllowedOrigins() { return corsAllowedOrigins; }
    public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) { this.corsAllowedOrigins = corsAllowedOrigins; }
}
