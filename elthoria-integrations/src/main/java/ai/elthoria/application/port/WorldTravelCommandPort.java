package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;

/**
 * Application boundary for planning and cancelling party journeys.
 */
public interface WorldTravelCommandPort {

    WorldTravelCommandResult plan(Long simulationId, WorldTravelPlanCommand command);

    WorldTravelCommandResult cancel(Long simulationId);
}
