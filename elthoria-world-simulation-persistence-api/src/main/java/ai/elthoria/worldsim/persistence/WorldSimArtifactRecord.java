package ai.elthoria.worldsim.persistence;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * Durable simulation artifact with optional JSON and binary payloads.
 *
 * @param id generated persistence identifier, or {@code null} before saving
 * @param gameId owning game identifier
 * @param simulationId owning simulation identifier
 * @param week optional simulation calendar week
 * @param kind artifact category
 * @param artifactKey stable upsert key within a simulation
 * @param name display name
 * @param contentType payload media type
 * @param payloadJson optional serialized JSON payload
 * @param payloadBytes optional binary payload
 * @param createdAt persistence creation timestamp, or {@code null} before saving
 * @param updatedAt persistence update timestamp, or {@code null} before saving
 */
public record WorldSimArtifactRecord(
        Long id,
        Long gameId,
        Long simulationId,
        Integer week,
        String kind,
        String artifactKey,
        String name,
        String contentType,
        String payloadJson,
        byte[] payloadBytes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public WorldSimArtifactRecord {
        payloadBytes = copy(payloadBytes);
    }

    @Override
    public byte[] payloadBytes() {
        return copy(payloadBytes);
    }

    public static WorldSimArtifactRecord pending(
            Long gameId,
            Long simulationId,
            Integer week,
            String kind,
            String artifactKey,
            String name,
            String contentType,
            String payloadJson,
            byte[] payloadBytes) {
        return new WorldSimArtifactRecord(
                null,
                gameId,
                simulationId,
                week,
                kind,
                artifactKey,
                name,
                contentType,
                payloadJson,
                payloadBytes,
                null,
                null);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WorldSimArtifactRecord that)) {
            return false;
        }
        return java.util.Objects.equals(id, that.id)
                && java.util.Objects.equals(gameId, that.gameId)
                && java.util.Objects.equals(simulationId, that.simulationId)
                && java.util.Objects.equals(week, that.week)
                && java.util.Objects.equals(kind, that.kind)
                && java.util.Objects.equals(artifactKey, that.artifactKey)
                && java.util.Objects.equals(name, that.name)
                && java.util.Objects.equals(contentType, that.contentType)
                && java.util.Objects.equals(payloadJson, that.payloadJson)
                && Arrays.equals(payloadBytes, that.payloadBytes)
                && java.util.Objects.equals(createdAt, that.createdAt)
                && java.util.Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        int result = java.util.Objects.hash(
                id,
                gameId,
                simulationId,
                week,
                kind,
                artifactKey,
                name,
                contentType,
                payloadJson,
                createdAt,
                updatedAt);
        return 31 * result + Arrays.hashCode(payloadBytes);
    }

    private static byte[] copy(byte[] bytes) {
        return bytes == null ? null : Arrays.copyOf(bytes, bytes.length);
    }
}
