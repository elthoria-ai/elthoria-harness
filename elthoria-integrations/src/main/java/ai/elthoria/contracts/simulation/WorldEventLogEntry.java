package ai.elthoria.contracts.simulation;

import java.time.LocalDateTime;

/**
 * Provider-neutral projection of a durable world event.
 *
 * <p>The persistence entity stays inside the simulation adapter. Play, Studio,
 * REST, and MCP consumers receive this stable read contract instead.</p>
 */
public record WorldEventLogEntry(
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
        String details,
        LocalDateTime createdAt
) {
}
