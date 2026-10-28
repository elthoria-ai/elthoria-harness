package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;

public interface WorldSimulationDecisionWorkbenchPort {

    WorldSimulationDecisionWorkbench read(Long simulationId);
}
