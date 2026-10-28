package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationReference;

/**
 * Lookup port for stable world-simulation references.
 *
 * <p>An explicit lookup follows the legacy simulation service's not-found
 * behavior. An active-game lookup returns {@code null} when the campaign has
 * no running simulation.</p>
 */
public interface WorldSimulationReferencePort {

    WorldSimulationReference simulation(Long simulationId);

    WorldSimulationReference activeForGame(Long gameId);
}
