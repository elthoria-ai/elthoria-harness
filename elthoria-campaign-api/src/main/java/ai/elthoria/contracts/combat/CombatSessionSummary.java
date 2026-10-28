package ai.elthoria.contracts.combat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Provider-neutral combat session view used by Play and reusable session tools.
 */
public record CombatSessionSummary(
        Long id,
        String name,
        String description,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Boolean isActive,
        Integer currentRound,
        Integer currentTurn,
        Long gameId,
        List<CombatSessionEntityData> entities,
        Integer entityCount
) {
}
