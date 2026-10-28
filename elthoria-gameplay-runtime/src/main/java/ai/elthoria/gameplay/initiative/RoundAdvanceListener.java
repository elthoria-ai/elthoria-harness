package ai.elthoria.gameplay.initiative;

import ai.elthoria.models.initiative.InitiativeTracker;

/** Called inside the host command boundary, once on a nonempty forward round wrap. */
@FunctionalInterface
public interface RoundAdvanceListener {
    RoundAdvanceListener NOOP = (tracker, previousRound) -> { };

    void onRoundAdvanced(InitiativeTracker tracker, int previousRound);
}
