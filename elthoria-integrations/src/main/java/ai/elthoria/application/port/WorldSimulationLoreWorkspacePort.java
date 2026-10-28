package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;

/**
 * Provider-neutral read boundary for the campaign lore workspace.
 */
public interface WorldSimulationLoreWorkspacePort {

    WorldSimulationLoreWorkspace read(Long simulationId);
}
