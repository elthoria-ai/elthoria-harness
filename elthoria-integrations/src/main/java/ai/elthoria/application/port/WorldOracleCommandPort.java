package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldOracleChaosCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosState;
import ai.elthoria.contracts.simulation.WorldOracleFateCheckCommand;
import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleTableInjectionCommand;
import ai.elthoria.contracts.simulation.WorldOracleTableResult;
import ai.elthoria.contracts.simulation.WorldOracleTableUpdateCommand;

/**
 * Application boundary for explicit oracle mutations and fate rulings.
 */
public interface WorldOracleCommandPort {

    WorldOracleTableResult injectTable(
            Long simulationId,
            WorldOracleTableInjectionCommand command
    );

    WorldOracleTableResult updateTable(
            Long simulationId,
            String tableId,
            WorldOracleTableUpdateCommand command
    );

    void removeTable(Long simulationId, String tableId);

    WorldOracleChaosState setChaos(Long simulationId, WorldOracleChaosCommand command);

    WorldOracleFateResult fateCheck(
            Long simulationId,
            WorldOracleFateCheckCommand command
    );
}
