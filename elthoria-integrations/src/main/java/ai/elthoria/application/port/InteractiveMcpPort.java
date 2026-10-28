package ai.elthoria.application.port;

import ai.elthoria.contracts.integration.InteractiveMcpPlanRequest;
import ai.elthoria.contracts.integration.InteractiveMcpPlanResponse;

/**
 * Application boundary for confirmation-first interactive MCP planning.
 */
public interface InteractiveMcpPort {

    InteractiveMcpPlanResponse generatePlan(InteractiveMcpPlanRequest request);

    String getInteractiveMcpSystemPrompt();
}
