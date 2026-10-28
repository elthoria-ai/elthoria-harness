package ai.elthoria.rules;

import ai.elthoria.rules.EncumbranceService.CarryingCapacity;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncumbranceCapacityTest {

    // Independent PF1e light/medium/heavy thresholds for STR 1-29, in pounds.
    private static final int[][] EXPECTED_TABLE = {
            {3, 6, 10},
            {6, 13, 20},
            {10, 20, 30},
            {13, 26, 40},
            {16, 33, 50},
            {20, 40, 60},
            {23, 46, 70},
            {26, 53, 80},
            {30, 60, 90},
            {33, 66, 100},
            {38, 76, 115},
            {43, 86, 130},
            {50, 100, 150},
            {58, 116, 175},
            {66, 133, 200},
            {76, 153, 230},
            {86, 173, 260},
            {100, 200, 300},
            {116, 233, 350},
            {133, 266, 400},
            {153, 306, 460},
            {173, 346, 520},
            {200, 400, 600},
            {233, 466, 700},
            {266, 533, 800},
            {306, 613, 920},
            {346, 693, 1040},
            {400, 800, 1200},
            {466, 933, 1400}
    };

    private final EncumbranceService service = new EncumbranceService((gameId, feature) -> false);

    @Test
    void preservesEveryThresholdForStrengthOneThroughTwentyNine() {
        for (int i = 0; i < EXPECTED_TABLE.length; i++) {
            int[] expected = EXPECTED_TABLE[i];
            assertCapacity(i + 1, expected[0], expected[1], expected[2]);
        }
    }

    @Test
    void preservesZeroCapacityForNonPositiveStrength() {
        assertCapacity(0, 0, 0, 0);
        assertCapacity(-1, 0, 0, 0);
        assertCapacity(Integer.MIN_VALUE, 0, 0, 0);
    }

    @Test
    void strengthThirtyAndLaterDecadeEndpointsUseTheTwentyThroughTwentyNineBase() {
        assertCapacity(30, 532, 1064, 1600);
        assertCapacity(39, 1864, 3732, 5600);
        assertCapacity(40, 2128, 4256, 6400);
        assertCapacity(49, 7456, 14928, 22400);
        assertCapacity(50, 8512, 17024, 25600);
        assertCapacity(59, 29824, 59712, 89600);
        assertCapacity(60, 34048, 68096, 102400);
        assertCapacity(69, 119296, 238848, 358400);
    }

    @Test
    void eachAdditionalTenStrengthMultipliesAllThreeThresholdsByFour() {
        int[] decadeMultipliers = {4, 16, 64, 256};
        for (int decade = 0; decade < decadeMultipliers.length; decade++) {
            for (int ending = 0; ending < 10; ending++) {
                int[] base = EXPECTED_TABLE[19 + ending];
                int multiplier = decadeMultipliers[decade];
                assertCapacity(30 + decade * 10 + ending,
                        base[0] * multiplier, base[1] * multiplier, base[2] * multiplier);
            }
        }
    }

    @Test
    void largeRepresentableCapacitiesDoNotOverflowPrematurely() {
        assertCapacity(129, 488_636_416, 978_321_408, 1_468_006_400);
        assertCapacity(130, 557_842_432, 1_115_684_864, 1_677_721_600);
        assertCapacity(131, 641_728_512, 1_283_457_024, 1_929_379_840);
    }

    @Test
    void overflowingCapacitiesAreRejectedRatherThanWrapped() {
        assertCapacityOverflow(132);
        assertCapacityOverflow(139);
        assertCapacityOverflow(140);
    }

    @Test
    void hugeStrengthScoresFailWithBoundedRuntime() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertCapacityOverflow(1_000_000);
            assertCapacityOverflow(Integer.MAX_VALUE);
        });
    }

    private void assertCapacity(int strength, int light, int medium, int heavy) {
        CarryingCapacity capacity = service.getCarryingCapacity(strength);
        assertAll("STR " + strength,
                () -> assertEquals(light, capacity.getLightLoad(), "light load"),
                () -> assertEquals(medium, capacity.getMediumLoad(), "medium load"),
                () -> assertEquals(heavy, capacity.getHeavyLoad(), "heavy load"),
                () -> assertTrue(capacity.getLightLoad() <= capacity.getMediumLoad()),
                () -> assertTrue(capacity.getMediumLoad() <= capacity.getHeavyLoad()));
    }

    private void assertCapacityOverflow(int strength) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.getCarryingCapacity(strength));
        assertTrue(exception.getMessage().contains("strengthScore " + strength));
        assertTrue(exception.getCause() instanceof ArithmeticException);
    }
}
