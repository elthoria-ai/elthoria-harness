package ai.elthoria.contracts.simulation;

/**
 * Versioned reference to a tactical grid generated from a simulation scene.
 */
public record SceneGridGenerationResult(
        String schemaVersion,
        Long simulationId,
        String gridId
) {
    public static final String SCHEMA_VERSION = "elthoria.scene-grid-generation-result.v1";

    public SceneGridGenerationResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
