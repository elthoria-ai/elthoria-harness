package ai.elthoria.contracts.game;

import java.time.LocalDateTime;

/**
 * Provider-neutral game/campaign summary used by Play and authoring surfaces.
 */
public record GameSummary(
        Long id,
        String name,
        String description,
        LocalDateTime createdAt,
        LocalDateTime lastPlayedAt,
        String imageUrl,
        String gameSystem,
        Long kompileFactSheetId,
        int characterCount,
        int actCount
) {
}
