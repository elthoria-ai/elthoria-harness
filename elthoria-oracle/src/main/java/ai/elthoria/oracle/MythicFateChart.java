package ai.elthoria.oracle;

import java.util.Locale;

/**
 * Mythic-GME-style fate chart: odds x chaos factor -> yes/no with exceptional bands
 * and doubles-triggered random events.
 *
 * <p>The chart is pure runtime logic. It has no Spring, persistence, transport, or
 * table-provider dependency, so hosts can embed the same ruling semantics in Play,
 * Studio, CLI, or another game engine.</p>
 */
public final class MythicFateChart {

    /** Yes-roll targets indexed by effective rank 0..10 (0 = beyond impossible). */
    private static final int[] LADDER = {0, 1, 5, 10, 25, 50, 75, 90, 95, 99, 100};

    public enum Odds {
        IMPOSSIBLE, NEARLY_IMPOSSIBLE, VERY_UNLIKELY, UNLIKELY, FIFTY_FIFTY,
        LIKELY, VERY_LIKELY, NEARLY_CERTAIN, CERTAIN;

        /** Rank into LADDER at chaos 5: IMPOSSIBLE -> 1 ... CERTAIN -> 9. */
        int rank() {
            return ordinal() + 1;
        }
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

    private MythicFateChart() {
    }

    /** Tolerant odds parsing ("50/50", "no way", "sure thing", "Very Likely", ...). */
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
        int roll = Math.max(1, Math.min(100, d100Roll));

        int effectiveRank = Math.max(0, Math.min(LADDER.length - 1, odds.rank() + (chaos - 5)));
        int yesTarget = LADDER[effectiveRank];
        int exceptionalYesAt = yesTarget / 5;
        // Rolls at or above this are exceptional no; never fires when yes is certain.
        int exceptionalNoFrom = yesTarget >= 100 ? 101 : 101 - Math.max(1, (100 - yesTarget) / 5);

        boolean yes = roll <= yesTarget;
        boolean exceptional = yes ? roll <= exceptionalYesAt : roll >= exceptionalNoFrom;
        String answer = (exceptional ? "EXCEPTIONAL_" : "") + (yes ? "YES" : "NO");

        boolean randomEvent = roll <= 99 && roll % 11 == 0 && (roll / 11) <= chaos;

        return new Result(odds, chaos, roll, yesTarget, exceptionalYesAt,
                exceptionalNoFrom, answer, yes, exceptional, randomEvent);
    }

    public static Result resolve(String odds, int chaosFactor, int d100Roll) {
        return resolve(parseOdds(odds), chaosFactor, d100Roll);
    }
}
