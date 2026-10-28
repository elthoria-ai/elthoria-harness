package ai.elthoria.worldsim.persistence;

import java.time.LocalDateTime;

/**
 * One durable line in a simulation event log.
 *
 * @param id generated persistence identifier, or {@code null} before saving
 * @param simulationId owning simulation identifier
 * @param gameId optional owning game identifier
 * @param week simulation calendar week
 * @param type event type
 * @param source event source
 * @param severity normalized severity
 * @param summary human-readable event summary
 * @param applied whether the event's world change was applied
 * @param npcId optional related NPC identifier
 * @param characterId optional related character identifier
 * @param locationRef optional related location reference
 * @param detailsJson optional serialized event details
 * @param createdAt persistence creation timestamp, or {@code null} before saving
 */
public record WorldSimEventLogRecord(
        Long id,
        Long simulationId,
        Long gameId,
        int week,
        String type,
        String source,
        double severity,
        String summary,
        boolean applied,
        Long npcId,
        Long characterId,
        String locationRef,
        String detailsJson,
        LocalDateTime createdAt) {

    public static WorldSimEventLogRecord pending(
            Long simulationId,
            Long gameId,
            int week,
            String type,
            String source,
            double severity,
            String summary,
            boolean applied,
            Long npcId,
            Long characterId,
            String locationRef,
            String detailsJson) {
        return new WorldSimEventLogRecord(
                null,
                simulationId,
                gameId,
                week,
                type,
                source,
                severity,
                summary,
                applied,
                npcId,
                characterId,
                locationRef,
                detailsJson,
                null);
    }

    public static WorldSimEventLogRecord pending(
            Long simulationId,
            Long gameId,
            int week,
            String type,
            String source,
            double severity,
            String summary,
            boolean applied,
            String detailsJson) {
        return pending(
                simulationId,
                gameId,
                week,
                type,
                source,
                severity,
                summary,
                applied,
                null,
                null,
                null,
                detailsJson);
    }
}
