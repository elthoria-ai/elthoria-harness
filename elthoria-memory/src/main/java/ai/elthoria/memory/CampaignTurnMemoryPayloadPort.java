package ai.elthoria.memory;

import java.util.List;

/** Provider-neutral durable storage for campaign-turn bodies referenced by short graph atoms. */
public interface CampaignTurnMemoryPayloadPort {

    CampaignTurnMemoryPayloadPort NONE = new CampaignTurnMemoryPayloadPort() {
        @Override
        public void save(long factSheetId, CampaignTurnMemoryPayload payload) {
            throw new UnsupportedOperationException("Campaign-turn payload storage is not configured");
        }

        @Override
        public void publish(long factSheetId, CampaignTurnMemoryPayload payload) {
            throw new UnsupportedOperationException("Campaign-turn payload index is not configured");
        }

        @Override
        public List<CampaignTurnMemoryPayload> loadRecent(
                long factSheetId, long campaignId, int limit) {
            return List.of();
        }

        @Override
        public List<CampaignTurnMemoryPayload> loadByIds(
                long factSheetId, long campaignId, List<String> turnIds) {
            return List.of();
        }
    };

    void save(long factSheetId, CampaignTurnMemoryPayload payload);

    /** Publish a successfully grounded and asserted payload into the ordered recall index. */
    void publish(long factSheetId, CampaignTurnMemoryPayload payload);

    /** Load newest-first payloads under the provider's aggregate recall deadline. */
    List<CampaignTurnMemoryPayload> loadRecent(
            long factSheetId, long campaignId, int limit);

    /** Recover staged payloads referenced by grounded facts but missing from the recall index. */
    List<CampaignTurnMemoryPayload> loadByIds(
            long factSheetId, long campaignId, List<String> turnIds);

    static CampaignTurnMemoryPayloadPort none() {
        return NONE;
    }
}
