package ai.elthoria.worldsim.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Deterministic per-roll RNG, an exact port of the otome sim's seeded-rng.ts + rng.ts.
 *
 * Every roll is a pure function of the composite key
 * {@code seed:configVersion:week.N:moduleName:entityId:rollId}:
 * the key is hashed with xmur3 (init {@code 1779033703 ^ length}; per char
 * {@code imul(hash ^ c, 3432918353)} then rotate-left 13; one finalizer pass),
 * and the resulting 32-bit seed drives exactly one mulberry32 step.
 *
 * Java {@code int} multiplication has the same low-32-bit wrapping semantics as
 * JS {@code Math.imul}, and {@code >>>} matches JS unsigned shift, so outputs are
 * bit-identical to the TypeScript implementation for ASCII/BMP keys.
 *
 * NEVER use String.hashCode, HashMap iteration order, or java.util.Random in any
 * code path that feeds simulation state.
 */
public final class SimRng {

    private static final int XMUR3_INIT = 1779033703;
    private static final int XMUR3_MUL = (int) 3432918353L;
    private static final int FIN_MUL_1 = (int) 2246822507L;
    private static final int FIN_MUL_2 = (int) 3266489909L;
    private static final int MULBERRY_INC = 0x6d2b79f5;

    private final String seed;
    private final String configVersion;
    private final int week;

    public SimRng(String seed, String configVersion, int week) {
        this.seed = seed;
        this.configVersion = configVersion;
        this.week = week;
    }

    /** Uniform double in [0,1) for the given roll key. */
    public double rollFloat(String moduleName, String entityId, String rollId) {
        String fullSeed = seed + ":" + configVersion + ":week." + week + ":"
                + moduleName + ":" + entityId + ":" + rollId;
        return mulberry32Once(xmur3(fullSeed));
    }

    /** Uniform int in [min,max] inclusive. */
    public int rollIntInclusive(String moduleName, String entityId, String rollId, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("Invalid sim integer roll range: " + min + ".." + max);
        }
        double raw = rollFloat(moduleName, entityId, rollId);
        return min + (int) Math.floor(raw * (max - min + 1));
    }

    /**
     * Weighted pick over positive-weight entries, keys sorted by natural String order
     * (equivalent to the TS localeCompare sort for ASCII keys).
     */
    public String pickWeighted(String moduleName, String entityId, String rollId, Map<String, Double> weights) {
        TreeMap<String, Double> sorted = new TreeMap<>();
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                sorted.put(entry.getKey(), entry.getValue());
            }
        }
        double total = sorted.values().stream().mapToDouble(Double::doubleValue).sum();
        if (sorted.isEmpty() || total <= 0) {
            throw new IllegalStateException("Sim weighted roll " + rollId + " has no positive outcomes.");
        }
        double cursor = rollFloat(moduleName, entityId, rollId) * total;
        String last = null;
        for (Map.Entry<String, Double> entry : sorted.entrySet()) {
            cursor -= entry.getValue();
            last = entry.getKey();
            if (cursor < 0) {
                return entry.getKey();
            }
        }
        return last;
    }

    /** Deterministically pick one element of a non-empty list. */
    public <T> T pickOne(String moduleName, String entityId, String rollId, List<T> values) {
        if (values.isEmpty()) {
            throw new IllegalStateException("Cannot pick from an empty list for roll " + rollId);
        }
        return values.get(rollIntInclusive(moduleName, entityId, rollId, 0, values.size() - 1));
    }

    /** Deterministically shuffle a list copy (Fisher-Yates with per-index rolls). */
    public <T> List<T> shuffled(String moduleName, String entityId, String rollId, List<T> values) {
        List<T> copy = new ArrayList<>(values);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = rollIntInclusive(moduleName, entityId, rollId + ".swap." + i, 0, i);
            T tmp = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, tmp);
        }
        return copy;
    }

    public int week() {
        return week;
    }

    // ------------------------------------------------------------------

    /** xmur3 hash with one finalizer pass, returning the 32-bit seed number. */
    public static int xmur3(String input) {
        int hash = XMUR3_INIT ^ input.length();
        for (int i = 0; i < input.length(); i++) {
            hash = (hash ^ input.charAt(i)) * XMUR3_MUL;
            hash = Integer.rotateLeft(hash, 13);
        }
        hash = (hash ^ (hash >>> 16)) * FIN_MUL_1;
        hash = (hash ^ (hash >>> 13)) * FIN_MUL_2;
        hash ^= hash >>> 16;
        return hash;
    }

    /** One mulberry32 step from a 32-bit seed, returning a double in [0,1). */
    static double mulberry32Once(int seedNumber) {
        int state = seedNumber + MULBERRY_INC;
        int t = state;
        t = (t ^ (t >>> 15)) * (t | 1);
        t ^= t + ((t ^ (t >>> 7)) * (t | 61));
        long unsigned = (t ^ (t >>> 14)) & 0xFFFFFFFFL;
        return unsigned / 4294967296.0;
    }
}
