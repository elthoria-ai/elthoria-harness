package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.travel.WorldTravelProjectionInput;
import ai.elthoria.worldsim.travel.WorldTravelProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads legacy travel payloads and delegates reusable player-contract projection.
 */
@Service
@RequiredArgsConstructor
public class WorldTravelAdapter implements WorldTravelStatusPort, WorldTravelCommandPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldTravelStatus read(Long simulationId) {
        return WorldTravelProjector.status(new WorldTravelProjectionInput(
                simulationService.travelStatus(simulationId), "activeTravel"));
    }

    @Override
    public WorldTravelCommandResult plan(Long simulationId, WorldTravelPlanCommand command) {
        return WorldTravelProjector.commandResult(new WorldTravelProjectionInput(
                simulationService.planTravel(simulationId, WorldTravelProjector.legacyRequest(command)),
                "plannedTravel"));
    }

    @Override
    public WorldTravelCommandResult cancel(Long simulationId) {
        return WorldTravelProjector.commandResult(new WorldTravelProjectionInput(
                simulationService.cancelTravel(simulationId), "cancelledTravel"));
    }
}
