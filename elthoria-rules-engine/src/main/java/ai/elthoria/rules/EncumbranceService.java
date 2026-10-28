package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Pathfinder 1e encumbrance system.
 * Tracks weight carried vs STR-based load thresholds.
 *
 * Light Load: No penalties
 * Medium Load: Max DEX +3, Check Penalty -3, Speed reduced (30->20, 20->15), Run x4
 * Heavy Load: Max DEX +1, Check Penalty -6, Speed reduced (30->20, 20->15), Run x3
 * Over Max: Cannot move
 *
 * Gated behind the encumbrance toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EncumbranceService {

    private final RuleToggleProvider ruleToggleProvider;

    public enum LoadCategory {
        LIGHT("Light Load", Integer.MAX_VALUE, 0, 0, 4),
        MEDIUM("Medium Load", 3, -3, 0, 4),   // Speed reduction handled separately
        HEAVY("Heavy Load", 1, -6, 0, 3),
        OVERLOADED("Overloaded", 0, -6, 0, 0);

        private final String name;
        private final int maxDex;
        private final int checkPenalty;
        private final int speedReduction; // handled by getReducedSpeed()
        private final int runMultiplier;

        LoadCategory(String name, int maxDex, int checkPenalty, int speedReduction, int runMultiplier) {
            this.name = name;
            this.maxDex = maxDex;
            this.checkPenalty = checkPenalty;
            this.speedReduction = speedReduction;
            this.runMultiplier = runMultiplier;
        }

        public String getDisplayName() { return name; }
        public int getMaxDex() { return maxDex; }
        public int getCheckPenalty() { return checkPenalty; }
        public int getRunMultiplier() { return runMultiplier; }
    }

    // PF1e carrying capacity table indexed by STR score (1-29)
    // Format: {light load max, medium load max, heavy load max}
    private static final int[][] CARRYING_CAPACITY = {
            // STR 0: cannot carry
            {0, 0, 0},
            // STR 1-10
            {3, 6, 10},        // 1
            {6, 13, 20},       // 2
            {10, 20, 30},      // 3
            {13, 26, 40},      // 4
            {16, 33, 50},      // 5
            {20, 40, 60},      // 6
            {23, 46, 70},      // 7
            {26, 53, 80},      // 8
            {30, 60, 90},      // 9
            {33, 66, 100},     // 10
            // STR 11-20
            {38, 76, 115},     // 11
            {43, 86, 130},     // 12
            {50, 100, 150},    // 13
            {58, 116, 175},    // 14
            {66, 133, 200},    // 15
            {76, 153, 230},    // 16
            {86, 173, 260},    // 17
            {100, 200, 300},   // 18
            {116, 233, 350},   // 19
            {133, 266, 400},   // 20
            // STR 21-29
            {153, 306, 460},   // 21
            {173, 346, 520},   // 22
            {200, 400, 600},   // 23
            {233, 466, 700},   // 24
            {266, 533, 800},   // 25
            {306, 613, 920},   // 26
            {346, 693, 1040},  // 27
            {400, 800, 1200},  // 28
            {466, 933, 1400}   // 29
    };

    /**
     * Get carrying capacity thresholds for a given STR score.
     */
    public CarryingCapacity getCarryingCapacity(int strengthScore) {
        if (strengthScore <= 0) {
            return new CarryingCapacity(0, 0, 0);
        }

        if (strengthScore > 29) {
            // STR 30-39 is x4 STR 20-29; each further decade is another x4.
            int[] base = CARRYING_CAPACITY[20 + strengthScore % 10];
            int lightLoad = base[0];
            int mediumLoad = base[1];
            int heavyLoad = base[2];
            int tens = (strengthScore - 20) / 10;
            try {
                // Checked int multiplication overflows within 12 steps, even for huge STR.
                for (int i = 0; i < tens; i++) {
                    lightLoad = Math.multiplyExact(lightLoad, 4);
                    mediumLoad = Math.multiplyExact(mediumLoad, 4);
                    heavyLoad = Math.multiplyExact(heavyLoad, 4);
                }
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "Carrying capacity for strengthScore " + strengthScore + " exceeds the supported int range",
                        exception);
            }
            return new CarryingCapacity(lightLoad, mediumLoad, heavyLoad);
        }

        int[] caps = CARRYING_CAPACITY[strengthScore];
        return new CarryingCapacity(caps[0], caps[1], caps[2]);
    }

    /**
     * Determine load category based on carried weight and STR.
     */
    public LoadCategory getLoadCategory(double carriedWeight, int strengthScore) {
        CarryingCapacity capacity = getCarryingCapacity(strengthScore);

        if (carriedWeight <= capacity.getLightLoad()) {
            return LoadCategory.LIGHT;
        } else if (carriedWeight <= capacity.getMediumLoad()) {
            return LoadCategory.MEDIUM;
        } else if (carriedWeight <= capacity.getHeavyLoad()) {
            return LoadCategory.HEAVY;
        } else {
            return LoadCategory.OVERLOADED;
        }
    }

    /**
     * Get full encumbrance effects for current load.
     */
    public EncumbranceResult calculateEncumbrance(double carriedWeight, int strengthScore, int baseSpeed) {
        CarryingCapacity capacity = getCarryingCapacity(strengthScore);
        LoadCategory load = getLoadCategory(carriedWeight, strengthScore);
        int adjustedSpeed = getReducedSpeed(baseSpeed, load);

        return EncumbranceResult.builder()
                .carriedWeight(carriedWeight)
                .lightLoadMax(capacity.getLightLoad())
                .mediumLoadMax(capacity.getMediumLoad())
                .heavyLoadMax(capacity.getHeavyLoad())
                .loadCategory(load)
                .maxDexBonus(load.getMaxDex())
                .armorCheckPenalty(load.getCheckPenalty())
                .adjustedSpeed(adjustedSpeed)
                .baseSpeed(baseSpeed)
                .runMultiplier(load.getRunMultiplier())
                .canMove(load != LoadCategory.OVERLOADED)
                .build();
    }

    /**
     * Ordinary movement speed under PF1e encumbrance, in feet.
     * Light loads preserve any positive five-foot base speed; overloaded loads
     * have no ordinary movement. This does not model the special full-round
     * action to stagger five feet while lifting up to twice the maximum load.
     * Medium/heavy loads use only the published 5-120 foot table, not extrapolation.
     *
     * @throws IllegalArgumentException if baseSpeed is not a positive multiple of
     *         five, or exceeds 120 for a medium/heavy load
     * @throws NullPointerException if load is null
     * @see <a href="https://legacy.aonprd.com/coreRulebook/additionalRules.html#armor-and-encumbrance-for-other-base-speeds">PF1e reduced speed table</a>
     */
    public int getReducedSpeed(int baseSpeed, LoadCategory load) {
        Objects.requireNonNull(load, "load");
        if (baseSpeed <= 0 || baseSpeed % 5 != 0) {
            throw new IllegalArgumentException("baseSpeed must be a positive multiple of five feet");
        }
        if (load == LoadCategory.LIGHT) return baseSpeed;
        if (load == LoadCategory.OVERLOADED) return 0;
        if (baseSpeed > 120) {
            throw new IllegalArgumentException("baseSpeed for a medium/heavy load must be within 5-120 feet");
        }

        // The published table is ceil(two-thirds of the five-foot squares).
        // The bound above keeps squares within 1-24, so arithmetic cannot overflow.
        int squares = baseSpeed / 5;
        return ((2 * squares + 2) / 3) * 5;
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isEncumbranceEnabled(gameId);
    }

    @Data
    public static class CarryingCapacity {
        private final int lightLoad;
        private final int mediumLoad;
        private final int heavyLoad;
    }

    @Data
    @Builder
    public static class EncumbranceResult {
        private double carriedWeight;
        private int lightLoadMax;
        private int mediumLoadMax;
        private int heavyLoadMax;
        private LoadCategory loadCategory;
        private int maxDexBonus;
        private int armorCheckPenalty;
        private int adjustedSpeed;
        private int baseSpeed;
        private int runMultiplier;
        private boolean canMove;
    }
}
