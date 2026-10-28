package ai.elthoria.contracts.integration;

import java.util.List;

/**
 * Versioned interactive MCP plan returned before any campaign mutation.
 */
public record InteractiveMcpPlanResponse(
        boolean success,
        String message,
        List<InteractiveMcpPlanStep> steps,
        String planId
) {
    public static final String SCHEMA_VERSION = "elthoria.interactive-mcp-plan-response.v1";

    public InteractiveMcpPlanResponse {
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
