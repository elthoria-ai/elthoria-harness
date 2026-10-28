package ai.elthoria.application.port;

import ai.elthoria.contracts.combat.InitiativeTrackerSnapshot;

import java.util.Optional;

/** Read-only boundary for campaign-owned initiative state used by Play and integrations. */
public interface InitiativeTrackerReadPort {

    Optional<InitiativeTrackerSnapshot> activeForGame(Long gameId);

    Optional<InitiativeTrackerSnapshot> findForGame(Long gameId, Long trackerId);
}
