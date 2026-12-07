package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationOverviewPort;
import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.overview.WorldSimulationOverviewProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorldSimulationOverviewAdapter implements WorldSimulationOverviewPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationOverview read(Long simulationId) {
        var state = simulationService.getState(simulationId);
        var entity = simulationService.simulation(simulationId);
        var latest = state.getWeek() > 0
                ? simulationService.weekResult(simulationId, state.getWeek() - 1) : null;
        return WorldSimulationOverviewProjector.project(simulationId, entity.getName(), state, latest);
    }
}
