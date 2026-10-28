package ai.elthoria.memory;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CampaignMemoryContractTest {

    @Test
    void authoritativeFactsRetainTheirAuthorityAndProvenanceNamespace() {
        CampaignMemoryFact fact = CampaignMemoryFact.authoritative(
                42L, "LocatedAt(aria,thornwatch)", "simulation-week-3", "turn-7");

        assertTrue(fact.hard());
        assertEquals("elthoria:authoritative:simulation-week-3", fact.provenanceSource());
        assertEquals("turn-7", fact.sessionId());
    }

    @Test
    void retrievalRequestsAreBoundedAndUseHybridDefaults() {
        CampaignMemoryQuery query = CampaignMemoryQuery.hybrid(42L, "where is aria?", 500);

        assertEquals(50, query.maxResults());
        assertEquals("HYBRID", query.searchType());
        assertEquals("COMPACT_GRAPH", query.contextMode());
        assertEquals(2, query.hopDepth());
        assertEquals(50, query.maxTraversalNodes());
    }

    @Test
    void retrievalPreservesStructuredSources() {
        CampaignMemoryResult result = CampaignMemoryResult.from(Map.of(
                "answer", "Aria is at Thornwatch.",
                "context", "LocatedAt(aria,thornwatch)",
                "entities", java.util.List.of(Map.of("id", "aria")),
                "sourceChunks", java.util.List.of("session 3"),
                "sourceChunkRefs", java.util.List.of(Map.of("sourceId", "session-3"))
        ));

        assertEquals("Aria is at Thornwatch.", result.answer());
        assertEquals(1, result.entities().size());
        assertEquals("session-3", result.sourceChunkRefs().get(0).get("sourceId"));
    }

    @Test
    void writeResultsFailClosedForUnknownUnavailableAndConflictStatuses() {
        assertTrue(new CampaignMemoryWriteResult(
                "asserted", 1L, java.util.List.of(), true, Map.of()).successful());
        assertFalse(new CampaignMemoryWriteResult(
                "UNKNOWN", null, java.util.List.of(), false, Map.of()).successful());
        assertFalse(new CampaignMemoryWriteResult(
                "UNAVAILABLE", null, java.util.List.of(), false, Map.of()).successful());
        assertFalse(new CampaignMemoryWriteResult(
                "conflict_queued", null, java.util.List.of(), false, Map.of()).successful());
    }
}
