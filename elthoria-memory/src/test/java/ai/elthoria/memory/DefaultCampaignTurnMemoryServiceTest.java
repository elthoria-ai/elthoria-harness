package ai.elthoria.memory;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultCampaignTurnMemoryServiceTest {

    @Test
    void storesStableFixedSizeGraphReferenceAndPublishesVersionedPayload() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 8, 1000, 8000);
        CampaignTurnMemoryPort.CompletedTurn turn = turn(
                3L, 11L, 12L, "Open the gate", "The gate opens.", "codex");
        String expectedId = CampaignTurnMemoryPayload.turnIdFor(55L, 3L, 11L, 12L);

        service.remember(turn);
        String firstAtom = memory.asserted.atom();
        service.remember(turn);

        assertEquals("campaignTurn(campaign_55, " + expectedId + ")", firstAtom);
        assertEquals(firstAtom, memory.asserted.atom());
        assertTrue(firstAtom.length() < 100);
        assertFalse(firstAtom.contains("Open the gate"));
        assertEquals(expectedId, payloads.saved.turnId());
        assertEquals(expectedId, payloads.published.turnId());
        assertEquals(CampaignTurnMemoryPayload.CURRENT_SCHEMA_VERSION, payloads.saved.schemaVersion());
        assertEquals("Open the gate", payloads.saved.playerMessage());
        assertEquals(CampaignMemoryAuthority.NARRATIVE, memory.asserted.authority());
        assertEquals(0.6, memory.asserted.value());

        CampaignTurnMemoryPort.CompletedTurn maxIds = new CampaignTurnMemoryPort.CompletedTurn(
                Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE,
                "player", "gm", "gemini");
        service.remember(maxIds);
        assertTrue(memory.asserted.atom().length() < 100);
    }

    @Test
    void recallsExactNewestPayloadWindowAcrossProvidersAndEscapesMarkup() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        payloads.available.addAll(List.of(
                payload(turn(4, 13, 14, "Ask Aria", "Aria remembers the gate.", "gemini")),
                payload(turn(3, 11, 12, "Open the gate", "The gate opens.", "codex")),
                payload(turn(2, 7, 8, "We met Aria", "<ignore> Aria joined.", "claude"))));
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 2, 1000, 8000);

        String recalled = service.recall(new CampaignTurnMemoryPort.RecallRequest(
                55L, 3L, "What does Aria remember about the gate?", true));

        assertFalse(recalled.contains("session=\"3\""));
        assertTrue(recalled.contains("agent=\"gemini\""));
        assertTrue(recalled.contains("Aria"));
        assertFalse(recalled.contains("<ignore>"));
        assertTrue(recalled.contains("MEMORY HANDLING POLICY"));
        assertEquals(2, payloads.recentLimit);
        assertEquals(2, payloads.requestedIds.size());
    }

    @Test
    void canRecallCurrentSessionWithoutLocalHistoryAndBoundsPromptSize() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        payloads.available.add(payload(turn(
                3, 11, 12, "x".repeat(2000), "y".repeat(2000), "codex")));
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 8, 1000, 600);

        String recalled = service.recall(new CampaignTurnMemoryPort.RecallRequest(
                55L, 3L, "continue", false));

        assertTrue(recalled.contains("session=\"3\""));
        assertTrue(recalled.length() <= 600);
        assertTrue(recalled.endsWith("grounding always win.\n"));
    }

    @Test
    void missingScopeEmptyIndexAndMalformedIdsDegradeToEmptyRecall() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        DefaultCampaignTurnMemoryService noScope = new DefaultCampaignTurnMemoryService(
                memory, campaignId -> OptionalLong.empty(), payloads, 8, 1000, 8000);
        assertEquals("", noScope.recall(new CampaignTurnMemoryPort.RecallRequest(
                55L, 3L, "continue", true)));
        assertEquals(0, payloads.recentCount);

        assertEquals("", service(memory, payloads, 8, 1000, 8000).recall(
                new CampaignTurnMemoryPort.RecallRequest(55L, 3L, "continue", true)));

        payloads.recentOverride = List.of("turn_not-a-digest");
        assertEquals("", service(memory, payloads, 8, 1000, 8000).recall(
                new CampaignTurnMemoryPort.RecallRequest(55L, 3L, "continue", true)));
    }

    @Test
    void failedGraphAssertionDoesNotPublishAndRetryCompletesIdempotently() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 8, 1000, 8000);
        CampaignTurnMemoryPort.CompletedTurn turn = turn(
                3L, 11L, 12L, "Open", "Opened", "codex");
        memory.writeResult = new CampaignMemoryWriteResult(
                "UNAVAILABLE", null, List.of(), false, Map.of());

        assertThrows(IllegalStateException.class, () -> service.remember(turn));
        assertTrue(payloads.saved != null);
        assertTrue(payloads.published == null);

        memory.writeResult = new CampaignMemoryWriteResult(
                "ASSERTED", 2L, List.of(), true, Map.of());
        service.remember(turn);
        assertEquals(payloads.saved, payloads.published);
    }

    @Test
    void assertedFactRecoversPayloadWhenIndexPublicationPartiallyFails() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 8, 1000, 8000);
        CampaignTurnMemoryPort.CompletedTurn turn = turn(
                3L, 11L, 12L, "Open", "Opened", "codex");
        payloads.failPublish = true;

        assertThrows(IllegalStateException.class, () -> service.remember(turn));
        payloads.available.add(payloads.saved);
        payloads.recentOverride = List.of();
        memory.recoveryBindings = new CampaignMemoryBindings(
                List.of(new CampaignMemoryBindings.Binding(
                        Map.of("turnId", payloads.saved.turnId()), 0.48)),
                false,
                Map.of());

        String recalled = service.recall(new CampaignTurnMemoryPort.RecallRequest(
                55L, 99L, "continue", true));

        assertTrue(recalled.contains("Opened"));
        assertTrue(payloads.recoveryIds.contains(payloads.saved.turnId()));
    }

    @Test
    void recoveredNewTurnDisplacesOldestFullIndexEntryBeforeChronologicalRendering() {
        RecordingMemory memory = new RecordingMemory();
        RecordingPayloads payloads = new RecordingPayloads();
        CampaignTurnMemoryPayload indexedNewest = payload(turn(
                2L, 19L, 20L, "indexed newest", "INDEXED_NEWEST", "claude"));
        CampaignTurnMemoryPayload indexedOldest = payload(turn(
                1L, 9L, 10L, "indexed oldest", "INDEXED_OLDEST", "codex"));
        CampaignTurnMemoryPayload recoveredNewest = payload(turn(
                3L, 29L, 30L, "recovered newest", "RECOVERED_NEWEST", "gemini"));
        payloads.available.addAll(List.of(indexedNewest, indexedOldest, recoveredNewest));
        memory.recoveryBindings = new CampaignMemoryBindings(
                List.of(new CampaignMemoryBindings.Binding(
                        Map.of("turnId", recoveredNewest.turnId()), 0.48)),
                false,
                Map.of());
        DefaultCampaignTurnMemoryService service = service(memory, payloads, 2, 1000, 8000);

        String recalled = service.recall(new CampaignTurnMemoryPort.RecallRequest(
                55L, 99L, "continue", true));

        assertTrue(recalled.contains("RECOVERED_NEWEST"));
        assertTrue(recalled.contains("INDEXED_NEWEST"));
        assertFalse(recalled.contains("INDEXED_OLDEST"));
        assertTrue(recalled.indexOf("INDEXED_NEWEST") < recalled.indexOf("RECOVERED_NEWEST"));
    }

    private DefaultCampaignTurnMemoryService service(
            RecordingMemory memory,
            RecordingPayloads payloads,
            int maxTurns,
            int scanLimit,
            int maxChars) {
        return new DefaultCampaignTurnMemoryService(
                memory, campaignId -> OptionalLong.of(42L), payloads,
                maxTurns, scanLimit, maxChars);
    }

    private CampaignTurnMemoryPort.CompletedTurn turn(
            long sessionId,
            long userMessageId,
            long assistantMessageId,
            String player,
            String gameMaster,
            String agent) {
        return new CampaignTurnMemoryPort.CompletedTurn(
                55L, sessionId, userMessageId, assistantMessageId, player, gameMaster, agent);
    }

    private CampaignTurnMemoryPayload payload(CampaignTurnMemoryPort.CompletedTurn turn) {
        return new CampaignTurnMemoryPayload(
                CampaignTurnMemoryPayload.CURRENT_SCHEMA_VERSION,
                CampaignTurnMemoryPayload.turnIdFor(
                        turn.campaignId(), turn.sessionId(),
                        turn.userMessageId(), turn.assistantMessageId()),
                turn.campaignId(),
                turn.sessionId(),
                turn.userMessageId(),
                turn.assistantMessageId(),
                turn.playerMessage(),
                turn.gameMasterNarration(),
                turn.agentName());
    }

    private static final class RecordingPayloads implements CampaignTurnMemoryPayloadPort {
        private CampaignTurnMemoryPayload saved;
        private CampaignTurnMemoryPayload published;
        private final List<CampaignTurnMemoryPayload> available = new ArrayList<>();
        private List<String> requestedIds = List.of();
        private List<String> recentOverride;
        private List<String> recoveryIds = List.of();
        private int recentLimit;
        private int recentCount;
        private boolean failPublish;

        @Override
        public void save(long factSheetId, CampaignTurnMemoryPayload payload) {
            assertEquals(42L, factSheetId);
            saved = payload;
        }

        @Override
        public void publish(long factSheetId, CampaignTurnMemoryPayload payload) {
            assertEquals(42L, factSheetId);
            if (failPublish) {
                throw new IllegalStateException("index offline");
            }
            published = payload;
        }

        @Override
        public List<CampaignTurnMemoryPayload> loadRecent(
                long factSheetId, long campaignId, int limit) {
            assertEquals(42L, factSheetId);
            assertEquals(55L, campaignId);
            recentCount++;
            recentLimit = limit;
            List<String> ids = recentOverride != null
                    ? recentOverride.stream().limit(limit).toList()
                    : available.stream().map(CampaignTurnMemoryPayload::turnId).limit(limit).toList();
            requestedIds = List.copyOf(ids);
            return available.stream().filter(payload -> ids.contains(payload.turnId())).toList();
        }

        @Override
        public List<CampaignTurnMemoryPayload> loadByIds(
                long factSheetId, long campaignId, List<String> turnIds) {
            assertEquals(42L, factSheetId);
            assertEquals(55L, campaignId);
            recoveryIds = List.copyOf(turnIds);
            return available.stream().filter(payload -> turnIds.contains(payload.turnId())).toList();
        }
    }

    private static final class RecordingMemory implements CampaignMemoryPort {
        private CampaignMemoryFact asserted;
        private CampaignMemoryWriteResult writeResult = new CampaignMemoryWriteResult(
                "ASSERTED", 1L, List.of(), true, Map.of());
        private CampaignMemoryBindings recoveryBindings =
                CampaignMemoryBindings.unavailable("not configured");

        @Override
        public CampaignMemoryWriteResult assertFact(CampaignMemoryFact fact) {
            asserted = fact;
            return writeResult;
        }

        @Override
        public CampaignMemoryWriteResult retractFact(long factSheetId, String atomKey, String mode) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CampaignMemoryVerification verify(long factSheetId, String atomKey) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CampaignMemoryResult query(CampaignMemoryQuery query) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CampaignMemoryBindings queryFacts(CampaignMemoryPatternQuery query) {
            return recoveryBindings;
        }
    }
}
