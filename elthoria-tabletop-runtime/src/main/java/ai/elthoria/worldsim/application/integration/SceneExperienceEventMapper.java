package ai.elthoria.worldsim.application.integration;

import ai.elthoria.contracts.integration.SceneExperienceEvent;
import ai.elthoria.contracts.scene.SceneExperience;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Maps the Play read model to a deterministic integration event.
 */
@Component
public class SceneExperienceEventMapper {

    public SceneExperienceEvent map(Long simulationId, SceneExperience experience) {
        Objects.requireNonNull(simulationId, "simulationId");
        Objects.requireNonNull(experience, "experience");

        String subject = subject(experience);
        return new SceneExperienceEvent(
                SceneExperienceEvent.SCHEMA_VERSION,
                "scene-experience:" + simulationId + ":" + subject,
                SceneExperienceEvent.TYPE,
                subject,
                simulationId,
                experience.week(),
                experience.index(),
                experience
        );
    }

    public List<SceneExperienceEvent> mapAll(Long simulationId, List<SceneExperience> experiences) {
        if (experiences == null || experiences.isEmpty()) {
            return List.of();
        }
        return experiences.stream()
                .filter(Objects::nonNull)
                .map(experience -> map(simulationId, experience))
                .toList();
    }

    private static String subject(SceneExperience experience) {
        return experience.id() == null || experience.id().isBlank()
                ? "week-" + experience.week() + "-scene-" + experience.index()
                : experience.id();
    }
}
