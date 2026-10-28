package ai.elthoria.contracts.simulation;

/**
 * Versioned oracle ruling, including optional random-event flavor and canon narration.
 */
public record WorldOracleFateResult(
        String schemaVersion,
        String question,
        String odds,
        int chaosFactor,
        int roll,
        int yesTarget,
        String answer,
        boolean exceptional,
        boolean randomEvent,
        RandomEventDetail randomEventDetail,
        boolean loggedAsCanon,
        String narration
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-fate-result.v1";

    public WorldOracleFateResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }

    public record RandomEventDetail(
            String focus,
            String meaning,
            String entry,
            String table
    ) {
    }
}
