package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Versioned result produced when a quest proposal becomes persistent campaign state.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record QuestMaterializationResult(
        String schemaVersion,
        Long threadId,
        String questKey,
        String title,
        String status,
        String objectiveKind,
        String objectiveLabel,
        String objectiveHexCoordinate,
        String objectiveLoreObjectId
) {
    public static final String SCHEMA_VERSION = "elthoria.quest-materialization-result.v1";

    public QuestMaterializationResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
