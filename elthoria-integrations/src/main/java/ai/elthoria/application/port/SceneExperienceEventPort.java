package ai.elthoria.application.port;

import ai.elthoria.contracts.integration.SceneExperienceEvent;
import ai.elthoria.contracts.integration.SceneExperienceEventPage;

import java.util.List;

/**
 * Provider-neutral projection port for replayable scene integration events.
 */
public interface SceneExperienceEventPort {

    List<SceneExperienceEvent> listForSimulation(Long simulationId);

    List<SceneExperienceEvent> forWeek(Long simulationId, int week);

    SceneExperienceEventPage pageForSimulation(Long simulationId, int cursor, int limit);

    SceneExperienceEventPage pageForWeek(Long simulationId, int week, int cursor, int limit);
}
