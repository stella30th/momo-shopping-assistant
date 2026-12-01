package com.momoassistant.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tiny builder for Gemini response schemas (OpenAPI subset). */
public final class Schema {

    private Schema() {}

    public static Map<String, Object> string(String description) {
        return Map.of("type", "STRING", "description", description);
    }

    public static Map<String, Object> enumOf(List<String> values, String description) {
        return Map.of("type", "STRING", "enum", values, "description", description);
    }

    public static Map<String, Object> integer(String description) {
        return Map.of("type", "INTEGER", "description", description);
    }

    public static Map<String, Object> bool(String description) {
        return Map.of("type", "BOOLEAN", "description", description);
    }

    public static Map<String, Object> number(String description) {
        return Map.of("type", "NUMBER", "description", description);
    }

    public static Map<String, Object> nullable(Map<String, Object> schema) {
        Map<String, Object> copy = new LinkedHashMap<>(schema);
        copy.put("nullable", true);
        return copy;
    }

    public static Map<String, Object> array(Map<String, Object> items) {
        return Map.of("type", "ARRAY", "items", items);
    }

    /** All listed properties are required (use {@link #nullable} for optional values). */
    public static Map<String, Object> object(Map<String, Map<String, Object>> properties) {
        return Map.of(
                "type", "OBJECT",
                "properties", properties,
                "required", List.copyOf(properties.keySet()),
                "propertyOrdering", List.copyOf(properties.keySet()));
    }

    /** Ordered property map helper. */
    @SafeVarargs
    public static Map<String, Map<String, Object>> props(Map.Entry<String, Map<String, Object>>... entries) {
        Map<String, Map<String, Object>> m = new LinkedHashMap<>();
        for (var e : entries) {
            m.put(e.getKey(), e.getValue());
        }
        return m;
    }
}
