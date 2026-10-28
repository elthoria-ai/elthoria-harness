package ai.elthoria.contracts.integration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Versioned request for generating a confirmation-first interactive MCP plan.
 */
public record InteractiveMcpPlanRequest(
        String goal,
        Long campaignId,
        Map<String, Object> context
) {
    public static final String SCHEMA_VERSION = "elthoria.interactive-mcp-plan-request.v1";

    public InteractiveMcpPlanRequest {
        context = immutableMap(context);
    }

    private static <K, V> Map<K, V> immutableMap(Map<K, V> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
