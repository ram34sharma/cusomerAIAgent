package com.acme.supportagent.tool;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small helpers to build JSON Schema maps in Java 8 (no Map.of). */
public final class ToolSchemas {

    private ToolSchemas() {
    }

    public static Map<String, Object> object(Map<String, Object> properties, String... required) {
        Map<String, Object> schema = new LinkedHashMap<String, Object>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", Arrays.asList(required));
        schema.put("additionalProperties", Boolean.FALSE);
        return schema;
    }

    public static Map<String, Object> string(String description) {
        Map<String, Object> p = new LinkedHashMap<String, Object>();
        p.put("type", "string");
        p.put("description", description);
        return p;
    }

    public static Map<String, Object> enumString(String description, List<String> values) {
        Map<String, Object> p = string(description);
        p.put("enum", values);
        return p;
    }

    /** Reads a required string, trims it and checks its length. */
    public static String requiredString(Map<String, Object> input, String key, int minLength, int maxLength) {
        Object value = input == null ? null : input.get(key);
        if (!(value instanceof String) || ((String) value).trim().isEmpty()) {
            throw new ToolInputException("'" + key + "' is required and must be a non-empty string");
        }
        String s = ((String) value).trim();
        if (s.length() < minLength || s.length() > maxLength) {
            throw new ToolInputException("'" + key + "' must be between " + minLength + " and "
                    + maxLength + " characters");
        }
        return s;
    }

    /** Rejects any input key the tool does not declare - the model may not smuggle in extra fields. */
    public static void rejectUnknownKeys(Map<String, Object> input, String... allowed) {
        if (input == null) {
            return;
        }
        List<String> allowedKeys = Arrays.asList(allowed);
        for (String key : input.keySet()) {
            if (!allowedKeys.contains(key)) {
                throw new ToolInputException("Unknown input field '" + key + "'");
            }
        }
    }
}
