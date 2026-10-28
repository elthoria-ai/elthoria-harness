package ai.elthoria.contracts.combat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Bounded player-safe projection of one campaign-owned initiative tracker.
 * Raw encounter data and combatant statistics deliberately stay outside this contract.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InitiativeTrackerSnapshot(
        String schemaVersion,
        Long trackerId,
        Long gameId,
        boolean active,
        int round,
        int currentTurnIndex,
        int combatantOffset,
        String currentActor,
        boolean currentActorPlayer,
        int totalCombatants,
        List<Combatant> combatants,
        LocalDateTime updatedAt
) {
    public static final String SCHEMA_VERSION = "elthoria.initiative-tracker.v1";
    public static final int MAX_COMBATANTS = 64;

    public InitiativeTrackerSnapshot {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        combatants = combatants == null ? List.of() : combatants.stream()
                .filter(java.util.Objects::nonNull)
                .limit(MAX_COMBATANTS)
                .toList();
        currentTurnIndex = combatants.isEmpty() ? 0
                : Math.max(0, Math.min(currentTurnIndex, combatants.size() - 1));
        combatantOffset = Math.max(0, combatantOffset);
        totalCombatants = Math.max(totalCombatants, combatants.size());
    }

    public record Combatant(
            Long entryId,
            Long entityId,
            String name,
            boolean player,
            int initiative,
            boolean currentTurn
    ) {
    }
}
