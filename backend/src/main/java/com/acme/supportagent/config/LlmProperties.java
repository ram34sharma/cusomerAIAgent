package com.acme.supportagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** LLM settings, bound from "agent.llm.*". The API key comes from the ANTHROPIC_API_KEY env variable. */
@ConfigurationProperties(prefix = "agent.llm")
public class LlmProperties {

    /** "mock" (no key needed) or "anthropic". */
    private String provider = "mock";
    private String model = "claude-opus-5-5";
    private String apiKey;
    private long maxTokens = 16000;
    private int timeoutSeconds = 60;
    private int maxRetries = 2;
    /** low | medium | high | xhigh | max - how much the model thinks before answering. */
    private String effort = "medium";
    /** If the model declines a request, let the API retry on a fallback model automatically. */
    private boolean fallbacksEnabled = true;

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public long getMaxTokens() { return maxTokens; }
    public void setMaxTokens(long maxTokens) { this.maxTokens = maxTokens; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public String getEffort() { return effort; }
    public void setEffort(String effort) { this.effort = effort; }
    public boolean isFallbacksEnabled() { return fallbacksEnabled; }
    public void setFallbacksEnabled(boolean fallbacksEnabled) { this.fallbacksEnabled = fallbacksEnabled; }

    /** Never prints the key. */
    @Override
    public String toString() {
        return "LlmProperties{provider=" + provider + ", model=" + model + ", effort=" + effort
                + ", apiKeySet=" + (apiKey != null && !apiKey.trim().isEmpty()) + "}";
    }
}
