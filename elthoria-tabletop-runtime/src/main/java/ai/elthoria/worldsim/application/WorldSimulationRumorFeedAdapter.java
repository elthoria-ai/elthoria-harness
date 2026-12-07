package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationRumorFeedPort;
import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.rumor.WorldSimulationRumorFeedProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorldSimulationRumorFeedAdapter implements WorldSimulationRumorFeedPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationRumorFeed read(Long simulationId) {
        return WorldSimulationRumorFeedProjector.project(
                simulationId,
                simulationService.getState(simulationId),
                simulationService.latestWeekResult(simulationId).orElse(null));
    }
}
