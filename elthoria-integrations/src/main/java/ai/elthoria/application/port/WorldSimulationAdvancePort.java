package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;

/**
 * Application boundary for deliberately advancing a living world's clock.
 */
public interface WorldSimulationAdvancePort {

    WorldSimulationAdvanceResult advance(
            Long simulationId,
            WorldSimulationAdvanceCommand command
    );
}
