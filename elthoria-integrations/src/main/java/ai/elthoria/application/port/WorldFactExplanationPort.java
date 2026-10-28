package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldFactExplanation;

/**
 * Reusable read action for reasoning traces exposed to Studio, MCP, and external clients.
 */
public interface WorldFactExplanationPort {

    WorldFactExplanation explain(Long simulationId, String atomKey);
}
