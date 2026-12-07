package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationReadPort;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.model.WeekResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * World-simulation adapter for the provider-neutral scene read port.
 *
 * <p>Persistence-backed {@link WeekResult} values are mapped here so Play,
 * Studio, REST, and MCP consumers do not need to know the simulation storage
 * model.</p>
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationSceneReadAdapter implements WorldSimulationReadPort {

    private final WorldSimulationService simulationService;
    private final SceneExperienceMapper mapper;

    @Override
    public List<SceneExperience> listForSimulation(Long simulationId) {
        return simulationService.listWeekResults(simulationId).stream()
                .flatMap(result -> mapper.mapAll(result.getScenes()).stream())
                .toList();
    }

    @Override
    public List<SceneExperience> forWeek(Long simulationId, int week) {
        WeekResult result = simulationService.weekResult(simulationId, week);
        return result == null ? null : mapper.mapAll(result.getScenes());
    }
}
