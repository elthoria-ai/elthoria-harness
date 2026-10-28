package ai.elthoria.gameplay.initiative;

import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

/** Executes real commands against explicit in-memory ports, without a Spring context or database. */
class InitiativeRuntimeTest {
    private final MemoryStore store = new MemoryStore();
    private final Roster roster = new Roster();
    private final ArrayDeque<Integer> rolls = new ArrayDeque<>();
    private final List<Integer> advanced = new ArrayList<>();
    private final InitiativeRuntime runtime = new InitiativeRuntime(store, roster, rolls::remove,
            (tracker, previousRound) -> {
                assertEquals(previousRound + 1, tracker.getRoundNumber());
                assertEquals(0, tracker.getCurrentTurn());
                advanced.add(previousRound);
            });

    @Test
    void startsLoadsRosterRollsOncePerCombatantAndKeepsStableTiesWithOverlappingIds() {
        roster.players.put(7L, combatant(true, 7, "Hero", 2, 1));
        roster.encounters.put(5L, List.of(combatant(false, 7, "Foe", 2, 2)));
        rolls.addAll(List.of(10, 10, 10));
        InitiativeTracker tracker = runtime.start(1L, 5L, List.of(7L, 7L),
                Map.of(new ActorKey(true, 7), 2), true);

        assertEquals(List.of("Foe", "Foe", "Hero (Turn 1)", "Hero (Turn 2)"), names(tracker));
        assertEquals(List.of(false, false, true, true), tracker.getEntries().stream()
                .map(InitiativeEntry::isPlayer).toList());
        assertTrue(tracker.getEntries().stream().filter(InitiativeEntry::isPlayer)
                .allMatch(e -> Long.valueOf(7).equals(e.getVerifiedCharacterId())));
        assertTrue(tracker.getEntries().stream().filter(e -> !e.isPlayer())
                .allMatch(e -> e.getVerifiedCharacterId() == null));
        assertTrue(rolls.isEmpty(), "one draw per independent combatant, shared by its extra turns");
        assertTrue(tracker.getEntries().stream().allMatch(e -> e.getTracker() == tracker));
        assertTrue(tracker.getEntries().stream().allMatch(e -> e.getTotalInitiative() == 12));
        assertEquals(1L, tracker.getGameId());
        assertEquals(List.of("campaign:1:true", "active:1:true"), store.locks);
    }

    @Test
    void typedTurnUpdatesDoNotMergePlayersAndNpcsOrCollapseIndependentNpcCopies() {
        roster.players.put(7L, combatant(true, 7, "Hero", 0, 1));
        roster.encounters.put(5L, List.of(combatant(false, 7, "Foe", 0, 2)));
        InitiativeTracker tracker = runtime.start(1L, 5L, List.of(7L), Map.of(), false);
        runtime.updateTurns(tracker.getId(), 1L, Map.of(new ActorKey(true, 7), 2,
                new ActorKey(false, 7), 3));

        assertEquals(8, tracker.getEntries().size());
        assertEquals(2, tracker.getEntries().stream().filter(InitiativeEntry::isPlayer).count());
        assertEquals(6, tracker.getEntries().stream().filter(e -> !e.isPlayer()).count());
        assertTrue(tracker.getEntries().stream().filter(InitiativeEntry::isPlayer)
                .allMatch(e -> Long.valueOf(7).equals(e.getVerifiedCharacterId())),
                "Reallocating turns must preserve verified character linkage");
        assertThrows(IllegalArgumentException.class,
                () -> runtime.updateLegacyTurns(tracker.getId(), 1L, Map.of(7L, 2)));
        assertThrows(IllegalArgumentException.class, () -> runtime.select(tracker, null, 7L, null));
        InitiativeEntry hero = tracker.getEntries().stream().filter(InitiativeEntry::isPlayer).findFirst().orElseThrow();
        assertSame(hero, runtime.select(tracker, hero.getId(), null, null));
    }

