package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.ArrayList;
import java.util.List;

/**
 * A deterministic, player-safe story possibility derived from the current world state.
 *
 * <p>This contract intentionally carries presentation-safe evidence labels rather than raw
 * reasoning traces. The server remains the authority for source facts, mechanics, and commits.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
        "schemaVersion", "id", "kind", "week", "title", "summary", "sourceKind", "sourceId",
        "targetId", "targetName", "locationId", "locationLabel", "plausibility", "urgency", "risk",
        "informationValue", "expiresInWeeks", "evidenceLabels", "tags", "choices"
})
public record WorldNarrativeCandidate(
        String schemaVersion,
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

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({
            "id", "label", "actionId", "branchKey", "traits",
            "sourceEventIds", "sourcePressurePacketIds", "sourceSituationIds"
    })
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
            id = required(id, "choice id");
            label = required(label, "choice label");
            actionId = actionId == null || actionId.isBlank() ? null : actionId.trim();
            branchKey = branchKey == null || branchKey.isBlank() ? null : branchKey.trim();
            traits = copy(traits);
            sourceEventIds = copy(sourceEventIds);
            sourcePressurePacketIds = copy(sourcePressurePacketIds);
            sourceSituationIds = copy(sourceSituationIds);
        }
    }

    public WorldNarrativeCandidate {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        id = required(id, "candidate id");
        kind = kind == null ? Kind.POSSIBLE_EVENT : kind;
        title = required(title, "candidate title");
        summary = required(summary, "candidate summary");
        sourceKind = sourceKind == null || sourceKind.isBlank() ? "world_state" : sourceKind.trim();
        evidenceLabels = copy(evidenceLabels);
        tags = copy(tags);
        choices = choices == null ? List.of() : List.copyOf(choices);
        plausibility = clamp01(plausibility);
        urgency = clamp01(urgency);
        risk = clamp01(risk);
        informationValue = clamp01(informationValue);
        if (expiresInWeeks != null) {
            expiresInWeeks = Math.max(1, expiresInWeeks);
        }
    }

    private static List<String> copy(List<String> values) {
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

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value.trim();
    }

    private static double clamp01(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }
}
