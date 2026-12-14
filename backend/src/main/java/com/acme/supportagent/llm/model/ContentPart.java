package com.acme.supportagent.llm.model;

/**
 * One piece of a message: plain text, a tool call (assistant side) or a tool result (user side).
 * Exactly one of text / toolCall / toolResult is set, matching the type.
 */
public class ContentPart {

    public enum Type { TEXT, TOOL_CALL, TOOL_RESULT }

    private Type type;
    private String text;
    private ToolCall toolCall;
    private ToolResultPart toolResult;

    public ContentPart() {
    }

    public static ContentPart text(String text) {
        ContentPart p = new ContentPart();
        p.type = Type.TEXT;
        p.text = text;
        return p;
    }

    public static ContentPart toolCall(ToolCall call) {
        ContentPart p = new ContentPart();
        p.type = Type.TOOL_CALL;
        p.toolCall = call;
        return p;
    }

    public static ContentPart toolResult(ToolResultPart result) {
        ContentPart p = new ContentPart();
        p.type = Type.TOOL_RESULT;
        p.toolResult = result;
        return p;
    }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public ToolCall getToolCall() { return toolCall; }
    public void setToolCall(ToolCall toolCall) { this.toolCall = toolCall; }
    public ToolResultPart getToolResult() { return toolResult; }
    public void setToolResult(ToolResultPart toolResult) { this.toolResult = toolResult; }
}
