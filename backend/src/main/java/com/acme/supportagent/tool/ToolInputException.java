package com.acme.supportagent.tool;

/**
 * The model sent tool input that fails validation. The message is sent back to the model
 * as an error tool result so it can correct itself - it must therefore never contain secrets.
 */
public class ToolInputException extends RuntimeException {
    public ToolInputException(String message) {
        super(message);
    }
}
