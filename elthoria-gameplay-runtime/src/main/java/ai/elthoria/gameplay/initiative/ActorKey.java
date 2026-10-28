package ai.elthoria.gameplay.initiative;

import ai.elthoria.models.initiative.InitiativeEntry;

/** Characters, global NPC templates and encounter instances have distinct identities. */
public record ActorKey(boolean player, long entityId, Long encounterEntryId) {
    public ActorKey(boolean player, long entityId) {
        this(player, entityId, null);
    }

    public ActorKey {
        if (encounterEntryId != null && (player || encounterEntryId <= 0)) {
            throw new IllegalArgumentException("Encounter entry identity requires a positive NPC entry ID");
        }
    }

    public static ActorKey of(InitiativeEntry entry) {
        return new ActorKey(entry.isPlayer(), entry.getEntityId(), entry.getEncounterEntryId());
    }
}
