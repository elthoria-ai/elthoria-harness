package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationAdvancePort;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.advanceprojection.WorldSimulationAdvanceProjector;
import ai.elthoria.worldsim.model.WeekResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application adapter that keeps legacy engine models behind the world-turn port.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationAdvanceAdapter implements WorldSimulationAdvancePort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationAdvanceResult advance(
            Long simulationId,
            WorldSimulationAdvanceCommand command
    ) {
        int fromWeek = simulationService.simulation(simulationId).getCurrentWeek();
        List<WeekResult> results = simulationService.advance(
                simulationId, WorldSimulationAdvanceProjector.request(command));
        return WorldSimulationAdvanceProjector.result(simulationId, fromWeek, results);
    }

}
