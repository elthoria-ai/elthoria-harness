package ai.elthoria.application.adapter;

import ai.elthoria.application.port.InitiativeTrackerReadPort;
import ai.elthoria.contracts.combat.InitiativeTrackerSnapshot;
import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.services.InitiativeTrackerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Maps persistence-backed trackers to the bounded campaign API contract. */
@Service
@RequiredArgsConstructor
public class InitiativeTrackerReadAdapter implements InitiativeTrackerReadPort {

    private final InitiativeTrackerService trackerService;

    @Override
    public Optional<InitiativeTrackerSnapshot> activeForGame(Long gameId) {
        return trackerService.findActiveForGame(gameId).map(InitiativeTrackerReadAdapter::map);
    }

    @Override
    public Optional<InitiativeTrackerSnapshot> findForGame(Long gameId, Long trackerId) {
        return trackerService.findForGame(trackerId, gameId).map(InitiativeTrackerReadAdapter::map);
    }

    static InitiativeTrackerSnapshot map(InitiativeTracker tracker) {
        List<InitiativeEntry> entries = tracker.getEntries() == null
                ? List.of() : tracker.getEntries().stream()
                        .filter(java.util.Objects::nonNull)
                        .toList();
        int totalCombatants = entries.size();
        int absoluteCurrentIndex = entries.isEmpty() ? 0
                : Math.max(0, Math.min(tracker.getCurrentTurn(), entries.size() - 1));
        int windowSize = Math.min(entries.size(), InitiativeTrackerSnapshot.MAX_COMBATANTS);
        int windowStart = entries.size() <= windowSize ? 0
                : Math.max(0, Math.min(
                        absoluteCurrentIndex - (windowSize / 2), entries.size() - windowSize));
        List<InitiativeEntry> projectedEntries = entries.subList(
                windowStart, windowStart + windowSize);
        int currentIndex = entries.isEmpty() ? 0 : absoluteCurrentIndex - windowStart;
        List<InitiativeTrackerSnapshot.Combatant> combatants = new ArrayList<>();
        for (int index = 0; index < projectedEntries.size(); index++) {
            InitiativeEntry entry = projectedEntries.get(index);
            boolean player = entry.isPlayer();
            combatants.add(new InitiativeTrackerSnapshot.Combatant(
                    player && entry.getId() > 0 ? entry.getId() : null,
                    player && entry.getEntityId() > 0 ? entry.getEntityId() : null,
                    player ? safeName(entry.getName()) : "NPC combatant",
                    player,
                    entry.getTotalInitiative(),
                    index == currentIndex));
        }
        InitiativeEntry currentEntry = projectedEntries.isEmpty()
                ? null : projectedEntries.get(currentIndex);
        String currentActor = currentEntry == null ? null
                : currentEntry.isPlayer() ? safeName(currentEntry.getName()) : "NPC combatant";
        return new InitiativeTrackerSnapshot(
                null,
                tracker.getId(),
                tracker.getGameId(),
                tracker.isActive(),
                Math.max(1, tracker.getRoundNumber()),
                currentIndex,
                windowStart,
                currentActor,
                currentEntry != null && currentEntry.isPlayer(),
                totalCombatants,
                combatants,
                tracker.getUpdatedAt());
    }

    private static String safeName(String value) {
        if (value == null || value.isBlank()) return "Unknown combatant";
        String cleaned = value.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        return cleaned.length() <= 100 ? cleaned : cleaned.substring(0, 99) + "…";
    }
}
