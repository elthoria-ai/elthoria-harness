package ai.elthoria.gameplay.initiative;

import java.util.List;
import java.util.Optional;

/** Domain-neutral loading port; scoped characters and encounters must never fall back to another campaign. */
public interface InitiativeRoster {
    record Combatant(ActorKey actor, String name, int initiativeBonus, int quantity) { }

    Optional<Combatant> character(Long gameId, long characterId);

    /**
     * Loads an encounter's combatants for a campaign. A null gameId selects only
     * legacy null-owned rows; a scoped request never falls back to a foreign
     * or legacy encounter — the host returns an empty list instead.
     */
    List<Combatant> encounter(Long gameId, long encounterId);
}
