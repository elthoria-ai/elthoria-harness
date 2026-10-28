package ai.elthoria.contracts.scene;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stable, presentation-neutral representation of a playable scene.
 *
 * <p>This is the first public seam between the deterministic world simulation and
 * clients such as Play, Studio, media providers, MCP, and campaign exporters. It
 * deliberately contains no persistence entities or provider-specific types.</p>
 */
public record SceneExperience(
        String schemaVersion,
        String id,
        int week,
        int index,
        String title,
        String locationId,
        String locationName,
        String scenario,
        List<Participant> cast,
        Map<String, String> motivations,
        List<Turn> turns,
        List<String> worldChanges,
        List<String> characterChanges,
        List<String> groupChanges,
        List<String> placeChanges,
        List<String> sourceRefs,
        String endReason,
        double tension,
        double visibility,
        MediaPlan media
) {
    public static final String SCHEMA_VERSION = "scene-experience.v1";

    public SceneExperience {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        cast = immutableList(cast);
        motivations = immutableMap(motivations);
        turns = immutableList(turns);
        worldChanges = immutableList(worldChanges);
        characterChanges = immutableList(characterChanges);
        groupChanges = immutableList(groupChanges);
        placeChanges = immutableList(placeChanges);
        sourceRefs = immutableList(sourceRefs);
        media = media == null ? MediaPlan.empty() : media;
    }

    public record Participant(String id, String name) {
    }

    /**
     * Client-safe turn projection. Private interior thoughts are intentionally not
     * part of the public scene contract.
     */
    public record Turn(
            int index,
            String actorId,
            String actorName,
            String actorKind,
            List<String> groupMemberIds,
            String speech,
            String action,
            String topic,
            String tone,
            List<String> referencedEntityIds,
            List<String> changedEntityIds,
            boolean responsive,
            boolean advancesScenario,
            double visibility,
            double emotionalHeat
    ) {
        public Turn {
            groupMemberIds = immutableList(groupMemberIds);
            referencedEntityIds = immutableList(referencedEntityIds);
            changedEntityIds = immutableList(changedEntityIds);
        }
    }

    /**
     * Media is a plan, not a vendor response. Providers can fill cues later and
     * clients can safely render a scene with an empty plan.
     */
    public record MediaPlan(List<MediaCue> cues) {
        public MediaPlan {
            cues = immutableList(cues);
        }

        public static MediaPlan empty() {
            return new MediaPlan(List.of());
        }
    }

    public record MediaCue(
            String id,
            String kind,
            String prompt,
            String assetRef,
            boolean optional
    ) {
    }

    private static <T> List<T> immutableList(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static <K, V> Map<K, V> immutableMap(Map<K, V> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
