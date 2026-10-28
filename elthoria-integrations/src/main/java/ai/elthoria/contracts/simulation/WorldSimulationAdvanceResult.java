package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned result of advancing one or more world turns.
 */
public record WorldSimulationAdvanceResult(
        String schemaVersion,
        Long simulationId,
        int fromWeek,
        int toWeek,
        List<WorldSimulationWeekReport> weeks
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-advance-result.v1";

    public WorldSimulationAdvanceResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        weeks = weeks == null ? List.of() : List.copyOf(weeks);
    }
}
