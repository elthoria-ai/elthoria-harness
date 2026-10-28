package ai.elthoria.gameplay.stealth;

import ai.elthoria.models.dto.StealthMoveDTO;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StealthRuntimeTest {

    private final Map<String, StealthNpcStateDTO> rows = new HashMap<>();
    private final Deque<Integer> rolls = new ArrayDeque<>(List.of(20, 20, 20, 20, 20, 20, 20, 20));
    private final StealthRuntime runtime = new StealthRuntime(new MapStore(), () -> {
        if (rolls.isEmpty()) throw new NoSuchElementException("rolls exhausted");
        return rolls.poll();
    });

    private StealthNpcStateDTO invis() {
        StealthNpcStateDTO state = StealthNpcStateDTO.builder()
                .npcId("npc-9").npcName("Veiled One").visibility("invisible")
                .stealthBonus(15).perceptionBonus(2).build();
        runtime.initialize(state, 1L);
        return rows.get("1|npc-9");
    }

    @Test
    void initializeRequiresCampaignScopeAndAppliesDefaults() {
        StealthNpcStateDTO state = StealthNpcStateDTO.builder().npcId("npc-1").npcName("Ghost").build();
        assertThrows(IllegalArgumentException.class, () -> runtime.initialize(state, null));
        assertThrows(IllegalArgumentException.class, () -> runtime.initialize(state, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.initialize(StealthNpcStateDTO.builder().build(), 1L));
        StealthNpcStateDTO saved = runtime.initialize(state, 1L);
        assertEquals("hidden", saved.getVisibility());
        assertTrue(saved.getCurrentStealthCheck() >= 1);
        assertEquals(1, rows.size());
    }

    @Test
    void scopedLookupsNeverLeakAcrossCampaignsOrLegacyRows() {
        invis();
        assertTrue(runtime.find(1L, "npc-9").isPresent());
        assertTrue(runtime.find(2L, "npc-9").isEmpty());
        assertTrue(runtime.find(null, "npc-9").isEmpty());
        assertTrue(runtime.find(1L, "other").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> runtime.executeNextMove(2L, "npc-9"));
        assertThrows(IllegalArgumentException.class, () -> runtime.executeNextMove(null, "npc-9"));
    }

    @Test
    void invisibilityStealthCheckAppliesPathfinderMovementModifiers() {
        StealthNpcStateDTO state = invis();
        // initialize rolled 20 + 15 + 40 (stationary invisible) = 75
        assertEquals(75, state.getCurrentStealthCheck());
        runtime.executeNextMove(1L, "npc-9"); // empty queue is a no-op, posture unchanged
        assertEquals(75, state.getCurrentStealthCheck());
        runtime.queueMoves(1L, "npc-9",
                List.of(StealthMoveDTO.builder().actionType("MOVE").build()), 2);
        runtime.executeNextMove(1L, "npc-9"); // 20 + 15 + 20 (moving invisible)
        assertEquals(55, state.getCurrentStealthCheck());
        runtime.queueMoves(1L, "npc-9",
                List.of(StealthMoveDTO.builder().actionType("HIDE").build()), 3);
        runtime.executeNextMove(1L, "npc-9"); // 20 + 15 + 40
        assertEquals(75, state.getCurrentStealthCheck());
    }

    @Test
    void attackBreaksNormalInvisibilityButNotGreaterInvisibility() {
        StealthNpcStateDTO state = invis();
        runtime.executeNextMove(1L, "npc-9");
        StealthMoveDTO attack = StealthMoveDTO.builder().actionType("ATTACK").build();
        runtime.queueMoves(1L, "npc-9", List.of(attack), 2);
        runtime.executeNextMove(1L, "npc-9");
        assertEquals("visible", state.getVisibility());

        rolls.add(12);
        StealthNpcStateDTO greater = StealthNpcStateDTO.builder()
                .npcId("npc-10").npcName("Eclipse").visibility("greater_invis")
                .stealthBonus(15).build();
        runtime.initialize(greater, 1L);
        runtime.queueMoves(1L, "npc-10",
                List.of(StealthMoveDTO.builder().actionType("ATTACK").build()), 2);
        runtime.executeNextMove(1L, "npc-10");
        assertEquals("greater_invis", greater.getVisibility());
    }

    @Test
    void detectionUsesDistancePenaltyAndRecordsWhoDetected() {
        rolls.clear();
        rolls.addAll(List.of(20, 5, 20)); // init 20, then miss, then hit
        // Hidden (not invisible) unskilled NPC: DC 20 is beatable with a good roll.
        StealthNpcStateDTO state = StealthNpcStateDTO.builder()
                .npcId("npc-9").npcName("Watcher").visibility("hidden")
                .stealthBonus(0).build();
        runtime.initialize(state, 1L);
        state = rows.get("1|npc-9");
        assertEquals(20, state.getCurrentStealthCheck());

        StealthRuntime.PerceptionResult miss =
                runtime.makePerceptionCheck(1L, "npc-9", 7L, 8, 20);
        assertFalse(miss.detected());
        assertEquals(5, miss.roll());
        assertEquals(2, miss.distancePenalty());
        assertEquals(20, miss.dc());
        assertEquals(11, miss.adjusted());
        assertFalse(state.getDetectedByCharacterIds().contains(7L));
        assertEquals("hidden", state.getVisibility());

        StealthRuntime.PerceptionResult hit =
                runtime.makePerceptionCheck(1L, "npc-9", 7L, 8, 10);
        assertTrue(hit.detected());
        assertEquals(20, hit.roll());
        assertEquals(27, hit.adjusted());
        assertTrue(state.getDetectedByCharacterIds().contains(7L));
        assertEquals("hidden", state.getVisibility(), "One observer must not change physical concealment");
        assertEquals(2, state.getTotalPerceptionChecks());
    }

    @Test
    void stationaryInvisibilityKeepsTheDetectionFloorOutOfEasyReach() {
        rolls.clear();
        rolls.add(20);
        StealthNpcStateDTO state = invis();
        // DC 75 (20+15+40). Even a natural 20 with +8 perception at 10ft misses.
        rolls.add(20);
        StealthRuntime.PerceptionResult result =
                runtime.makePerceptionCheck(1L, "npc-9", 7L, 8, 10);
        assertFalse(result.detected());
        assertEquals(75, result.dc());
        assertEquals(27, result.adjusted());
        assertEquals("invisible", state.getVisibility());
    }

    @Test
    void perceptionRequiresACharacterIdentityAndScopedRow() {
        invis();
        assertThrows(IllegalArgumentException.class,
                () -> runtime.makePerceptionCheck(1L, "npc-9", null, 8, 10));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.makePerceptionCheck(1L, "npc-9", 0L, 8, 10));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.makePerceptionCheck(1L, "npc-9", 7L, 8, -5));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.makePerceptionCheck(3L, "npc-9", 7L, 8, 10));
    }

    @Test
    void visibilityChangesRerollTheCheckAndDetectedIsReservedForPerception() {
        rolls.clear();
        rolls.addAll(List.of(20, 4)); // init 75, then visibility reroll
        StealthNpcStateDTO state = invis();
        runtime.updateVisibility(1L, "npc-9", "visible");
        assertEquals("visible", state.getVisibility());
        assertEquals(0, state.getCurrentStealthCheck(), "Explicit reveal no longer needs a stealth roll");
        assertEquals(0, state.getDetectionDC());
        assertThrows(IllegalArgumentException.class,
                () -> runtime.updateVisibility(1L, "npc-9", "detected"));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.updateVisibility(1L, "npc-9", null));
    }

    @Test
    void queuedMovesKeepReasoningAndCarryTheRound() {
        invis();
        StealthMoveDTO move = StealthMoveDTO.builder()
                .actionType("OBSERVE").reasoning("watch the caster").stealthDC(30).build();
        runtime.queueMoves(1L, "npc-9", List.of(move), 3);
        assertEquals(3, move.getRoundNumber());
        assertEquals("watch the caster", move.getReasoning());
        assertThrows(IllegalArgumentException.class,
                () -> runtime.queueMoves(1L, "npc-9",
                        List.of(StealthMoveDTO.builder().build()), 3));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.queueMoves(1L, "npc-9", List.of(move), 0));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.queueMoves(1L, "npc-9", List.of(move), 101));
        runtime.queueMoves(1L, "npc-9", null, 4); // no-op
        assertEquals(1, state().getQueuedMoves().size());
    }

    @Test
    void executingMovesAdvancesMetricsAndEmptyQueueIsANoOp() {
        StealthNpcStateDTO state = invis();
        runtime.executeNextMove(1L, "npc-9"); // empty queue -> unchanged
        assertEquals(0, state.getTotalMovesGenerated());
        runtime.queueMoves(1L, "npc-9",
                List.of(StealthMoveDTO.builder().actionType("OBSERVE").build()), 1);
        runtime.executeNextMove(1L, "npc-9");
        assertEquals(1, state.getTotalMovesGenerated());
        assertEquals(1, state.getExecutedMoves().size());
        assertEquals(0, state.getQueuedMoves().size());
    }

    @Test
    void removeRequiresScopeAndDeletesOnlyThatRow() {
        invis();
        runtime.remove(1L, "npc-9");
        assertTrue(runtime.find(1L, "npc-9").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> runtime.remove(1L, "npc-9"));
    }

    @Test
    void sharedRuleHelpersAgreeWithTheDtoDerivedValues() {
        assertEquals(20, StealthRuntime.invisibilityModifier("invisible", true));
        assertEquals(40, StealthRuntime.invisibilityModifier("greater_invis", false));
        assertEquals(0, StealthRuntime.invisibilityModifier("hidden", true));
        assertEquals(50, StealthRuntime.missChance("invisible"));
        assertEquals(0, StealthRuntime.missChance("visible"));
        StealthNpcStateDTO state = StealthNpcStateDTO.builder()
                .currentStealthCheck(9).visibility("greater_invis").build();
        assertEquals(20, StealthRuntime.detectionDC(state));
        assertEquals(9, StealthRuntime.detectionDC(
                StealthNpcStateDTO.builder().currentStealthCheck(9).visibility("hidden").build()));
    }

    @Test
    void invalidDiceResultsFailClosed() {
        StealthRuntime broken = new StealthRuntime(new MapStore(), () -> 21);
        assertThrows(IllegalStateException.class, () -> broken.initialize(
                StealthNpcStateDTO.builder().npcId("npc-bad").npcName("Bad").build(), 1L));
        StealthRuntime low = new StealthRuntime(new MapStore(), () -> 0);
        assertThrows(IllegalStateException.class, () -> low.initialize(
                StealthNpcStateDTO.builder().npcId("npc-low").npcName("Low").build(), 1L));
    }

    @Test
    void observersDoNotRevealEachOtherOrStripInvisibilityAndMissChance() {
        StealthNpcStateDTO state = invis();
        assertTrue(runtime.makePerceptionCheck(1L, "npc-9", 7L, 100, 0).detected());
        assertEquals("invisible", state.getVisibility());
        assertEquals(50, state.getMissChance());
        assertEquals(75, state.getDetectionDC());
        assertFalse(runtime.makePerceptionCheck(1L, "npc-9", 8L, -100, 0).detected());
        assertEquals(Set.of(7L), state.getDetectedByCharacterIds());
        assertEquals(Map.of("7", "detected"), state.getPartyDetectionStatus());
        assertFalse(runtime.makePerceptionCheck(1L, "npc-9", 7L, -100, 0).detected());
        assertTrue(state.getDetectedByCharacterIds().contains(7L), "A later failed check does not erase prior knowledge");
        assertTrue(runtime.makePerceptionCheck(1L, "npc-9", 8L, 100, 0).detected());
        assertEquals(Set.of(7L, 8L), state.getDetectedByCharacterIds());
        assertEquals("invisible", state.getVisibility());
    }

    @Test
    void rehideStartsANewDetectionEpisodeWithoutDiscardingTheQueueOrHistory() {
        StealthNpcStateDTO state = invis();
        runtime.makePerceptionCheck(1L, "npc-9", 7L, 100, 0);
        runtime.queueMoves(1L, "npc-9", List.of(StealthMoveDTO.builder().actionType("OBSERVE").build()), 1);
        runtime.executeNextMove(1L, "npc-9");
        runtime.queueMoves(1L, "npc-9", List.of(StealthMoveDTO.builder().actionType("MOVE").build()), 1);
        runtime.updateVisibility(1L, "npc-9", "hidden");
        assertEquals("hidden", state.getVisibility());
        assertFalse(state.isMoving());
        assertTrue(state.getDetectedByCharacterIds().isEmpty());
        assertTrue(state.getPartyDetectionStatus().isEmpty());
        assertEquals(1, state.getQueuedMoves().size());
        assertEquals(1, state.getExecutedMoves().size());
        assertEquals(35, state.getCurrentStealthCheck());
        runtime.makePerceptionCheck(1L, "npc-9", 8L, 100, 0);
        runtime.updateVisibility(1L, "npc-9", "visible");
        assertEquals(0, state.getCurrentStealthCheck());
        assertTrue(state.getDetectedByCharacterIds().isEmpty());
    }

    @Test
    void manualRehidePreservesInvisibilityAndNeverConsumesQueuedMoves() {
        StealthNpcStateDTO state = invis();
        runtime.makePerceptionCheck(1L, "npc-9", 7L, 100, 0);
        runtime.queueMoves(1L, "npc-9", List.of(StealthMoveDTO.builder().actionType("ATTACK").build()), 1);
        runtime.rehide(1L, "npc-9");
        assertEquals("invisible", state.getVisibility());
        assertEquals(75, state.getCurrentStealthCheck());
        assertTrue(state.getDetectedByCharacterIds().isEmpty());
        assertFalse(state.isMoving());
        assertEquals(1, state.getQueuedMoves().size());
        assertTrue(state.getExecutedMoves().isEmpty());
        assertEquals(50, state.getMissChance());
    }

    @Test
    void hideMoveResetsObserverKnowledgeButKeepsPhysicalInvisibility() {
        StealthNpcStateDTO state = invis();
        runtime.makePerceptionCheck(1L, "npc-9", 7L, 100, 0);
        runtime.queueMoves(1L, "npc-9", List.of(StealthMoveDTO.builder().actionType("HIDE").build()), 1);
        runtime.executeNextMove(1L, "npc-9");
        assertEquals("invisible", state.getVisibility());
        assertEquals(75, state.getCurrentStealthCheck());
        assertTrue(state.getDetectedByCharacterIds().isEmpty());
        assertTrue(state.getPartyDetectionStatus().isEmpty());
    }

    @Test
    void stoppingMovementAdjustsTheSharedModifierWithoutDrawingAnotherRoll() {
        StealthNpcStateDTO state = invis();
        runtime.queueMoves(1L, "npc-9", List.of(
                StealthMoveDTO.builder().actionType("MOVE").build(),
                StealthMoveDTO.builder().actionType("OBSERVE").build()), 1);
        runtime.executeNextMove(1L, "npc-9");
        assertEquals(55, state.getCurrentStealthCheck());
        runtime.executeNextMove(1L, "npc-9");
        assertEquals(75, state.getCurrentStealthCheck());
        for (String visibility : List.of("visible", "hidden", "invisible", "greater_invis")) {
            for (boolean moving : List.of(true, false)) {
                StealthNpcStateDTO sample = StealthNpcStateDTO.builder().visibility(visibility).isMoving(moving)
                        .currentStealthCheck(9).build();
                assertEquals(sample.getInvisibilityStealthModifier(), StealthRuntime.invisibilityModifier(visibility, moving));
                assertEquals(sample.getDetectionDC(), StealthRuntime.detectionDC(sample));
                assertEquals(sample.getMissChance(), StealthRuntime.missChance(visibility));
            }
        }
    }

    @Test
    void invalidVisibilityCannotMutateStateAndLegacyDetectionNeverInventsInvisibility() {
        StealthNpcStateDTO state = invis();
        runtime.makePerceptionCheck(1L, "npc-9", 7L, 100, 0);
        assertThrows(IllegalArgumentException.class, () -> runtime.updateVisibility(1L, "npc-9", "flying"));
        assertEquals("invisible", state.getVisibility());
        assertEquals(Set.of(7L), state.getDetectedByCharacterIds());
        state.setVisibility("detected");
        StealthNpcStateDTO legacy = runtime.find(1L, "npc-9").orElseThrow();
        assertEquals("visible", legacy.getVisibility());
        assertEquals(0, legacy.getMissChance());
        assertEquals(0, legacy.getDetectionDC());
    }

    private StealthNpcStateDTO state() {
        return rows.get("1|npc-9");
    }

    private class MapStore implements StealthStateStore {
        @Override
        public Optional<StealthNpcStateDTO> find(Long gameId, String npcId) {
            return Optional.ofNullable(rows.get(gameId + "|" + npcId));
        }

        @Override
        public StealthNpcStateDTO save(Long gameId, StealthNpcStateDTO state) {
            rows.put(gameId + "|" + state.getNpcId(), state);
            return state;
        }

        @Override
        public void delete(Long gameId, String npcId) {
            rows.remove(gameId + "|" + npcId);
        }
    }
}
