package ai.elthoria.contracts.simulation;

/**
 * Versioned acknowledgement returned after a world simulation is removed.
 */
public record WorldSimulationDeleteResult(
        String schemaVersion,
        Long simulationId,
        boolean deleted
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-simulation-delete-result.v1";

    public WorldSimulationDeleteResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
