package ai.elthoria.contracts.game;

/**
 * Provider-neutral create/update input for a game or campaign.
 */
public record GameDraft(
        String name,
        String description,
        String imageUrl,
        String gameSystem,
        Long kompileFactSheetId
) {
}
