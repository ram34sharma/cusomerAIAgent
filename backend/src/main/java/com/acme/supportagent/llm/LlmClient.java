package com.acme.supportagent.llm;

import com.acme.supportagent.llm.model.LlmRequest;
import com.acme.supportagent.llm.model.LlmResponse;

/**
 * The provider-independent port to "a model that can call tools".
 * Implementations: AnthropicLlmClient (real), MockLlmClient (offline, deterministic).
 * The orchestrator depends ONLY on this interface - like coding to a DAO interface in J2EE.
 *
 * @throws com.acme.supportagent.common.exception.LlmUnavailableException when the provider fails
 */
public interface LlmClient {

    LlmResponse chat(LlmRequest request);

    /** Short provider name stored with each assistant message, e.g. "anthropic" or "mock". */
    String providerName();
}