    @Test
    void legacyStartRejectsAmbiguousTurnMapInsteadOfMergingActorNamespaces() {
        roster.players.put(7L, combatant(true, 7, "Hero", 0, 1));
        roster.encounters.put(5L, List.of(combatant(false, 7, "Foe", 0, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.startLegacyTurns(1L, 5L, List.of(7L), Map.of(7L, 2), false));
        assertTrue(store.rows.isEmpty());
    }

    @Test
    void allEntryCommandsPersistThroughTheStoreAndUseTheReplayableDice() {
        InitiativeTracker tracker = runtime.create(1L);
        InitiativeEntry first = newEntry(false, 9, "First", 2);
        InitiativeEntry second = newEntry(false, 10, "Second", 2);
        rolls.addAll(List.of(15, 4, 6, 6, 20));
        runtime.add(tracker.getId(), 1L, first, true);
        runtime.add(tracker.getId(), 1L, second, true);
        assertEquals(List.of("First", "Second"), names(tracker));
        runtime.set(tracker.getId(), 1L, second.getId(), null, 17);
        assertEquals(List.of("First", "Second"), names(tracker), "equal totals retain order");
        tracker.setCurrentTurn(1);
        runtime.reroll(tracker.getId(), 1L);
        assertEquals(0, tracker.getCurrentTurn());
        assertEquals(List.of("First", "Second"), names(tracker));
        assertEquals(8, second.getTotalInitiative());
        assertSame(second, runtime.roll(tracker.getId(), 1L, second.getId()));
        assertEquals(List.of("Second", "First"), names(tracker));
        assertEquals(22, second.getTotalInitiative());
        runtime.remove(tracker.getId(), 1L, second.getId());
        assertNull(second.getTracker());
        assertEquals(List.of("First"), names(tracker));
        assertTrue(advanced.isEmpty(), "roll, set and removal must not process round effects");
        assertEquals(2, store.added);
        runtime.clear(tracker.getId(), 1L);
        assertTrue(store.rows.isEmpty());
        assertTrue(store.locks.stream().filter(lock -> lock.startsWith("find:")).allMatch(lock -> lock.endsWith(":true")));
    }

    @Test
    void rosterEditsPreserveTheCurrentCombatantWithoutCompletingARound() {
        InitiativeTracker tracker = runtime.create(1L);
        InitiativeEntry first = newEntry(false, 1, "First", 30);
        InitiativeEntry current = newEntry(false, 2, "Current", 20);
        InitiativeEntry last = newEntry(false, 3, "Last", 10);
        runtime.add(tracker.getId(), 1L, first, false);
        runtime.add(tracker.getId(), 1L, current, false);
        runtime.add(tracker.getId(), 1L, last, false);
        tracker.setCurrentTurn(1);
        InitiativeEntry newcomer = newEntry(false, 4, "Newcomer", 40);
        runtime.add(tracker.getId(), 1L, newcomer, false);
        assertSame(current, tracker.getEntries().get(tracker.getCurrentTurn()));
        runtime.remove(tracker.getId(), 1L, first.getId());
        assertSame(current, tracker.getEntries().get(tracker.getCurrentTurn()));
        runtime.set(tracker.getId(), 1L, last.getId(), null, 50);
        assertSame(current, tracker.getEntries().get(tracker.getCurrentTurn()));
        rolls.add(20);
        runtime.roll(tracker.getId(), 1L, current.getId());
        assertSame(current, tracker.getEntries().get(tracker.getCurrentTurn()));
        runtime.remove(tracker.getId(), 1L, current.getId());
        assertSame(newcomer, tracker.getEntries().get(tracker.getCurrentTurn()));
        runtime.remove(tracker.getId(), 1L, newcomer.getId());
        assertSame(last, tracker.getEntries().get(tracker.getCurrentTurn()));
        assertEquals(1, tracker.getRoundNumber());
        assertTrue(advanced.isEmpty());
    }

    @Test
    void onlyExplicitScopedCharacterLinksGrantEffectAuthority() {
        roster.players.put(7L, combatant(true, 7, "Hero", 0, 1));
        InitiativeTracker tracker = runtime.create(1L);
        InitiativeEntry custom = newEntry(true, 7, "Custom player-labelled actor", 0);
        runtime.add(tracker.getId(), 1L, custom, false);
        assertNull(custom.getVerifiedCharacterId());
        InitiativeEntry verified = newEntry(true, 7, "Hero", 0);
        verified.setVerifiedCharacterId(7L);
        runtime.add(tracker.getId(), 1L, verified, false);
        assertEquals(7L, verified.getVerifiedCharacterId());
        InitiativeEntry foreign = newEntry(true, 77, "Foreign", 0);
        foreign.setVerifiedCharacterId(77L);
        assertThrows(IllegalArgumentException.class,
                () -> runtime.add(tracker.getId(), 1L, foreign, false));
        InitiativeEntry mismatched = newEntry(true, 8, "Mismatched", 0);
        mismatched.setVerifiedCharacterId(7L);
        assertThrows(IllegalArgumentException.class,
                () -> runtime.add(tracker.getId(), 1L, mismatched, false));
        assertEquals(2, tracker.getEntries().size());
    }

    @Test
    void settingATieUsesPersistedIdentityRatherThanThePreviousScoreOrder() {
        InitiativeTracker tracker = runtime.create(1L);
        InitiativeEntry first = newEntry(false, 1, "First", 0);
        InitiativeEntry second = newEntry(false, 2, "Second", 0);
        runtime.add(tracker.getId(), 1L, first, false);
        runtime.add(tracker.getId(), 1L, second, false);
        runtime.set(tracker.getId(), 1L, second.getId(), null, 20);
        assertEquals(List.of("Second", "First"), names(tracker));
        runtime.set(tracker.getId(), 1L, first.getId(), null, 20);
        assertEquals(List.of("First", "Second"), names(tracker),
                "In-memory order must agree with persisted total DESC, id ASC after restart");
    }

    @Test
    void listenerRunsExactlyOnceOnlyOnForwardWrapNotRewindRerollOrEmpty() {
        InitiativeTracker tracker = runtime.create(1L);
        runtime.advance(tracker.getId(), 1L);
        assertTrue(advanced.isEmpty());
        runtime.add(tracker.getId(), 1L, newEntry(false, 1, "One", 0), false);
        runtime.add(tracker.getId(), 1L, newEntry(false, 2, "Two", 0), false);
        runtime.advance(tracker.getId(), 1L);
        assertTrue(advanced.isEmpty());
        runtime.advance(tracker.getId(), 1L);
        assertEquals(List.of(1), advanced);
        runtime.rewind(tracker.getId(), 1L);
        assertEquals(1, tracker.getRoundNumber());
        rolls.addAll(List.of(2, 3));
        runtime.reroll(tracker.getId(), 1L);
        assertEquals(List.of(1), advanced);
        tracker.setCurrentTurn(-100);
        tracker.setRoundNumber(0);
        runtime.advance(tracker.getId(), 1L);
        assertEquals(1, tracker.getCurrentTurn());
        assertEquals(1, tracker.getRoundNumber());
    }

    @Test
    void defaultListenerIsNoopAndRoundCannotOverflow() {
        InitiativeRuntime noop = new InitiativeRuntime(store, roster, () -> 10);
        InitiativeTracker tracker = noop.create(1L);
        noop.add(tracker.getId(), 1L, newEntry(false, 1, "Solo", 0), false);
        noop.advance(tracker.getId(), 1L);
        assertEquals(2, tracker.getRoundNumber());
        tracker.setRoundNumber(Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> noop.advance(tracker.getId(), 1L));
        assertEquals(Integer.MAX_VALUE, tracker.getRoundNumber());
    }

    @Test
    void rejectsInvalidTurnsDiceAndExcessiveRostersBeforeReplacingActiveCombat() {
        InitiativeTracker original = runtime.create(1L);
        roster.encounters.put(5L, List.of(combatant(false, 7, "Foe", 0, 1)));
        for (int count : List.of(0, -1, InitiativeRuntime.MAX_TURNS + 1, Integer.MAX_VALUE)) {
            assertThrows(IllegalArgumentException.class, () -> runtime.start(1L, 5L, List.of(),
                    Map.of(new ActorKey(false, 7), count), false));
            assertThrows(IllegalArgumentException.class, () -> runtime.updateTurns(original.getId(), 1L,
                    Map.of(new ActorKey(false, 7), count)));
        }
        rolls.add(0);
        assertThrows(IllegalArgumentException.class, () -> runtime.start(1L, 5L, List.of(), Map.of(), true));
        roster.encounters.put(5L, List.of(combatant(false, 7, "Foe", 0, InitiativeRuntime.MAX_ENTRIES + 1)));
        assertThrows(IllegalArgumentException.class, () -> runtime.start(1L, 5L, List.of(), Map.of(), false));
        assertTrue(original.isActive());
        assertEquals(1, store.rows.size());
    }

    @Test
    void scopedStartNeverLoadsAForeignEncounter() {
        roster.players.put(7L, combatant(true, 7, "Hero", 0, 1));
        // The host port filters: campaign 1 does not own encounter 5, so it sees none.
        roster.foreignEncounterIds.add(5L);
        InitiativeTracker scoped = runtime.start(1L, 5L, List.of(7L), Map.of(), false);
        assertEquals(List.of("Hero"), names(scoped), "a foreign encounter must contribute no combatants");
        assertTrue(scoped.getEntries().stream().noneMatch(e -> !e.isPlayer()));

        // Legacy (null-campaign) start still loads through its own port call.
        roster.foreignEncounterIds.clear();
        roster.encounters.put(5L, List.of(combatant(false, 7, "LegacyFoe", 0, 1)));
        InitiativeTracker legacy = runtime.startLegacyTurns(null, 5L, List.of(), Map.of(), false);
        assertEquals(List.of("LegacyFoe"), names(legacy));
    }

    @Test
    void scopedOwnershipIsCheckedEvenIfAPortReturnsAForeignOrLegacyTracker() {
        InitiativeTracker legacy = runtime.create(null);
        assertThrows(IllegalArgumentException.class, () -> runtime.advance(legacy.getId(), 1L));
        InitiativeTracker foreign = runtime.create(2L);
        assertThrows(IllegalArgumentException.class, () -> runtime.rewind(foreign.getId(), 1L));
        assertThrows(IllegalArgumentException.class, () -> runtime.clear(foreign.getId(), null));
        assertTrue(runtime.find(foreign.getId(), 1L, false).isEmpty());
        foreign.setActive(false);
        assertThrows(IllegalArgumentException.class, () -> runtime.advance(foreign.getId(), 2L));
        assertThrows(IllegalArgumentException.class, () -> runtime.create(99L));
        assertThrows(IllegalArgumentException.class,
                () -> runtime.start(1L, null, List.of(77L), Map.of(), false));
    }

    @Test
    void replacementAndGetOrCreateDeactivateDuplicatesButNeverLegacyBrowsers() {
        InitiativeTracker legacy1 = runtime.create(null);
        InitiativeTracker legacy2 = runtime.create(null);
        assertTrue(legacy1.isActive());
        assertTrue(legacy2.isActive());
        InitiativeTracker old = runtime.create(1L);
        InitiativeTracker newest = runtime.start(1L, null, List.of(), Map.of(), false);
        assertFalse(old.isActive());
        old.setActive(true); // Deliberately simulate rows created before the invariant was enforced.
        assertSame(newest, runtime.getOrCreateActive(1L));
        assertFalse(old.isActive());
        assertSame(newest, runtime.active(1L, false).orElseThrow());
    }

    @Test
    void sameTemplateInstancesKeepSeparateTurnsSelectorsAndDtoIdentity() {
        ActorKey first = new ActorKey(false, 7, 101L);
        ActorKey second = new ActorKey(false, 7, 102L);
        ActorKey player = new ActorKey(true, 7);
        roster.players.put(7L, combatant(true, 7, "Hero", 0, 1));
        roster.encounters.put(5L, List.of(new InitiativeRoster.Combatant(first, "Guard", 0, 1),
                new InitiativeRoster.Combatant(second, "Guard", 0, 1)));
        InitiativeTracker tracker = runtime.start(1L, 5L, List.of(7L), Map.of(), false);
        assertEquals(3, tracker.getEntries().size());
        assertThrows(IllegalArgumentException.class, () -> runtime.select(tracker, null, 7L, null));
        assertThrows(IllegalArgumentException.class, () -> runtime.select(tracker, null, null, "Guard"));
        InitiativeEntry selected = runtime.select(tracker, null, null, null, 102L);
        assertEquals(second, ActorKey.of(selected));
        tracker.setCurrentTurn(tracker.getEntries().indexOf(selected));
        runtime.updateTurns(tracker.getId(), 1L, Map.of(first, 3, second, 1, player, 2));
        assertEquals(3, tracker.getEntries().stream().filter(e -> first.equals(ActorKey.of(e))).count());
        assertEquals(1, tracker.getEntries().stream().filter(e -> second.equals(ActorKey.of(e))).count());
        assertEquals(second, ActorKey.of(tracker.getEntries().get(tracker.getCurrentTurn())));
        InitiativeEntry instance = runtime.select(tracker, null, null, null, 101L);
        assertEquals(101L, instance.mapToDTO().getEncounterEntryId());
        assertEquals(101L, instance.mapToDTO().mapToEntity().getEncounterEntryId());
        assertNull(instance.mapToDTO(false).getEncounterEntryId());
        assertNull(instance.mapToDTO().mapToEntity(false).getEncounterEntryId());
        assertThrows(IllegalArgumentException.class, () -> runtime.updateLegacyTurns(tracker.getId(), 1L, Map.of(7L, 2)));
    }

    @Test
    void foreignInstanceCountsFailBeforeReplacingAnActiveTracker() {
        InitiativeTracker existing = runtime.create(1L);
        assertThrows(IllegalArgumentException.class, () -> runtime.start(1L, null, List.of(),
                Map.of(new ActorKey(false, 7, 999L), 2), false));
        assertTrue(existing.isActive());
        assertThrows(IllegalArgumentException.class, () -> runtime.updateTurns(existing.getId(), 1L,
                Map.of(new ActorKey(false, 7, 999L), 2)));
        assertTrue(existing.getEntries().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new ActorKey(true, 7, 101L));
    }

    private static InitiativeRoster.Combatant combatant(boolean player, long id, String name, int bonus, int quantity) {
        return new InitiativeRoster.Combatant(new ActorKey(player, id), name, bonus, quantity);
    }

    private static InitiativeEntry newEntry(boolean player, long id, String name, int bonus) {
        return InitiativeEntry.builder().isPlayer(player).entityId(id).name(name).initiativeBonus(bonus)
                .turnNumber(1).totalTurns(1).build();
    }

    private static List<String> names(InitiativeTracker tracker) {
        return tracker.getEntries().stream().map(InitiativeEntry::getName).toList();
    }

    private static class Roster implements InitiativeRoster {
        final Map<Long, Combatant> players = new LinkedHashMap<>();
        final Map<Long, List<Combatant>> encounters = new LinkedHashMap<>();
        final java.util.Set<Long> foreignEncounterIds = new java.util.HashSet<>();
        @Override public Optional<Combatant> character(Long gameId, long id) { return Optional.ofNullable(players.get(id)); }
        @Override public List<Combatant> encounter(Long gameId, long id) {
            if (gameId != null && foreignEncounterIds.contains(id)) return List.of();
            List<Combatant> scoped = encounters.get(id);
            return scoped != null ? scoped : List.of();
        }
    }

    private static class MemoryStore implements InitiativeStore {
        final Map<Long, InitiativeTracker> rows = new LinkedHashMap<>();
        final List<String> locks = new ArrayList<>();
        long nextTracker = 1;
        long nextEntry = 1;
        int added;
        @Override public void requireCampaign(Long id, boolean forUpdate) {
            locks.add("campaign:" + id + ":" + forUpdate);
            if (id == null || id > 2) throw new IllegalArgumentException("Campaign not found");
        }
        @Override public Optional<InitiativeTracker> find(Long id, Long owner, boolean forUpdate) {
            locks.add("find:" + id + ":" + forUpdate);
            return Optional.ofNullable(rows.get(id)); // Intentionally no ownership filtering: core must enforce it too.
        }
        @Override public List<InitiativeTracker> active(Long owner, boolean forUpdate) {
            locks.add("active:" + owner + ":" + forUpdate);
            List<InitiativeTracker> result = new ArrayList<>(rows.values());
            java.util.Collections.reverse(result);
            return result;
        }
        @Override public InitiativeTracker save(InitiativeTracker tracker) {
            if (tracker.getId() == null) tracker.setId(nextTracker++);
            for (InitiativeEntry entry : tracker.getEntries()) if (entry.getId() == 0) entry.setId(nextEntry++);
            rows.put(tracker.getId(), tracker);
            return tracker;
        }
        @Override public InitiativeTracker saveAdded(InitiativeTracker tracker, InitiativeEntry entry) {
            added++;
            return save(tracker);
        }
        @Override public void delete(InitiativeTracker tracker) { rows.remove(tracker.getId()); }
    }
}
