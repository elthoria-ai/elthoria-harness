package ai.elthoria.memory;

import java.util.LinkedHashSet;
import java.util.List;

/** Ordered newest-first index of durable campaign-turn payload nodes. */
public record CampaignTurnMemoryIndex(
        int schemaVersion,
        long campaignId,
        List<String> turnIds) {

    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAX_ENTRIES = 1000;

    public CampaignTurnMemoryIndex {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported campaign-turn index schema: " + schemaVersion);
        }
        if (campaignId < 0) {
            throw new IllegalArgumentException("campaignId must be non-negative");
        }
        turnIds = turnIds == null ? List.of() : List.copyOf(new LinkedHashSet<>(turnIds));
        if (turnIds.size() > MAX_ENTRIES
                || turnIds.stream().anyMatch(id -> !CampaignTurnMemoryPayload.isForCampaign(id, campaignId))) {
            throw new IllegalArgumentException("Campaign-turn index contains invalid entries");
        }
    }
}
