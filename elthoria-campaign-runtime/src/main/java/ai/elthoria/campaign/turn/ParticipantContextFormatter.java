package ai.elthoria.campaign.turn;

import ai.elthoria.contracts.chat.CampaignParticipant;

import java.util.List;

/**
 * Formats selected player characters and NPCs into a stable prompt section.
 */
public final class ParticipantContextFormatter {

    public String format(List<CampaignParticipant> participants) {
        if (participants == null || participants.isEmpty()) {
            return "";
        }

        List<CampaignParticipant> selected = participants.stream()
                .filter(CampaignParticipant::isSelected)
                .toList();
        if (selected.isEmpty()) {
            return "";
        }

        List<CampaignParticipant> characters = selected.stream()
                .filter(participant -> "character".equalsIgnoreCase(participant.type()))
                .toList();
        List<CampaignParticipant> npcs = selected.stream()
                .filter(participant -> "npc".equalsIgnoreCase(participant.type()))
                .toList();

        StringBuilder context = new StringBuilder("## CONVERSATION PARTICIPANTS\n\n");
        appendGroup(context, "### Player Characters in This Scene", "PC", characters);
        appendGroup(context, "### NPCs in This Scene", "NPC", npcs);
        appendGuidelines(context, characters, npcs, selected.size());
        return context.toString();
    }

    private void appendGroup(
            StringBuilder context,
            String heading,
            String label,
            List<CampaignParticipant> participants) {
        if (participants.isEmpty()) {
            return;
        }

        context.append(heading).append("\n\n");
        for (CampaignParticipant participant : participants) {
            context.append("#### ").append(participant.name()).append(" (").append(label).append(")\n");
            if (participant.background() == null || participant.background().isEmpty()) {
                context.append("*No background information available.*\n\n");
            } else {
                context.append(participant.background()).append("\n\n");
            }
            appendDetail(context, "Personality", participant.personalityTraits());
            appendDetail(context, "Motivations", participant.motivations());
            context.append("\n");
        }
    }

    private void appendDetail(StringBuilder context, String label, String value) {
        if (value != null && !value.isEmpty()) {
            context.append("**").append(label).append(":** ").append(value).append("\n");
        }
    }

    private void appendGuidelines(
            StringBuilder context,
            List<CampaignParticipant> characters,
            List<CampaignParticipant> npcs,
            int selectedCount) {
        if (selectedCount < 2) {
            return;
        }

        context.append("### Interaction Guidelines\n\n");
        if (!characters.isEmpty() && !npcs.isEmpty()) {
            context.append("- Consider each NPC's background when determining their attitude toward the PCs\n")
                    .append("- NPCs should have consistent voices and mannerisms based on their backgrounds\n")
                    .append("- Reference shared history if backgrounds mention connections\n");
        }
        if (npcs.size() > 1) {
            context.append("- When multiple NPCs are present, give each a distinct voice\n")
                    .append("- Consider NPC-to-NPC dynamics based on their backgrounds\n");
        }
        if (characters.size() > 1) {
            context.append("- Address different PCs based on their individual backgrounds\n")
                    .append("- NPCs may react differently to different party members\n");
        }
    }
}
