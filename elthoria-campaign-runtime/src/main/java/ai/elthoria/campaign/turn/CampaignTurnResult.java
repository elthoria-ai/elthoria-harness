package ai.elthoria.campaign.turn;

import ai.elthoria.contracts.agents.AgentExecutionResult;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatMessageSummary;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Completed single-player turn with both player-facing and provider diagnostics.
 */
public record CampaignTurnResult(
        ChatMessageSummary message,
        AgentExecutionResult providerResult,
        List<ChatActionDefinition> actions,
        String narration,
        Map<String, Object> grounding
) {
    public CampaignTurnResult {
        actions = actions == null ? List.of() : List.copyOf(actions);
        grounding = grounding == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(grounding));
    }
}
