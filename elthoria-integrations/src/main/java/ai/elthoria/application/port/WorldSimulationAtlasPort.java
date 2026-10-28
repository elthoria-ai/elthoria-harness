package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationAtlas;

/** Read boundary for the player-facing living-world atlas. */
public interface WorldSimulationAtlasPort {
    WorldSimulationAtlas read(Long simulationId);
}
