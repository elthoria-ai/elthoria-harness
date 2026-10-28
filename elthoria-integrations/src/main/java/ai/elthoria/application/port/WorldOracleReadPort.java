package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldOracleSnapshot;

/**
 * Application boundary for the player-visible oracle snapshot.
 */
public interface WorldOracleReadPort {

    WorldOracleSnapshot read(Long simulationId);
}
