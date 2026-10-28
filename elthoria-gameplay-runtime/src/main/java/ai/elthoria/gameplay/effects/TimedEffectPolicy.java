package ai.elthoria.gameplay.effects;

/** Pure countdown policy for an applied effect, not its shared template. */
public final class TimedEffectPolicy {
    private TimedEffectPolicy() {}

    public record Tick(Integer remainingRounds, boolean expired) {}

    /** Null is permanent/legacy. Zero remains expired; negative counters are invalid. */
    public static Tick completeRound(Integer remainingRounds) {
        if (remainingRounds == null) return new Tick(null, false);
        if (remainingRounds < 0) throw new IllegalArgumentException("remainingRounds must be non-negative");
        int next = Math.max(0, remainingRounds - 1);
        return new Tick(next, next == 0);
    }
}
