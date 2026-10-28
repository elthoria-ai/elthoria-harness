package ai.elthoria.worldsim.oracle;

import java.util.Locale;

/**
 * Provider-neutral percentile policy for yes/no questions with odds, exceptional bands,
 * and a deterministic event signal.
 *
 * <p>This is intentionally generic rather than a compatibility implementation of any named
 * game system. Odds interpolate evenly from 0 to 100 percent, chaos shifts the target by five
 * percentage points per step away from 5, exceptional results use the outer ten percent of the
 * selected yes/no ranges, and event signals mark multiples of ten when chaos is at least 5.</p>
 *
 * <p>The chart is pure runtime logic. Hosts provide the roll and decide how to source or narrate
 * any resulting table entries.</p>
 */
public final class FateChart {

    private static final int PERCENTILE_MAX = 100;
    private static final int ODDS_CENTER = 5;
    private static final int CHAOS_SHIFT = 5;

    public enum Odds {
        IMPOSSIBLE, NEARLY_IMPOSSIBLE, VERY_UNLIKELY, UNLIKELY, FIFTY_FIFTY,
        LIKELY, VERY_LIKELY, NEARLY_CERTAIN, CERTAIN;
    }

    public record Result(
            Odds odds,
            int chaosFactor,
            int roll,
            int yesTarget,
            int exceptionalYesAt,
            int exceptionalNoFrom,
            String answer,
            boolean yes,
            boolean exceptional,
            boolean randomEvent
    ) {
    }

    private FateChart() {
    }

    /** Tolerant odds parsing for UI and API clients. */
    public static Odds parseOdds(String raw) {
        String normalized = raw == null ? ""
                : raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        return switch (normalized) {
            case "impossible" -> Odds.IMPOSSIBLE;
            case "nearly impossible", "no way" -> Odds.NEARLY_IMPOSSIBLE;
            case "very unlikely" -> Odds.VERY_UNLIKELY;
            case "unlikely" -> Odds.UNLIKELY;
            case "50 50", "5050", "fifty fifty", "even", "even odds" -> Odds.FIFTY_FIFTY;
            case "likely", "somewhat likely" -> Odds.LIKELY;
            case "very likely" -> Odds.VERY_LIKELY;
            case "nearly certain", "near sure thing", "sure thing" -> Odds.NEARLY_CERTAIN;
            case "certain", "has to be" -> Odds.CERTAIN;
            default -> throw new IllegalArgumentException(
                    "Unknown odds '" + raw + "'. Use one of: Impossible, Nearly Impossible, "
                            + "Very Unlikely, Unlikely, 50/50, Likely, Very Likely, "
                            + "Nearly Certain, Certain.");
        };
    }

    /** Resolve a fate question for a d100 roll (1..100) against odds and chaos (1..9). */
    public static Result resolve(Odds odds, int chaosFactor, int d100Roll) {
        if (odds == null) {
            throw new IllegalArgumentException("Odds are required.");
        }
        int chaos = Math.max(1, Math.min(9, chaosFactor));
        int roll = Math.max(1, Math.min(PERCENTILE_MAX, d100Roll));

        int baseTarget = odds.ordinal() * PERCENTILE_MAX / (Odds.values().length - 1);
        int yesTarget = clamp(baseTarget + (chaos - ODDS_CENTER) * CHAOS_SHIFT);
        int exceptionalYesAt = yesTarget == 0 ? 0 : Math.max(1, yesTarget / 10);
        int exceptionalNoFrom = yesTarget >= PERCENTILE_MAX
                ? PERCENTILE_MAX + 1
                : PERCENTILE_MAX - Math.max(1, (PERCENTILE_MAX - yesTarget) / 10) + 1;

        boolean yes = roll <= yesTarget;
        boolean exceptional = yes ? roll <= exceptionalYesAt : roll >= exceptionalNoFrom;
        String answer = (exceptional ? "EXCEPTIONAL_" : "") + (yes ? "YES" : "NO");
        boolean randomEvent = chaos >= ODDS_CENTER && roll % 10 == 0;

        return new Result(odds, chaos, roll, yesTarget, exceptionalYesAt,
                exceptionalNoFrom, answer, yes, exceptional, randomEvent);
    }

    public static Result resolve(String odds, int chaosFactor, int d100Roll) {
        return resolve(parseOdds(odds), chaosFactor, d100Roll);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(PERCENTILE_MAX, value));
    }
}
