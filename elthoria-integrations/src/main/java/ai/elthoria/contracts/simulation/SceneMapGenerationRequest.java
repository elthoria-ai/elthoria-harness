package ai.elthoria.contracts.simulation;

/**
 * Versioned request for a regional map derived from one simulation scene.
 */
public record SceneMapGenerationRequest(
        String schemaVersion,
        String sceneRef,
        Integer width,
        Integer height
) {
    public static final String SCHEMA_VERSION = "elthoria.scene-map-generation-request.v1";
    public static final int DEFAULT_WIDTH = 16;
    public static final int DEFAULT_HEIGHT = 12;

    public SceneMapGenerationRequest {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        sceneRef = sceneRef == null ? "" : sceneRef;
        width = width == null || width <= 0 ? DEFAULT_WIDTH : width;
        height = height == null || height <= 0 ? DEFAULT_HEIGHT : height;
    }
}
