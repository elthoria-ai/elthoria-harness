package ai.elthoria.gameplay.initiative;

import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Authoritative initiative commands, independent of HTTP, dependency injection and persistence frameworks. */
public final class InitiativeRuntime {
    public static final int MAX_TURNS = 100;
    public static final int MAX_ENTRIES = 10_000;
    // Match persisted ordering across reloads; newly inserted tied rows follow existing IDs.
    private static final Comparator<InitiativeEntry> ORDER = Comparator
            .comparingInt(InitiativeEntry::getTotalInitiative).reversed()
            .thenComparingLong(entry -> entry.getId() > 0 ? entry.getId() : Long.MAX_VALUE);
    private final InitiativeStore store;
    private final InitiativeRoster roster;
    private final D20Roller dice;
    private final RoundAdvanceListener listener;

    public InitiativeRuntime(InitiativeStore store, InitiativeRoster roster, D20Roller dice) {
        this(store, roster, dice, RoundAdvanceListener.NOOP);
    }

    public InitiativeRuntime(InitiativeStore store, InitiativeRoster roster, D20Roller dice,
                             RoundAdvanceListener listener) {
        this.store = Objects.requireNonNull(store);
        this.roster = Objects.requireNonNull(roster);
        this.dice = Objects.requireNonNull(dice);
        this.listener = Objects.requireNonNull(listener);
    }

    public InitiativeTracker create(Long gameId) {
        if (gameId != null) store.requireCampaign(gameId, true);
        deactivate(gameId);
        return store.save(empty(gameId));
    }

    public InitiativeTracker start(Long gameId, Long encounterId, List<Long> playerIds,
                                   Map<ActorKey, Integer> turns, boolean roll) {
        return start(gameId, encounterId, playerIds, turns, null, roll);
    }

    public InitiativeTracker startLegacyTurns(Long gameId, Long encounterId, List<Long> playerIds,
                                              Map<Long, Integer> turns, boolean roll) {
        return start(gameId, encounterId, playerIds, Map.of(), turns == null ? Map.of() : turns, roll);
    }

    private InitiativeTracker start(Long gameId, Long encounterId, List<Long> playerIds,
                                     Map<ActorKey, Integer> turns, Map<Long, Integer> legacyTurns, boolean roll) {
        if (gameId != null) store.requireCampaign(gameId, true);
        Map<ActorKey, Integer> counts = turns == null ? Map.of() : turns;
        counts.values().forEach(InitiativeRuntime::turnCount);
        List<InitiativeRoster.Combatant> combatants = new ArrayList<>();
        if (encounterId != null && encounterId > 0) combatants.addAll(roster.encounter(gameId, encounterId));
        if (playerIds != null) {
            for (Long id : playerIds.stream().filter(Objects::nonNull).distinct().toList()) {
                Optional<InitiativeRoster.Combatant> player = roster.character(gameId, id);
                if (gameId != null && player.isEmpty()) {
                    throw new IllegalArgumentException("Character not found for campaign: " + id);
                }
                player.ifPresent(combatants::add);
            }
        }
        if (legacyTurns != null) counts = actorTurns(
                combatants.stream().map(InitiativeRoster.Combatant::actor).toList(), legacyTurns);
        List<ActorKey> identities = combatants.stream().map(InitiativeRoster.Combatant::actor).toList();
        if (!identities.containsAll(counts.keySet())) {
            throw new IllegalArgumentException("Combatant not found in encounter roster");
        }
        InitiativeTracker tracker = empty(gameId);
        for (InitiativeRoster.Combatant combatant : combatants) {
            Objects.requireNonNull(combatant.actor(), "Actor is required");
            int count = turnCount(counts.get(combatant.actor()));
            int quantity = combatant.quantity();
            if (quantity < 0 || quantity > MAX_ENTRIES) {
                throw new IllegalArgumentException("Invalid combatant quantity");
            }
            checkSize(tracker.getEntries().size(), (long) quantity * count);
            for (int copy = 0; copy < quantity; copy++) {
                int initiativeRoll = roll ? rollD20() : 0;
                for (int turn = 1; turn <= count; turn++) {
                    InitiativeEntry row = entry(combatant.actor(), combatant.name(),
                            combatant.initiativeBonus(), initiativeRoll, turn, count);
                    if (gameId != null && combatant.actor().player() && playerIds != null
                            && playerIds.contains(combatant.actor().entityId())) {
                        // Only a scoped character selector resolved through the roster grants PC authority.
                        row.setVerifiedCharacterId(combatant.actor().entityId());
                    }
                    tracker.addEntry(row);
                }
            }
        }
        sort(tracker);
        // Validate and load everything before replacing a currently active encounter.
        deactivate(gameId);
        return store.save(tracker);
    }

