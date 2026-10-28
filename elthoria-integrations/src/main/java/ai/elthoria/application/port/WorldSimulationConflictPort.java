package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationConflict;

/**
 * Application boundary for the coherent player-facing pressure and predicament projection.
 */
public interface WorldSimulationConflictPort {

    WorldSimulationConflict read(Long simulationId);
}
