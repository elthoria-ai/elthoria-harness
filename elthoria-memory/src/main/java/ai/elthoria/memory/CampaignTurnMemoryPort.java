package ai.elthoria.memory;

/**
 * High-level, provider-neutral memory lifecycle for AI game-master turns.
 *
 * <p>The shared turn orchestrator calls this boundary before provider selection and
 * after successful grounding. Consequently every current and future AI agent receives
 * the same recall and writeback behavior.</p>
 */
public interface CampaignTurnMemoryPort {

    CampaignTurnMemoryPort NONE = new CampaignTurnMemoryPort() {
        @Override
        public String recall(RecallRequest request) {
            return "";
        }

        @Override
        public void remember(CompletedTurn turn) {
            // Intentionally disabled.
        }
    };

    String recall(RecallRequest request);

    void remember(CompletedTurn turn);

    static CampaignTurnMemoryPort none() {
        return NONE;
    }

    record RecallRequest(
            long campaignId,
            long sessionId,
            String currentMessage,
            boolean localHistoryIncluded) {
        public RecallRequest {
            if (campaignId < 0 || sessionId < 0) {
                throw new IllegalArgumentException("campaignId and sessionId must be non-negative");
            }
            currentMessage = currentMessage == null ? "" : currentMessage;
        }
    }

    record CompletedTurn(
            long campaignId,
            long sessionId,
            long userMessageId,
            long assistantMessageId,
            String playerMessage,
            String gameMasterNarration,
            String agentName) {
        public CompletedTurn {
            if (campaignId < 0 || sessionId < 0 || userMessageId < 0 || assistantMessageId < 0) {
                throw new IllegalArgumentException("turn identifiers must be non-negative");
            }
            playerMessage = playerMessage == null ? "" : playerMessage;
            gameMasterNarration = gameMasterNarration == null ? "" : gameMasterNarration;
            agentName = agentName == null || agentName.isBlank() ? "unknown" : agentName.trim();
        }
    }
}
