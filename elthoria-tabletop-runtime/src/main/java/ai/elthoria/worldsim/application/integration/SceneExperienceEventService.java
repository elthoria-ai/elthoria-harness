package ai.elthoria.worldsim.application.integration;

import ai.elthoria.application.port.SceneExperienceEventPort;
import ai.elthoria.application.port.SceneExperiencePort;
import ai.elthoria.contracts.integration.SceneExperienceEvent;
import ai.elthoria.contracts.integration.SceneExperienceEventPage;
import ai.elthoria.contracts.scene.SceneExperience;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Integration-facing event projection over the stable scene read model.
 *
 * <p>This does not introduce a second persistence path. Consumers can poll or
 * replay the same deterministic envelopes while webhook delivery is added later.</p>
 */
@Service
@RequiredArgsConstructor
public class SceneExperienceEventService implements SceneExperienceEventPort {

    private final SceneExperiencePort sceneExperienceService;
    private final SceneExperienceEventMapper mapper;

    @Override
    public List<SceneExperienceEvent> listForSimulation(Long simulationId) {
        return mapper.mapAll(simulationId, sceneExperienceService.listForSimulation(simulationId));
    }

    @Override
    public List<SceneExperienceEvent> forWeek(Long simulationId, int week) {
        List<SceneExperience> experiences =
                sceneExperienceService.forWeek(simulationId, week);
        return experiences == null ? null : mapper.mapAll(simulationId, experiences);
    }

    @Override
    public SceneExperienceEventPage pageForSimulation(Long simulationId, int cursor, int limit) {
        return SceneExperienceEventPage.from(listForSimulation(simulationId), cursor, limit);
    }

    @Override
    public SceneExperienceEventPage pageForWeek(Long simulationId, int week, int cursor, int limit) {
        List<SceneExperienceEvent> events = forWeek(simulationId, week);
        return events == null ? null : SceneExperienceEventPage.from(events, cursor, limit);
    }
}
