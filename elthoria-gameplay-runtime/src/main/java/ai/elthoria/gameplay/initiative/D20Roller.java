package ai.elthoria.gameplay.initiative;

/** Supplies one replayable d20 result in [1,20]; the runtime validates every result. */
@FunctionalInterface
public interface D20Roller {
    int roll();
}
