package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationNetwork;

/**
 * Application boundary for the coherent player-facing social and intrigue network projection.
 */
public interface WorldSimulationNetworkPort {

    WorldSimulationNetwork read(Long simulationId);
}
