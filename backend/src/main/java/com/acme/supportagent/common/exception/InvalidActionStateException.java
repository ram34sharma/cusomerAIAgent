package com.acme.supportagent.common.exception;

/** Thrown when e.g. an already-confirmed action is confirmed again. Mapped to HTTP 409. */
public class InvalidActionStateException extends RuntimeException {
    public InvalidActionStateException(String message) {
        super(message);
    }
}
