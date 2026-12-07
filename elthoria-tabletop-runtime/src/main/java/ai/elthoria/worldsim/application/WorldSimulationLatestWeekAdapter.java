package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationLatestWeekPort;
import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.latestweek.WorldSimulationLatestWeekProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorldSimulationLatestWeekAdapter implements WorldSimulationLatestWeekPort {

    private final WorldSimulationService simulationService;

    @Override
    @Transactional(readOnly = true)
    public WorldSimulationLatestWeek read(Long simulationId) {
        return WorldSimulationLatestWeekProjector.project(
                simulationId,
                simulationService.latestWeekResult(simulationId).orElse(null));
    }
}
