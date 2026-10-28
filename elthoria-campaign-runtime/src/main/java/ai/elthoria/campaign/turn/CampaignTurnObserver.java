package ai.elthoria.campaign.turn;

import ai.elthoria.contracts.agents.AgentExecutionEvent;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.ChatActionDefinition;

import java.util.List;
import java.util.Map;

/**
 * Transport-neutral observer for incremental campaign-turn activity.
 */
public interface CampaignTurnObserver {

    CampaignTurnObserver NOOP = new CampaignTurnObserver() {
    };

    default void onAgentStarted(AgentProviderDefinition agent) {
    }

    default void onTextChunk(String chunk, boolean structuredJson) {
    }

    default void onProviderEvent(String eventType, AgentExecutionEvent event) {
    }

    default void onAction(ChatActionDefinition action) {
    }

    default void onFilesModified(List<String> modifiedFiles) {
    }

    default void onGrounding(Map<String, Object> grounding) {
    }

    default void onRateLimit(CampaignRateLimitNotice notice) {
    }
}
