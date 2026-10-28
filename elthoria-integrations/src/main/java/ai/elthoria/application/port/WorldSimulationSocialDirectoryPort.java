package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;

/** Read boundary for the player-facing people and factions directory. */
public interface WorldSimulationSocialDirectoryPort {
    WorldSimulationSocialDirectory read(Long simulationId);
}
