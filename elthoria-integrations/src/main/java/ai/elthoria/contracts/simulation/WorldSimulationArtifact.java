package ai.elthoria.contracts.simulation;

import java.time.LocalDateTime;

/**
 * Versioned, provider-neutral projection of a persisted simulation artifact.
 *
 * <p>List reads omit {@code payload} and {@code binaryPayloadBase64}; focused
 * reads include them when present. This keeps transport consumers independent
 * of the simulation persistence DTO while retaining the existing wire shape.</p>
 */
public record WorldSimulationArtifact(
        String schemaVersion,
        Long id,
        Long gameId,
        Long simulationId,
        Integer week,
        String kind,
        String artifactKey,
        String name,
        String contentType,
        boolean hasJsonPayload,
        boolean hasBinaryPayload,
        int binarySize,
        String binaryPayloadBase64,
        Object payload,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-artifact.v1";

    public WorldSimulationArtifact {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
