package ai.elthoria.worldsim.engine;

import java.util.Collection;

/** Shared math helpers, ported from the otome sim's core/math.ts semantics. */
public final class SimMath {

    private SimMath() {
    }

    /**
     * Share of a signal that survives {@code hops} hops, when each hop keeps
     * {@code decayPerHop} of whatever reached the node before it. Hop 0 is the
     * source itself and always keeps full strength.
     */
    public static double hopDecayFactor(double decayPerHop, int hops) {
        if (hops <= 0) {
            return 1.0;
        }
        return Math.pow(clamp(decayPerHop, 0.0, 1.0), hops);
    }

    /**
     * Worst-case reach of a decaying signal: the last hop at which something starting
     * at full strength is still worth {@code floor}. Use this in place of a fixed depth —
     * a walk that starts fainter dies sooner on its own strength, so the two together
     * let loud signals travel further than quiet ones without any hardcoded limit.
     *
     * <p>{@code nodeCount} is how many distinct nodes the walked graph has. It is not a
     * tuning knob and normally does nothing: for any decay below 1.0 the floor ends the
     * walk long first. It exists because a lossless decay of 1.0 never falls under any
     * floor, and the only honest ceiling on a walk that loses nothing is that it cannot
     * visit more places than exist.
     */
    public static int hopBudget(double decayPerHop, double floor, int nodeCount) {
        int structural = Math.max(1, nodeCount);
        double decay = clamp(decayPerHop, 0.0, 1.0);
        double stop = clamp(floor, 1e-9, 1.0);
        if (decay <= 0.0) {
            return 1;
        }
        if (decay >= 1.0) {
            return structural;
        }
        int hops = (int) Math.floor(Math.log(stop) / Math.log(decay));
        return Math.max(1, Math.min(structural, hops));
    }

    public static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Move current toward target with asymmetric per-week speed limits.
     * maxUp bounds increases, maxDown bounds decreases.
     */
    public static double moveUnitToward(double current, double target, double maxUp, double maxDown) {
        double delta = clamp(target - current, -maxDown, maxUp);
        return clamp01(current + delta);
    }

    public static double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }

    public static double average(Collection<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0.0;
        }
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    /** True when a rising value crossed the threshold this update. */
    public static boolean crossed(double oldValue, double newValue, double threshold) {
        return oldValue < threshold && newValue >= threshold;
    }

    /** Linear interpolation. */
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * clamp01(t);
    }
}
