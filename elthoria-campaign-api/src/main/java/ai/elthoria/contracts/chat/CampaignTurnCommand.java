package ai.elthoria.contracts.chat;

import ai.elthoria.contracts.prompt.PromptContextOptions;

import java.util.List;

/**
 * Complete provider-neutral input for one single-player campaign turn.
 */
public record CampaignTurnCommand(
        Long sessionId,
        String message,
        String originalMessage,
        String agentName,
        Long campaignId,
        Long gridId,
        Long hexCampaignMapId,
        List<Long> characterIds,
        PromptContextOptions contextOptions,
        boolean includeHistory,
        List<CampaignParticipant> participants,
        boolean includeParticipantBackgrounds,
        List<String> templateKeys,
        boolean injectMcpTools,
        String mcpToolInjectionMode,
        List<String> mcpToolCategories
) {
    public CampaignTurnCommand {
        characterIds = characterIds == null ? List.of() : List.copyOf(characterIds);
        participants = participants == null ? List.of() : List.copyOf(participants);
        templateKeys = templateKeys == null ? List.of() : List.copyOf(templateKeys);
        mcpToolCategories = mcpToolCategories == null ? null : List.copyOf(mcpToolCategories);
    }

    public String archivedMessage() {
        return originalMessage == null || originalMessage.isEmpty() ? message : originalMessage;
    }

    public boolean optedOutOfTools() {
        return mcpToolCategories != null && mcpToolCategories.isEmpty() && !injectMcpTools;
    }
}
