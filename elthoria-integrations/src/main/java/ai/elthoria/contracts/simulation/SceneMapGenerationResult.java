package ai.elthoria.contracts.simulation;

/**
 * Versioned reference to a persistent map generated from a simulation scene.
 */
public record SceneMapGenerationResult(
        String schemaVersion,
        Long simulationId,
        Long mapEntityId,
        boolean managed
) {
    public static final String SCHEMA_VERSION = "elthoria.scene-map-generation-result.v1";

    public SceneMapGenerationResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
