package ai.elthoria.contracts.simulation;

/**
 * Versioned, provider-neutral quest proposal derived from deterministic world state.
 *
 * <p>The nullable numeric components preserve wire compatibility with partial
 * materialization requests while the compact constructor applies the historical
 * defaults used by the legacy simulation DTO.</p>
 */
public record QuestHook(
        String schemaVersion,
        String id,
        String title,
        String summary,
        String questType,
        Double urgency,
        Double risk,
        Double magnitude,
        String giverAgentId,
        String giverName,
        String targetAgentId,
        String targetName,
        String regionId,
        String regionName,
        String hexCoordinate,
        String objectiveKind,
        String objectiveLabel,
        String twist,
        String twistSource,
        String lead,
        String leadSource,
        String rewardHint,
        String sourceKind,
        String sourceId,
        Integer expiresInWeeks
) {
    public static final String SCHEMA_VERSION = "elthoria.quest-hook.v1";
    public static final double DEFAULT_WEIGHT = 0.4;
    public static final int DEFAULT_EXPIRES_IN_WEEKS = 3;

    public QuestHook {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        urgency = urgency == null ? DEFAULT_WEIGHT : urgency;
        risk = risk == null ? DEFAULT_WEIGHT : risk;
        magnitude = magnitude == null ? DEFAULT_WEIGHT : magnitude;
        expiresInWeeks = expiresInWeeks == null
                ? DEFAULT_EXPIRES_IN_WEEKS : expiresInWeeks;
    }

    /**
     * Creates the subset accepted by the materialization transports.
     */
    public static QuestHook materializationDraft(
            String title,
            String summary,
            String twist,
            String lead,
            String objectiveKind,
            String objectiveLabel,
            String hexCoordinate,
            String targetName,
            String sourceKind,
            String sourceId,
            Double magnitude
    ) {
        return new QuestHook(
                SCHEMA_VERSION,
                null,
                title,
                summary,
                null,
                null,
                null,
                magnitude,
                null,
                null,
                null,
                targetName,
                null,
                null,
                hexCoordinate,
                objectiveKind,
                objectiveLabel,
                twist,
                null,
                lead,
                null,
                null,
                sourceKind,
                sourceId,
                null
        );
    }
}
