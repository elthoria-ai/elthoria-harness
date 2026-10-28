package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Pathfinder 1e size modifier calculator.
 * Auto-applies size modifiers to attack, AC, CMB/CMD, Stealth, and Fly.
 *
 * Size Category  | Attack/AC | CMB/CMD | Stealth | Fly
 * Fine           | +8        | -8      | +16     | +8
 * Diminutive     | +4        | -4      | +12     | +6
 * Tiny           | +2        | -2      | +8      | +4
 * Small          | +1        | -1      | +4      | +2
 * Medium         | +0        | +0      | +0      | +0
 * Large          | -1        | +1      | -4      | -2
 * Huge           | -2        | +2      | -8      | -4
 * Gargantuan     | -4        | +4      | -12     | -6
 * Colossal       | -8        | +8      | -16     | -8
 *
 * Note: CMB/CMD size modifier is the INVERSE of attack/AC modifier.
 * Natural reach: Tall creatures (Large+) have 10+ ft reach.
 * Space: Large=10ft, Huge=15ft, Gargantuan=20ft, Colossal=30ft
 *
 * Gated behind the sizeModifiers toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SizeModifierService {

    private final RuleToggleProvider ruleToggleProvider;

    public enum SizeCategory {
        FINE("Fine", +8, -8, +16, +8, 0.5, 0),
        DIMINUTIVE("Diminutive", +4, -4, +12, +6, 1, 0),
        TINY("Tiny", +2, -2, +8, +4, 2.5, 0),
        SMALL("Small", +1, -1, +4, +2, 5, 5),
        MEDIUM("Medium", 0, 0, 0, 0, 5, 5),
        LARGE_TALL("Large (tall)", -1, +1, -4, -2, 10, 10),
        LARGE_LONG("Large (long)", -1, +1, -4, -2, 10, 5),
        HUGE_TALL("Huge (tall)", -2, +2, -8, -4, 15, 15),
        HUGE_LONG("Huge (long)", -2, +2, -8, -4, 15, 10),
        GARGANTUAN_TALL("Gargantuan (tall)", -4, +4, -12, -6, 20, 20),
        GARGANTUAN_LONG("Gargantuan (long)", -4, +4, -12, -6, 20, 15),
        COLOSSAL_TALL("Colossal (tall)", -8, +8, -16, -8, 30, 30),
        COLOSSAL_LONG("Colossal (long)", -8, +8, -16, -8, 30, 20);

        private final String name;
        private final int attackACModifier;
        private final int cmbCmdModifier;
        private final int stealthModifier;
        private final int flyModifier;
        private final double spaceFeet;
        private final int reachFeet;

        SizeCategory(String name, int attackAC, int cmbCmd, int stealth, int fly, double space, int reach) {
            this.name = name;
            this.attackACModifier = attackAC;
            this.cmbCmdModifier = cmbCmd;
            this.stealthModifier = stealth;
            this.flyModifier = fly;
            this.spaceFeet = space;
            this.reachFeet = reach;
        }

        public String getDisplayName() { return name; }
        public int getAttackACModifier() { return attackACModifier; }
        public int getCmbCmdModifier() { return cmbCmdModifier; }
        public int getStealthModifier() { return stealthModifier; }
        public int getFlyModifier() { return flyModifier; }
        public double getSpaceFeet() { return spaceFeet; }
        public int getReachFeet() { return reachFeet; }
    }

    // Mapping from common size strings to categories
    private static final Map<String, SizeCategory> SIZE_MAP = new HashMap<>();
    static {
        SIZE_MAP.put("fine", SizeCategory.FINE);
        SIZE_MAP.put("diminutive", SizeCategory.DIMINUTIVE);
        SIZE_MAP.put("tiny", SizeCategory.TINY);
        SIZE_MAP.put("small", SizeCategory.SMALL);
        SIZE_MAP.put("medium", SizeCategory.MEDIUM);
        SIZE_MAP.put("large", SizeCategory.LARGE_TALL);
        SIZE_MAP.put("large (tall)", SizeCategory.LARGE_TALL);
        SIZE_MAP.put("large (long)", SizeCategory.LARGE_LONG);
        SIZE_MAP.put("huge", SizeCategory.HUGE_TALL);
        SIZE_MAP.put("huge (tall)", SizeCategory.HUGE_TALL);
        SIZE_MAP.put("huge (long)", SizeCategory.HUGE_LONG);
        SIZE_MAP.put("gargantuan", SizeCategory.GARGANTUAN_TALL);
        SIZE_MAP.put("gargantuan (tall)", SizeCategory.GARGANTUAN_TALL);
        SIZE_MAP.put("gargantuan (long)", SizeCategory.GARGANTUAN_LONG);
        SIZE_MAP.put("colossal", SizeCategory.COLOSSAL_TALL);
        SIZE_MAP.put("colossal (tall)", SizeCategory.COLOSSAL_TALL);
        SIZE_MAP.put("colossal (long)", SizeCategory.COLOSSAL_LONG);
    }

    /**
     * Parse a size string to a SizeCategory.
     */
    public SizeCategory parseSize(String sizeString) {
        if (sizeString == null || sizeString.trim().isEmpty()) {
            return SizeCategory.MEDIUM;
        }
        SizeCategory category = SIZE_MAP.get(sizeString.toLowerCase().trim());
        return category != null ? category : SizeCategory.MEDIUM;
    }

    /**
     * Get all size modifiers for a given size.
     */
    public SizeModifiers getModifiers(String sizeString) {
        SizeCategory size = parseSize(sizeString);
        return SizeModifiers.builder()
                .sizeCategory(size)
                .attackBonus(size.getAttackACModifier())
                .acBonus(size.getAttackACModifier())
                .cmbModifier(size.getCmbCmdModifier())
                .cmdModifier(size.getCmbCmdModifier())
                .stealthModifier(size.getStealthModifier())
                .flyModifier(size.getFlyModifier())
                .spaceFeet(size.getSpaceFeet())
                .reachFeet(size.getReachFeet())
                .build();
    }

    /**
     * Get size modifier for a specific stat.
     */
    public int getAttackModifier(String sizeString) {
        return parseSize(sizeString).getAttackACModifier();
    }

    public int getACModifier(String sizeString) {
        return parseSize(sizeString).getAttackACModifier();
    }

    public int getCMBModifier(String sizeString) {
        return parseSize(sizeString).getCmbCmdModifier();
    }

    public int getCMDModifier(String sizeString) {
        return parseSize(sizeString).getCmbCmdModifier();
    }

    public int getStealthModifier(String sizeString) {
        return parseSize(sizeString).getStealthModifier();
    }

    public int getFlyModifier(String sizeString) {
        return parseSize(sizeString).getFlyModifier();
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isSizeModifiersEnabled(gameId);
    }

    @Data
    @Builder
    public static class SizeModifiers {
        private SizeCategory sizeCategory;
        private int attackBonus;
        private int acBonus;
        private int cmbModifier;
        private int cmdModifier;
        private int stealthModifier;
        private int flyModifier;
        private double spaceFeet;
        private int reachFeet;
    }
}
