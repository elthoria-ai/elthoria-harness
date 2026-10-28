package ai.elthoria.worldsim.persistence;

import java.time.LocalDateTime;

/**
 * Framework-neutral persisted metadata and JSON state for one world simulation.
 *
 * @param id generated persistence identifier, or {@code null} before saving
 * @param gameId owning game identifier
 * @param name display name
 * @param seed deterministic simulation seed
 * @param simConfigVersion configuration schema/version used by the simulation
 * @param currentWeek simulation calendar week
 * @param season simulation calendar season
 * @param status neutral status value such as {@code RUNNING}, {@code PAUSED}, or {@code ENDED}
 * @param mapEntityId optional persisted map identifier
 * @param primary whether this is the game's primary simulation
 * @param stateJson serialized simulation state
 * @param settingsJson serialized simulation settings
 * @param createdAt persistence creation timestamp, or {@code null} before saving
 * @param updatedAt persistence update timestamp, or {@code null} before saving
 */
public record WorldSimulationRecord(
        Long id,
        Long gameId,
        String name,
        String seed,
        String simConfigVersion,
        int currentWeek,
        String season,
        String status,
        Long mapEntityId,
        boolean primary,
        String stateJson,
        String settingsJson,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long stateVersion) {

    /** Compatibility constructor for consumers written before optimistic locking. */
    public WorldSimulationRecord(
            Long id,
            Long gameId,
            String name,
            String seed,
            String simConfigVersion,
            int currentWeek,
            String season,
            String status,
            Long mapEntityId,
            boolean primary,
            String stateJson,
            String settingsJson,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this(id, gameId, name, seed, simConfigVersion, currentWeek, season, status,
                mapEntityId, primary, stateJson, settingsJson, createdAt, updatedAt, null);
    }

    public static WorldSimulationRecord pending(
            Long gameId,
            String name,
            String seed,
            String simConfigVersion,
            int currentWeek,
            String season,
            String status,
            Long mapEntityId,
            boolean primary,
            String stateJson,
            String settingsJson) {
        return new WorldSimulationRecord(
                null,
                gameId,
                name,
                seed,
                simConfigVersion,
                currentWeek,
                season,
                status,
                mapEntityId,
                primary,
                stateJson,
                settingsJson,
                null,
                null,
                null);
    }

    public static WorldSimulationRecord pending(Long gameId, String name, String seed) {
        return pending(
                gameId,
                name,
                seed,
                "elthoria_world_sim_v1",
                0,
                null,
                "RUNNING",
                null,
                false,
                null,
                null);
    }

    /** Compatibility alias for callers that use the longer field name. */
    public String configurationVersion() {
        return simConfigVersion;
    }

    /** JavaBean-style alias for callers that prefer an {@code is} prefix. */
    public boolean isPrimary() {
        return primary;
    }
}
