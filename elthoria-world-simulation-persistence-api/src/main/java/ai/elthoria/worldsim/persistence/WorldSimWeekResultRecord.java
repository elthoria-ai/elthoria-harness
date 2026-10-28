package ai.elthoria.worldsim.persistence;

import java.time.LocalDateTime;

/**
 * One serialized result for one simulation week.
 *
 * @param id generated persistence identifier, or {@code null} before saving
 * @param simulationId owning simulation identifier
 * @param week simulation calendar week
 * @param resultJson serialized week result
 * @param createdAt persistence creation timestamp, or {@code null} before saving
 */
public record WorldSimWeekResultRecord(
        Long id,
        Long simulationId,
        int week,
        String resultJson,
        LocalDateTime createdAt) {

    public static WorldSimWeekResultRecord pending(
            Long simulationId,
            int week,
            String resultJson) {
        return new WorldSimWeekResultRecord(
                null,
                simulationId,
                week,
                resultJson,
                null);
    }
}
