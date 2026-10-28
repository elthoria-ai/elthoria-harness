package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;

/**
 * Application boundary for the reusable world-simulation settings workspace.
 */
public interface WorldSimulationSettingsReadPort {

    WorldSimulationSettingsWorkspace read(Long simulationId);
}
