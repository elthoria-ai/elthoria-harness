package ai.elthoria.scene.experience;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Host-neutral projection from the simulation scene model to the stable player-facing
 * SceneExperience contract. Persistence, Spring, and generated-asset lookup stay outside
 * this class so the same projection can serve Play, Studio, exporters, and integrations.
 */
public final class SceneExperienceMapper {

    private final SceneExperienceMediaPlanner mediaPlanner;

    public SceneExperienceMapper(SceneExperienceMediaPlanner mediaPlanner) {
        this.mediaPlanner = Objects.requireNonNull(mediaPlanner, "mediaPlanner");
    }

    public SceneExperience map(Scene scene) {
        return map(scene, Map.of());
    }

    public SceneExperience map(Scene scene, Map<String, String> assetRefs) {
        Objects.requireNonNull(scene, "scene");

        return new SceneExperience(
                SceneExperience.SCHEMA_VERSION,
                scene.getId(),
                scene.getWeek(),
                scene.getIndex(),
                scene.getTitle(),
                scene.getLocationId(),
                scene.getLocationName(),
                scene.getScenario(),
                participants(scene),
                scene.getMotivations(),
                turns(scene),
                scene.getWorldChanges(),
                scene.getCharacterChanges(),
                scene.getGroupChanges(),
                scene.getPlaceChanges(),
                scene.getSourceRefs(),
                scene.getEndReason() == null ? null : scene.getEndReason().name(),
                scene.getTension(),
                scene.getVisibility(),
                mediaPlanner.plan(scene, assetRefs == null ? Map.of() : assetRefs)
        );
    }

    public List<SceneExperience> mapAll(List<Scene> scenes) {
        if (scenes == null || scenes.isEmpty()) {
            return List.of();
        }
        return scenes.stream()
                .filter(Objects::nonNull)
                .map(this::map)
                .toList();
    }

    private List<SceneExperience.Participant> participants(Scene scene) {
        List<String> ids = safe(scene.getCastIds());
        List<String> names = safe(scene.getCastNames());
        int size = Math.max(ids.size(), names.size());
        List<SceneExperience.Participant> participants = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            participants.add(new SceneExperience.Participant(
                    valueAt(ids, i),
                    valueAt(names, i)
            ));
        }
        return participants;
    }

    private List<SceneExperience.Turn> turns(Scene scene) {
        return safe(scene.getTurns()).stream()
                .filter(Objects::nonNull)
                .map(this::turn)
                .toList();
    }

    private SceneExperience.Turn turn(SceneTurn turn) {
        return new SceneExperience.Turn(
                turn.getIndex(),
                turn.getActorId(),
                turn.getActorName(),
                turn.getActorKind() == null ? null : turn.getActorKind().name(),
                turn.getGroupMemberIds(),
                turn.getSpeech(),
                turn.getAction(),
                turn.getTopic(),
                turn.getTone(),
                turn.getReferencedEntityIds(),
                turn.getChangedEntityIds(),
                turn.isResponsive(),
                turn.isAdvancesScenario(),
                turn.getVisibility(),
                turn.getEmotionalHeat()
        );
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static String valueAt(List<String> values, int index) {
        return index < values.size() ? values.get(index) : null;
    }
}
