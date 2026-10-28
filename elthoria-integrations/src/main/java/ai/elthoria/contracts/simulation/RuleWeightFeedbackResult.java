package ai.elthoria.contracts.simulation;

/**
 * Versioned result of applying a batch of simulation rule feedback.
 */
public record RuleWeightFeedbackResult(
        String schemaVersion,
        Long simulationId,
        int version
) {
    public static final String SCHEMA_VERSION =
            "elthoria.rule-weight-feedback-result.v1";

    public RuleWeightFeedbackResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
