package ai.elthoria.contracts.chat;

/**
 * Provider-neutral participant context supplied to a single-player campaign turn.
 */
public record CampaignParticipant(
        Long id,
        String name,
        String type,
        String background,
        String personalityTraits,
        String motivations,
        Boolean selected
) {
    public boolean isSelected() {
        return selected == null || selected;
    }
}
