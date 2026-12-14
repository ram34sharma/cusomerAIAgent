package com.acme.supportagent.config;

import com.acme.supportagent.llm.LlmClient;
import com.acme.supportagent.llm.anthropic.AnthropicLlmClient;
import com.acme.supportagent.llm.mock.MockLlmClient;
import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/** Chooses the LlmClient implementation from configuration - the rest of the code never knows which. */
@Configuration
public class LlmClientConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmClientConfig.class);

    @Bean
    public LlmClient llmClient(LlmProperties props, ObjectMapper objectMapper) {
        log.info("Configuring LLM client: {}", props);
        String provider = props.getProvider() == null ? "" : props.getProvider().trim().toLowerCase();
        if ("mock".equals(provider)) {
            return new MockLlmClient(objectMapper);
        }
        if ("anthropic".equals(provider)) {
            if (props.getApiKey() == null || props.getApiKey().trim().isEmpty()) {
                // Fail fast at startup with a clear message instead of failing on the first chat.
                throw new IllegalStateException(
                        "agent.llm.provider=anthropic but ANTHROPIC_API_KEY is not set");
            }
            AnthropicClient client = AnthropicOkHttpClient.builder()
                    .apiKey(props.getApiKey().trim())
                    .timeout(Duration.ofSeconds(props.getTimeoutSeconds()))
                    .maxRetries(props.getMaxRetries())
                    .build();
            return new AnthropicLlmClient(client, props);
        }
        throw new IllegalStateException("Unknown agent.llm.provider '" + props.getProvider()
                + "' (expected 'mock' or 'anthropic')");
    }

    /** Dedicated, bounded pool for tool execution so a slow tool can be timed out. */
    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService toolExecutor() {
        final AtomicInteger counter = new AtomicInteger();
        return Executors.newFixedThreadPool(4, new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "agent-tool-" + counter.incrementAndGet());
                t.setDaemon(true);
                return t;
            }
        });
    }
}
