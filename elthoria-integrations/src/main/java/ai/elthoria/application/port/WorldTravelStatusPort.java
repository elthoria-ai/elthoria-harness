package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldTravelStatus;

/**
 * Application boundary for reading the party's player-visible travel state.
 */
public interface WorldTravelStatusPort {

    WorldTravelStatus read(Long simulationId);
}
