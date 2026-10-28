package ai.elthoria.worldsim.model;

import java.util.ArrayList;
import java.util.List;

/** Internal deterministic candidate representation used by the simulation engine. */
public record NarrativeCandidate(
        String id,
        Kind kind,
        int week,
        String title,
        String summary,
        String sourceKind,
        String sourceId,
        String targetId,
        String targetName,
        String locationId,
        String locationLabel,
        double plausibility,
        double urgency,
        double risk,
        double informationValue,
        Integer expiresInWeeks,
        List<String> evidenceLabels,
        List<String> tags,
        List<Choice> choices
) {
    public static final String SCHEMA_VERSION = "elthoria.world-narrative-candidate.v1";

    public enum Kind {
        PLAYER_ACTION,
        POSSIBLE_EVENT,
        QUEST,
        STORY_THREAD
    }

    public record Choice(
            String id,
            String label,
            String actionId,
            String branchKey,
            List<String> traits,
            List<String> sourceEventIds,
            List<String> sourcePressurePacketIds,
            List<String> sourceSituationIds) {
        public Choice(String id, String label, String actionId, String branchKey) {
            this(id, label, actionId, branchKey, List.of(), List.of(), List.of(), List.of());
        }

        public Choice(String id, String label, String actionId, String branchKey, List<String> traits) {
            this(id, label, actionId, branchKey, traits, List.of(), List.of(), List.of());
        }

        public Choice {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("choice id must not be blank");
            }
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("choice label must not be blank");
            }
            id = id.trim();
            label = label.trim();
            actionId = actionId == null || actionId.isBlank() ? null : actionId.trim();
            branchKey = branchKey == null || branchKey.isBlank() ? null : branchKey.trim();
            traits = clean(traits);
            sourceEventIds = clean(sourceEventIds);
            sourcePressurePacketIds = clean(sourcePressurePacketIds);
            sourceSituationIds = clean(sourceSituationIds);
        }
    }

    public NarrativeCandidate {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("candidate id must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("candidate title must not be blank");
        }
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("candidate summary must not be blank");
        }
        id = id.trim();
        title = title.trim();
        summary = summary.trim();
        sourceKind = sourceKind == null || sourceKind.isBlank() ? "world_state" : sourceKind.trim();
        kind = kind == null ? Kind.POSSIBLE_EVENT : kind;
        evidenceLabels = clean(evidenceLabels);
        tags = clean(tags);
        choices = choices == null ? List.of() : List.copyOf(choices);
        plausibility = clamp01(plausibility);
        urgency = clamp01(urgency);
        risk = clamp01(risk);
        informationValue = clamp01(informationValue);
        if (expiresInWeeks != null) {
            expiresInWeeks = Math.max(1, expiresInWeeks);
        }
    }

    private static List<String> clean(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                result.add(value.trim());
            }
        }
        return List.copyOf(result);
    }

    private static double clamp01(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }
}
