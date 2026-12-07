package ai.elthoria.services.memory;

import ai.elthoria.memory.CampaignMemoryBindings;
import ai.elthoria.memory.CampaignMemoryFact;
import ai.elthoria.memory.CampaignMemoryPatternQuery;
import ai.elthoria.memory.CampaignMemoryPort;
import ai.elthoria.memory.CampaignMemoryQuery;
import ai.elthoria.memory.CampaignMemoryResult;
import ai.elthoria.memory.CampaignMemoryVerification;
import ai.elthoria.memory.CampaignMemoryWriteResult;
import ai.elthoria.services.KompileClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;

/**
 * Kompile-backed campaign memory adapter.
 *
 * <p>This is deliberately an adapter rather than a storage implementation. Elthoria
 * owns the campaign-memory contract while Kompile owns fact grounding, graph traversal,
 * embeddings, retrieval, provenance, and persistence.</p>
 */
@Service
public class KompileCampaignMemoryAdapter implements CampaignMemoryPort {

    private final KompileClientService client;
    private final KompileMemoryQueryClient queryClient;

    @Autowired
    public KompileCampaignMemoryAdapter(
            KompileClientService client,
            KompileMemoryQueryClient queryClient) {
        this.client = Objects.requireNonNull(client, "client");
        this.queryClient = Objects.requireNonNull(queryClient, "queryClient");
    }

    /** Compatibility constructor for focused unit tests and non-Spring consumers. */
    public KompileCampaignMemoryAdapter(KompileClientService client) {
        this.client = Objects.requireNonNull(client, "client");
        this.queryClient = null;
    }

    @Override
    public CampaignMemoryWriteResult assertFact(CampaignMemoryFact fact) {
        Objects.requireNonNull(fact, "fact");
        Map<String, Object> response = client.assertMemoryFact(
                fact.atom(),
                fact.value(),
                fact.factSheetId(),
                fact.sessionId(),
                fact.provenanceSource(),
                fact.expectedVersion());
        return CampaignMemoryWriteResult.from(response);
    }

    @Override
    public CampaignMemoryWriteResult retractFact(long factSheetId, String atomKey, String mode) {
        Map<String, Object> response = client.retractMemoryFact(factSheetId, atomKey, mode);
        return CampaignMemoryWriteResult.from(response);
    }

    @Override
    public CampaignMemoryVerification verify(long factSheetId, String atomKey) {
        Map<String, Object> response = client.verifyMemoryFact(atomKey, factSheetId, null, null);
        return CampaignMemoryVerification.from(response);
    }

    @Override
    public CampaignMemoryResult query(CampaignMemoryQuery query) {
        Objects.requireNonNull(query, "query");
        Map<String, Object> response = client.queryGraphMemory(
                query.query(),
                query.factSheetId(),
                query.maxResults(),
                query.searchType(),
                query.contextMode(),
                query.conversationId(),
                query.entityType(),
                query.hopDepth(),
                query.maxTraversalNodes(),
                query.vectorWeight());
        return CampaignMemoryResult.from(response);
    }

    @Override
    public CampaignMemoryBindings queryFacts(CampaignMemoryPatternQuery query) {
        Objects.requireNonNull(query, "query");
        if (queryClient == null) {
            return CampaignMemoryBindings.unavailable("Conjunctive memory query client is unavailable");
        }
        return CampaignMemoryBindings.from(queryClient.queryFacts(query));
    }
}
