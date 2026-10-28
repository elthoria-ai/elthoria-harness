package ai.elthoria.worldsim.realization;

/**
 * Centralized threshold mapper: numeric [0,1] → band string.
 * Single source of truth for all band conversions in the dialogue realization pipeline.
 */
public final class BandPolicy {

    private BandPolicy() {}

    // ---- Lowercase magnitude/relationship bands ----

    /** Maps a [0,1] value to a lowercase band string: trace/low/moderate/high/critical. */
    public static String toBand(double value) {
        if (value < 0.15) return "trace";
        if (value < 0.35) return "low";
        if (value < 0.60) return "moderate";
        if (value < 0.80) return "high";
        return "critical";
    }

    // ---- Capitalized intensity bands (for CausalFrame.intensity) ----

    /** Maps a [0,1] value to a capitalized intensity band: Trace/Low/Moderate/High/Critical. */
    public static String toIntensityBand(double value) {
        if (value < 0.15) return "Trace";
        if (value < 0.35) return "Low";
        if (value < 0.60) return "Moderate";
        if (value < 0.80) return "High";
        return "Critical";
    }

    // ---- Information quality (from rumor belief certainty) ----

    /**
     * Maps a rumor belief certainty [0,1] to an informationQuality string
     * compatible with the quip template vocabulary.
     */
    public static String toInfoQuality(double certainty) {
        if (certainty < 0.15) return "Uncertain";
        if (certainty < 0.35) return "Rumored";
        if (certainty < 0.60) return "Rumored";
        if (certainty < 0.80) return "Known";
        return "Known";
    }

    /** Average of two values, safe for optional second operand (pass NaN to skip). */
    public static double safeAvg(double a, double b) {
        if (Double.isNaN(a)) return Double.isNaN(b) ? 0.5 : b;
        if (Double.isNaN(b)) return a;
        return (a + b) / 2.0;
    }
}
