package ai.elthoria.services.memory;

import ai.elthoria.memory.CampaignTurnMemoryPayload;
import ai.elthoria.memory.CampaignTurnMemoryPayloadPort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/** Stores full AI GM turn bodies as fact-sheet-scoped Kompile custom graph nodes. */
@Service
public class KompileTurnMemoryPayloadAdapter implements CampaignTurnMemoryPayloadPort {

    private final KompileMemoryQueryClient client;
    private final Object[] campaignIndexLocks = createLocks(64);

    public KompileTurnMemoryPayloadAdapter(KompileMemoryQueryClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    public void save(long factSheetId, CampaignTurnMemoryPayload payload) {
        Objects.requireNonNull(payload, "payload");
        client.savePayload(factSheetId, payload);
    }

    @Override
    public void publish(long factSheetId, CampaignTurnMemoryPayload payload) {
        Objects.requireNonNull(payload, "payload");
        synchronized (lockFor(payload.campaignId())) {
            client.publishPayload(factSheetId, payload);
        }
    }

    @Override
    public List<CampaignTurnMemoryPayload> loadRecent(
            long factSheetId, long campaignId, int limit) {
        return client.loadRecentPayloads(factSheetId, campaignId, limit);
    }

    @Override
    public List<CampaignTurnMemoryPayload> loadByIds(
            long factSheetId, long campaignId, List<String> turnIds) {
        return client.loadPayloads(factSheetId, campaignId, turnIds);
    }

    private Object lockFor(long campaignId) {
        return campaignIndexLocks[Math.floorMod(Long.hashCode(campaignId), campaignIndexLocks.length)];
    }

    private static Object[] createLocks(int count) {
        Object[] locks = new Object[count];
        java.util.Arrays.setAll(locks, ignored -> new Object());
        return locks;
    }
}
