package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;

/**
 * Provider-neutral read boundary for learned simulation rule-weight history.
 */
public interface RuleWeightHistoryReadPort {

    RuleWeightVersionHistory history(Long simulationId);
}