    public Optional<InitiativeTracker> find(Long trackerId, Long gameId, boolean forUpdate) {
        if (gameId != null) store.requireCampaign(gameId, false);
        if (trackerId == null) return Optional.empty();
        return store.find(trackerId, gameId, forUpdate)
                .filter(tracker -> tracker.isActive() && Objects.equals(gameId, tracker.getGameId()));
    }

    public InitiativeTracker require(Long trackerId, Long gameId, boolean forUpdate) {
        if (trackerId == null) throw new IllegalArgumentException("Tracker ID is required");
        return find(trackerId, gameId, forUpdate).orElseThrow(() -> new IllegalArgumentException(
                gameId == null ? "Legacy tracker not found" : "Tracker not found for campaign"));
    }

    public Optional<InitiativeTracker> active(Long gameId, boolean forUpdate) {
        Objects.requireNonNull(gameId, "Campaign is required");
        store.requireCampaign(gameId, false);
        return ownedActive(gameId, forUpdate).stream().findFirst();
    }

    public InitiativeTracker getOrCreateActive(Long gameId) {
        Objects.requireNonNull(gameId, "Campaign is required");
        store.requireCampaign(gameId, true);
        List<InitiativeTracker> active = ownedActive(gameId, true);
        if (active.isEmpty()) return store.save(empty(gameId));
        deactivateRows(active.subList(1, active.size()));
        return active.get(0);
    }

    public InitiativeTracker updateTurns(Long trackerId, Long gameId, Map<ActorKey, Integer> counts) {
        return updateTurns(require(trackerId, gameId, true), counts);
    }

    private InitiativeTracker updateTurns(InitiativeTracker tracker, Map<ActorKey, Integer> counts) {
        if (counts == null) throw new IllegalArgumentException("Turn counts must not be null");
        counts.values().forEach(InitiativeRuntime::turnCount);
        Map<ActorKey, List<InitiativeEntry>> actors = new LinkedHashMap<>();
        for (InitiativeEntry entry : tracker.getEntries()) {
            actors.computeIfAbsent(ActorKey.of(entry), ignored -> new ArrayList<>()).add(entry);
        }
        if (!actors.keySet().containsAll(counts.keySet())) {
            throw new IllegalArgumentException("Combatant not found in tracker");
        }
        InitiativeEntry current = currentEntry(tracker);
        List<InitiativeEntry> replacement = new ArrayList<>();
        for (var actor : actors.entrySet()) {
            int count = turnCount(counts.get(actor.getKey()));
            // An NPC quantity represents independent combatants, not extra turns of one NPC.
            List<InitiativeEntry> templates = actor.getKey().player() ? List.of(actor.getValue().get(0))
                    : actor.getValue().stream().filter(e -> e.getTurnNumber() <= 1).toList();
            if (templates.isEmpty()) templates = List.of(actor.getValue().get(0));
            checkSize(replacement.size(), (long) templates.size() * count);
            for (InitiativeEntry template : templates) {
                for (int turn = 1; turn <= count; turn++) {
                    InitiativeEntry entry = entry(actor.getKey(), baseName(template.getName()),
                            template.getInitiativeBonus(), template.getInitiativeRoll(), turn, count);
                    entry.setTotalInitiative(template.getTotalInitiative());
                    entry.setVerifiedCharacterId(template.getVerifiedCharacterId());
                    entry.setTracker(tracker);
                    replacement.add(entry);
                }
            }
        }
        tracker.getEntries().clear();
        tracker.getEntries().addAll(replacement);
        sort(tracker);
        normalizePosition(tracker);
        if (current != null) {
            ActorKey active = ActorKey.of(current);
            int activeTurn = Math.min(Math.max(1, current.getTurnNumber()), turnCount(counts.get(active)));
            for (int index = 0; index < tracker.getEntries().size(); index++) {
                InitiativeEntry candidate = tracker.getEntries().get(index);
                if (active.equals(ActorKey.of(candidate)) && candidate.getTurnNumber() == activeTurn) {
                    tracker.setCurrentTurn(index);
                    break;
                }
            }
        }
        return store.save(tracker);
    }

