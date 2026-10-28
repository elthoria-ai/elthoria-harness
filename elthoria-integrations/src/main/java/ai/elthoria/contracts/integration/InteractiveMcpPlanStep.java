package ai.elthoria.contracts.integration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned preview of one interactive MCP action and its undo metadata.
 */
public record InteractiveMcpPlanStep(
        String id,
        String toolName,
        String toolDescription,
        String category,
        Map<String, Object> parameters,
        String expectedResult,
        List<String> affectedEntities,
        boolean canUndo,
        String undoDescription,
        String status,
        Object result,
        String error
) {
    public static final String SCHEMA_VERSION = "elthoria.interactive-mcp-plan-step.v1";

    public InteractiveMcpPlanStep {
        parameters = immutableMap(parameters);
        affectedEntities = affectedEntities == null ? List.of() : List.copyOf(affectedEntities);
    }

    private static <K, V> Map<K, V> immutableMap(Map<K, V> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
