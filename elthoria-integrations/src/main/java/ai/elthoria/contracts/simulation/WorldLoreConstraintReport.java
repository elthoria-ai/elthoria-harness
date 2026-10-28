package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned report comparing compiled campaign lore with live world state.
 */
public record WorldLoreConstraintReport(
        String schemaVersion,
        boolean consistent,
        int entityCount,
        int relationCount,
        int issueCount,
        List<Issue> issues,
        Recovery recovery
) {
    public static final String SCHEMA_VERSION = "elthoria.world-lore-constraint-report.v1";

    public WorldLoreConstraintReport {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public record Issue(
            String type,
            String key,
            String atomKey,
            String sourceKey,
            String message,
            double confidence
    ) {
    }

    public record Recovery(
            double macroF1,
            double inferredPrecision,
            double inferredRecall,
            double inferredF1,
            int expectedRelationCount,
            int recoveredRelationCount,
            int truePositiveRelationCount,
            int hallucinatedRelationCount,
            int forbiddenViolationCount
    ) {
    }
}