    /** Compatibility for old ID-only APIs: never merge a character and NPC sharing an ID. */
    public InitiativeTracker updateLegacyTurns(Long trackerId, Long gameId, Map<Long, Integer> counts) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        return updateTurns(tracker, actorTurns(tracker.getEntries().stream().map(ActorKey::of).toList(), counts));
    }

    public static Map<ActorKey, Integer> actorTurns(List<ActorKey> actors, Map<Long, Integer> counts) {
        if (counts == null) throw new IllegalArgumentException("Turn counts must not be null");
        Map<ActorKey, Integer> result = new LinkedHashMap<>();
        for (var requested : counts.entrySet()) {
            turnCount(requested.getValue());
            List<ActorKey> matches = actors.stream()
                    .filter(actor -> Objects.equals(actor.entityId(), requested.getKey())).distinct().toList();
            if (matches.size() > 1) throw new IllegalArgumentException(
                    "Ambiguous entity ID; use actor keys or entry IDs: " + requested.getKey());
            if (!matches.isEmpty()) result.put(matches.get(0), requested.getValue());
        }
        return result;
    }

    public InitiativeTracker advance(Long trackerId, Long gameId) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        normalizePosition(tracker);
        if (tracker.getEntries().isEmpty()) return tracker;
        int next = (tracker.getCurrentTurn() + 1) % tracker.getEntries().size();
        int previousRound = tracker.getRoundNumber();
        if (next == 0 && previousRound == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Round limit reached");
        }
        tracker.setCurrentTurn(next);
        if (next == 0) {
            tracker.setRoundNumber(previousRound + 1);
            listener.onRoundAdvanced(tracker, previousRound);
        }
        return store.save(tracker);
    }

    public InitiativeTracker rewind(Long trackerId, Long gameId) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        normalizePosition(tracker);
        if (tracker.getEntries().isEmpty()) return tracker;
        int previous = tracker.getCurrentTurn() - 1;
        if (previous < 0) {
            previous = tracker.getEntries().size() - 1;
            tracker.setRoundNumber(Math.max(1, tracker.getRoundNumber() - 1));
        }
        tracker.setCurrentTurn(previous);
        return store.save(tracker);
    }

    public void clear(Long trackerId, Long gameId) {
        store.delete(require(trackerId, gameId, true));
    }

    public InitiativeTracker add(Long trackerId, Long gameId, InitiativeEntry entry, boolean roll) {
        if (entry == null || entry.getId() != 0L) {
            throw new IllegalArgumentException("A new initiative entry is required");
        }
        int count = turnCount(entry.getTotalTurns() == 0 ? null : entry.getTotalTurns());
        if (entry.getTurnNumber() < 0 || entry.getTurnNumber() > count) {
            throw new IllegalArgumentException("Invalid turn number");
        }
        // Entries can also be ad-hoc player-labelled combatants. Hosts resolve/validate
        // real character selectors before creating this metadata; do not infer ownership
        // from isPlayer alone (it is also a presentation flag for custom combatants).
        InitiativeTracker tracker = trackerId == null ? getOrCreateActive(gameId)
                : require(trackerId, gameId, true);
        if (entry.getVerifiedCharacterId() != null
                && (entry.getVerifiedCharacterId() != entry.getEntityId()
                || roster.character(gameId, entry.getVerifiedCharacterId()).isEmpty())) {
            throw new IllegalArgumentException("Verified character not found for tracker campaign");
        }
        checkSize(tracker.getEntries().size(), 1);
        InitiativeEntry current = currentEntry(tracker);
        if (roll) entry.setInitiativeRoll(rollD20());
        entry.setTotalInitiative(Math.addExact(entry.getInitiativeRoll(), entry.getInitiativeBonus()));
        entry.setTotalTurns(count);
        if (entry.getTurnNumber() == 0) entry.setTurnNumber(1);
        tracker.addEntry(entry);
        sort(tracker);
        restoreCurrentEntry(tracker, current);
        return store.saveAdded(tracker, entry);
    }

    public InitiativeTracker remove(Long trackerId, Long gameId, long entryId) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        InitiativeEntry entry = requiredEntry(tracker, entryId);
        InitiativeEntry current = currentEntry(tracker);
        tracker.removeEntry(entry);
        // If the current row was removed, select its successor (or first row after the last).
        // Roster edits are not completed rounds and must not trigger round effects.
        restoreCurrentEntry(tracker, current);
        return store.save(tracker);
    }

    public InitiativeEntry roll(Long trackerId, Long gameId, long entryId) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        InitiativeEntry entry = requiredEntry(tracker, entryId);
        InitiativeEntry current = currentEntry(tracker);
        setRoll(entry, rollD20());
        sort(tracker);
        restoreCurrentEntry(tracker, current);
        store.save(tracker);
        return entry;
    }

    public InitiativeTracker reroll(Long trackerId, Long gameId) {
        InitiativeTracker tracker = require(trackerId, gameId, true);
        // Draw all values first so an invalid RNG cannot leave a partially rolled aggregate.
        List<Integer> rolls = tracker.getEntries().stream().map(ignored -> rollD20()).toList();
        for (int i = 0; i < rolls.size(); i++) setRoll(tracker.getEntries().get(i), rolls.get(i));
        sort(tracker);
        tracker.setCurrentTurn(0);
        return store.save(tracker);
    }

    public InitiativeEntry set(Long trackerId, Long gameId, long entryId, Integer roll, Integer total) {
        if ((roll == null) == (total == null)) throw new IllegalArgumentException(
                "Provide exactly one of initiative or roll");
        InitiativeTracker tracker = require(trackerId, gameId, true);
        InitiativeEntry entry = requiredEntry(tracker, entryId);
        int value = roll == null ? Math.subtractExact(total, entry.getInitiativeBonus()) : roll;
        InitiativeEntry current = currentEntry(tracker);
        setRoll(entry, value);
        sort(tracker);
        restoreCurrentEntry(tracker, current);
        store.save(tracker);
        return entry;
    }

    /** Legacy selectors must be unambiguous across actor namespaces and encounter instances. */
    public InitiativeEntry select(InitiativeTracker tracker, Long entryId, Long entityId, String name) {
        return select(tracker, entryId, entityId, name, null);
    }

    public InitiativeEntry select(InitiativeTracker tracker, Long entryId, Long entityId, String name,
                                  Long encounterEntryId) {
        int selectors = (entryId == null ? 0 : 1) + (entityId == null ? 0 : 1)
                + (name == null || name.isBlank() ? 0 : 1) + (encounterEntryId == null ? 0 : 1);
        if (selectors != 1) throw new IllegalArgumentException(
                "Provide exactly one of entry_id, encounter_entry_id, entity_id, or name");
        List<InitiativeEntry> matches = tracker.getEntries().stream().filter(entry -> entryId != null
                ? entry.getId() == entryId : encounterEntryId != null
                ? encounterEntryId.equals(entry.getEncounterEntryId()) : entityId != null
                ? entry.getEntityId() == entityId
                : entry.getName() != null && entry.getName().equalsIgnoreCase(name)).toList();
        if (entryId == null && matches.stream().map(ActorKey::of).distinct().count() > 1) {
            throw new IllegalArgumentException("Ambiguous combatant; use entry_id");
        }
        return matches.isEmpty() ? null : matches.get(0);
    }

    private InitiativeEntry requiredEntry(InitiativeTracker tracker, long entryId) {
        InitiativeEntry entry = select(tracker, entryId, null, null);
        if (entry == null) throw new IllegalArgumentException("Combatant not found in tracker");
        return entry;
    }

    private List<InitiativeTracker> ownedActive(Long gameId, boolean forUpdate) {
        return store.active(gameId, forUpdate).stream()
                .filter(t -> t.isActive() && Objects.equals(gameId, t.getGameId())).toList();
    }

    private void deactivate(Long gameId) {
        // Legacy creation has always been session-local; do not deactivate other browsers.
        if (gameId != null) deactivateRows(ownedActive(gameId, true));
    }

    private void deactivateRows(List<InitiativeTracker> trackers) {
        if (trackers.isEmpty()) return;
        trackers.forEach(tracker -> tracker.setActive(false));
        store.saveAll(trackers);
    }

    private static InitiativeTracker empty(Long gameId) {
        return InitiativeTracker.builder().gameId(gameId).currentTurn(0).roundNumber(1)
                .isActive(true).entries(new ArrayList<>()).build();
    }

    private static InitiativeEntry entry(ActorKey actor, String name, int bonus, int roll, int turn, int count) {
        String safeName = name == null ? (actor.player() ? "Unknown Character" : "Unknown NPC") : name;
        return InitiativeEntry.builder().entityId(actor.entityId()).isPlayer(actor.player())
                .encounterEntryId(actor.encounterEntryId())
                .name(safeName + (count > 1 ? " (Turn " + turn + ")" : ""))
                .initiativeBonus(bonus).initiativeRoll(roll).totalInitiative(Math.addExact(roll, bonus))
                .turnNumber(turn).totalTurns(count).build();
    }

    private static String baseName(String name) {
        return name == null ? null : name.replaceFirst(" \\(Turn [0-9]+\\)$", "");
    }

    private static int turnCount(Integer count) {
        if (count == null) return 1;
        if (count < 1 || count > MAX_TURNS) throw new IllegalArgumentException(
                "Turn count must be between 1 and " + MAX_TURNS);
        return count;
    }

    private static void checkSize(int current, long extra) {
        if (current + extra > MAX_ENTRIES) throw new IllegalArgumentException("Too many initiative entries");
    }

    private int rollD20() {
        int value = dice.roll();
        if (value < 1 || value > 20) throw new IllegalArgumentException("d20 result must be between 1 and 20");
        return value;
    }

    private static void setRoll(InitiativeEntry entry, int value) {
        int total = Math.addExact(value, entry.getInitiativeBonus());
        entry.setInitiativeRoll(value);
        entry.setTotalInitiative(total);
    }

    private static void sort(InitiativeTracker tracker) {
        // List.sort is stable: equal totals retain their prior/roster order.
        tracker.getEntries().sort(ORDER);
    }

    private static InitiativeEntry currentEntry(InitiativeTracker tracker) {
        int index = tracker.getCurrentTurn();
        return index >= 0 && index < tracker.getEntries().size() ? tracker.getEntries().get(index) : null;
    }

    private static void restoreCurrentEntry(InitiativeTracker tracker, InitiativeEntry current) {
        for (int i = 0; current != null && i < tracker.getEntries().size(); i++) {
            if (tracker.getEntries().get(i) == current) {
                tracker.setCurrentTurn(i);
                break;
            }
        }
        normalizePosition(tracker);
    }

    private static void normalizePosition(InitiativeTracker tracker) {
        int size = tracker.getEntries().size();
        if (tracker.getCurrentTurn() < 0 || tracker.getCurrentTurn() >= size) tracker.setCurrentTurn(0);
        tracker.setRoundNumber(Math.max(1, tracker.getRoundNumber()));
    }
}
