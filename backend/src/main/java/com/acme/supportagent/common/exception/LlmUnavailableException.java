package com.acme.supportagent.common.exception;

/** The LLM provider could not be reached, timed out, or rejected the call. Mapped to HTTP 503. */
public class LlmUnavailableException extends RuntimeException {
    public LlmUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
