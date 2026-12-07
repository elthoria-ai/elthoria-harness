package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.SceneExperiencePort;
import ai.elthoria.application.port.WorldSimulationReadPort;
import ai.elthoria.contracts.scene.SceneExperience;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application-facing read model for scene clients. The persistence and simulation
 * representations remain unchanged while consumers move to SceneExperience.
 */
@Service
@RequiredArgsConstructor
public class SceneExperienceService implements SceneExperiencePort {

    private final WorldSimulationReadPort simulationService;

    @Override
    public List<SceneExperience> listForSimulation(Long simulationId) {
        return simulationService.listForSimulation(simulationId);
    }

    @Override
    public List<SceneExperience> forWeek(Long simulationId, int week) {
        return simulationService.forWeek(simulationId, week);
    }
}
