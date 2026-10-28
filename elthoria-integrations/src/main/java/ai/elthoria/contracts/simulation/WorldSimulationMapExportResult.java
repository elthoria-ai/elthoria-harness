package ai.elthoria.contracts.simulation;

/**
 * Versioned reference to a persistent map snapshot exported from a world simulation.
 */
public record WorldSimulationMapExportResult(
        String schemaVersion,
        Long simulationId,
        Long mapEntityId
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-simulation-map-export-result.v1";

    public WorldSimulationMapExportResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
