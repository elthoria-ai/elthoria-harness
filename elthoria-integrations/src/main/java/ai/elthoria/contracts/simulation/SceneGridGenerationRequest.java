package ai.elthoria.contracts.simulation;

/**
 * Versioned request for a tactical grid derived from one simulation scene.
 */
public record SceneGridGenerationRequest(
        String schemaVersion,
        String sceneRef,
        Integer width,
        Integer height,
        String algorithm
) {
    public static final String SCHEMA_VERSION = "elthoria.scene-grid-generation-request.v1";
    public static final int DEFAULT_WIDTH = 20;
    public static final int DEFAULT_HEIGHT = 20;

    public SceneGridGenerationRequest {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        sceneRef = sceneRef == null ? "" : sceneRef;
        width = width == null || width <= 0 ? DEFAULT_WIDTH : width;
        height = height == null || height <= 0 ? DEFAULT_HEIGHT : height;
    }
}
