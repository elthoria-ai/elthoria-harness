package ai.elthoria.contracts.combat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Provider-neutral create/update input for a single-player combat session.
 */
public record CombatSessionDraft(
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
