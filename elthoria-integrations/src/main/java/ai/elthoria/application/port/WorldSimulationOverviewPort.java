package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationOverview;

/**
 * Application boundary for the allowlisted player-facing world overview.
 */
public interface WorldSimulationOverviewPort {

    WorldSimulationOverview read(Long simulationId);
}
