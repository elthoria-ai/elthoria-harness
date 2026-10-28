package ai.elthoria.rules;

import ai.elthoria.rules.EncumbranceService.EncumbranceResult;
import ai.elthoria.rules.EncumbranceService.LoadCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EncumbranceSpeedTest {

    // Independent transcription of PF1e's Armor and Encumbrance for Other Base Speeds.
    // https://legacy.aonprd.com/coreRulebook/additionalRules.html#armor-and-encumbrance-for-other-base-speeds
    // Format: {base speed in feet, reduced speed in feet}; no production formula used.
    private static final int[][] EXPECTED_TABLE = {
            {5, 5},
            {10, 10},
            {15, 10},
            {20, 15},
            {25, 20},
            {30, 20},
            {35, 25},
            {40, 30},
            {45, 30},
            {50, 35},
            {55, 40},
            {60, 40},
            {65, 45},
            {70, 50},
            {75, 50},
            {80, 55},
            {85, 60},
            {90, 60},
            {95, 65},
            {100, 70},
            {105, 70},
            {110, 75},
            {115, 80},
            {120, 80}
    };

    private final EncumbranceService service = new EncumbranceService((gameId, feature) -> false);

    @Test
    void matchesPublishedTableForEveryLoadCategory() {
        for (int[] row : EXPECTED_TABLE) {
            int baseSpeed = row[0];
            int reducedSpeed = row[1];
            assertAll("base speed " + baseSpeed,
                    () -> assertEquals(baseSpeed, service.getReducedSpeed(baseSpeed, LoadCategory.LIGHT), "light"),
                    () -> assertEquals(reducedSpeed, service.getReducedSpeed(baseSpeed, LoadCategory.MEDIUM), "medium"),
                    () -> assertEquals(reducedSpeed, service.getReducedSpeed(baseSpeed, LoadCategory.HEAVY), "heavy"),
                    () -> assertEquals(0, service.getReducedSpeed(baseSpeed, LoadCategory.OVERLOADED), "overloaded"));
        }
    }

    @Test
    void preservesLargeLightSpeedsAndStopsOverloadedMovementWithoutOverflow() {
        // The last value is the largest positive int divisible by five.
        int[] baseSpeeds = {125, 1_000, 1_073_741_825, 2_147_483_645};
        for (int baseSpeed : baseSpeeds) {
            assertAll("base speed " + baseSpeed,
                    () -> assertEquals(baseSpeed, service.getReducedSpeed(baseSpeed, LoadCategory.LIGHT)),
                    () -> assertEquals(0, service.getReducedSpeed(baseSpeed, LoadCategory.OVERLOADED)));
        }
    }

    @Test
    void rejectsInvalidBaseSpeedsForEveryLoadCategory() {
        int[] invalidSpeeds = {
                Integer.MIN_VALUE, -2_147_483_645, -10, -5, -1, 0,
                1, 4, 6, 119, 121, 124, 126, Integer.MAX_VALUE - 1, Integer.MAX_VALUE
        };
        for (LoadCategory load : LoadCategory.values()) {
            for (int baseSpeed : invalidSpeeds) {
                assertThrows(IllegalArgumentException.class,
                        () -> service.getReducedSpeed(baseSpeed, load), load + " at " + baseSpeed);
            }
        }
    }

    @Test
    void rejectsNullLoadInsteadOfTreatingItAsAnEncumberedCategory() {
        int[] baseSpeeds = {5, 30, 120, 125, 2_147_483_645};
        for (int baseSpeed : baseSpeeds) {
            assertThrows(NullPointerException.class,
                    () -> service.getReducedSpeed(baseSpeed, null), "base speed " + baseSpeed);
        }
    }

    @Test
    void rejectsSpeedsBeyondPublishedTableForMediumAndHeavyLoads() {
        int[] unsupportedSpeeds = {125, 1_000, 1_073_741_825, 2_147_483_645};
        for (LoadCategory load : new LoadCategory[]{LoadCategory.MEDIUM, LoadCategory.HEAVY}) {
            for (int baseSpeed : unsupportedSpeeds) {
                assertThrows(IllegalArgumentException.class,
                        () -> service.getReducedSpeed(baseSpeed, load), load + " at " + baseSpeed);
            }
        }
    }

    @Test
    void calculateEncumbrancePreservesRecordedWeightAndBaseSpeedAcrossLoadBoundaries() {
        int[][] speeds = {{30, 20}, {40, 30}, {60, 40}};
        for (int[] row : speeds) {
            int baseSpeed = row[0];
            int reducedSpeed = row[1];
            // STR 10: light <= 33 lb, medium <= 66 lb, heavy <= 100 lb.
            assertEncumbrance(33.0, baseSpeed, LoadCategory.LIGHT, baseSpeed);
            assertEncumbrance(34.0, baseSpeed, LoadCategory.MEDIUM, reducedSpeed);
            assertEncumbrance(66.0, baseSpeed, LoadCategory.MEDIUM, reducedSpeed);
            assertEncumbrance(67.0, baseSpeed, LoadCategory.HEAVY, reducedSpeed);
            assertEncumbrance(100.0, baseSpeed, LoadCategory.HEAVY, reducedSpeed);
            assertEncumbrance(101.0, baseSpeed, LoadCategory.OVERLOADED, 0);
        }
    }

    @Test
    void calculateEncumbranceHonorsBaseSpeedValidationAndCategoryBounds() {
        for (double weight : new double[]{33.0, 50.0, 80.0, 101.0}) {
            for (int baseSpeed : new int[]{-5, 0, 31, Integer.MAX_VALUE}) {
                assertThrows(IllegalArgumentException.class,
                        () -> service.calculateEncumbrance(weight, 10, baseSpeed),
                        "weight " + weight + ", base speed " + baseSpeed);
            }
        }
        for (int baseSpeed : new int[]{125, 2_147_483_645}) {
            assertEncumbrance(33.0, baseSpeed, LoadCategory.LIGHT, baseSpeed);
            assertEncumbrance(101.0, baseSpeed, LoadCategory.OVERLOADED, 0);
            for (double weight : new double[]{50.0, 80.0}) {
                assertThrows(IllegalArgumentException.class,
                        () -> service.calculateEncumbrance(weight, 10, baseSpeed),
                        "weight " + weight + ", base speed " + baseSpeed);
            }
        }
    }

    @Test
    void doesNotMutateLoadMetadataOrRecordedResults() {
        EncumbranceResult recorded = service.calculateEncumbrance(50.0, 10, 40);
        EncumbranceResult expected = EncumbranceResult.builder()
                .carriedWeight(50.0)
                .lightLoadMax(33)
                .mediumLoadMax(66)
                .heavyLoadMax(100)
                .loadCategory(LoadCategory.MEDIUM)
                .maxDexBonus(3)
                .armorCheckPenalty(-3)
                .adjustedSpeed(30)
                .baseSpeed(40)
                .runMultiplier(4)
                .canMove(true)
                .build();
        assertEquals(expected, recorded);
        assertEquals(30, service.getReducedSpeed(recorded.getBaseSpeed(), recorded.getLoadCategory()));

        for (LoadCategory load : LoadCategory.values()) {
            String displayName = load.getDisplayName();
            int maxDex = load.getMaxDex();
            int checkPenalty = load.getCheckPenalty();
            int runMultiplier = load.getRunMultiplier();
            service.getReducedSpeed(120, load);
            assertAll("unchanged " + load,
                    () -> assertEquals(displayName, load.getDisplayName()),
                    () -> assertEquals(maxDex, load.getMaxDex()),
                    () -> assertEquals(checkPenalty, load.getCheckPenalty()),
                    () -> assertEquals(runMultiplier, load.getRunMultiplier()));
        }
        assertEncumbrance(80.0, 60, LoadCategory.HEAVY, 40);
        assertThrows(IllegalArgumentException.class, () -> service.getReducedSpeed(125, LoadCategory.MEDIUM));
        assertEquals(expected, recorded, "later valid and rejected calls must not rewrite earlier recorded inputs/results");
    }

    private void assertEncumbrance(double weight, int baseSpeed, LoadCategory expectedLoad, int expectedSpeed) {
        EncumbranceResult result = service.calculateEncumbrance(weight, 10, baseSpeed);
        assertAll("STR 10, weight " + weight + ", base speed " + baseSpeed,
                () -> assertEquals(weight, result.getCarriedWeight()),
                () -> assertEquals(baseSpeed, result.getBaseSpeed()),
                () -> assertEquals(expectedLoad, result.getLoadCategory()),
                () -> assertEquals(expectedSpeed, result.getAdjustedSpeed()),
                () -> assertEquals(expectedLoad != LoadCategory.OVERLOADED, result.isCanMove()));
    }
}
