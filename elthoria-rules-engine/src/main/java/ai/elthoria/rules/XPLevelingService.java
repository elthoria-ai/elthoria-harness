package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Pathfinder 1e experience point tables and leveling service.
 * Supports all three advancement tracks: Slow, Medium, and Fast.
 *
 * Gated behind the xpLeveling toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class XPLevelingService {

    private final RuleToggleProvider ruleToggleProvider;

    public enum AdvancementTrack {
        SLOW("Slow", "For longer campaigns with more gradual advancement"),
        MEDIUM("Medium", "Standard advancement rate"),
        FAST("Fast", "For shorter campaigns with rapid advancement");

        private final String name;
        private final String description;

        AdvancementTrack(String name, String description) {
            this.name = name;
            this.description = description;
        }

        public String getDisplayName() { return name; }
        public String getDescription() { return description; }
    }

    // XP needed to reach each level (index = level, value = total XP needed)
    // PF1e Core Rulebook Table 3-1
    private static final int[] SLOW_XP = {
            0,          // Level 1
            3000,       // Level 2
            7500,       // Level 3
            14000,      // Level 4
            23000,      // Level 5
            35000,      // Level 6
            53000,      // Level 7
            77000,      // Level 8
            115000,     // Level 9
            160000,     // Level 10
            235000,     // Level 11
            330000,     // Level 12
            475000,     // Level 13
            665000,     // Level 14
            955000,     // Level 15
            1350000,    // Level 16
            1900000,    // Level 17
            2700000,    // Level 18
            3850000,    // Level 19
            5350000     // Level 20
    };

    private static final int[] MEDIUM_XP = {
            0,          // Level 1
            2000,       // Level 2
            5000,       // Level 3
            9000,       // Level 4
            15000,      // Level 5
            23000,      // Level 6
            35000,      // Level 7
            51000,      // Level 8
            75000,      // Level 9
            105000,     // Level 10
            155000,     // Level 11
            220000,     // Level 12
            315000,     // Level 13
            445000,     // Level 14
            635000,     // Level 15
            890000,     // Level 16
            1300000,    // Level 17
            1800000,    // Level 18
            2550000,    // Level 19
            3600000     // Level 20
    };

    private static final int[] FAST_XP = {
            0,          // Level 1
            1300,       // Level 2
            3300,       // Level 3
            6000,       // Level 4
            10000,      // Level 5
            15000,      // Level 6
            23000,      // Level 7
            34000,      // Level 8
            50000,      // Level 9
            71000,      // Level 10
            105000,     // Level 11
            145000,     // Level 12
            210000,     // Level 13
            295000,     // Level 14
            425000,     // Level 15
            600000,     // Level 16
            850000,     // Level 17
            1200000,    // Level 18
            1700000,    // Level 19
            2400000     // Level 20
    };

    // CR to XP award table (PF1e Table 12-2)
    // Index = CR value (fractional CRs mapped: 1/8=0, 1/6=1, 1/4=2, 1/3=3, 1/2=4, then CR 1=5, CR 2=6, etc.)
    private static final int[] CR_XP_AWARDS = {
            50,     // CR 1/8 (index 0)
            65,     // CR 1/6 (index 1)
            100,    // CR 1/4 (index 2)
            135,    // CR 1/3 (index 3)
            200,    // CR 1/2 (index 4)
            400,    // CR 1 (index 5)
            600,    // CR 2 (index 6)
            800,    // CR 3 (index 7)
            1200,   // CR 4 (index 8)
            1600,   // CR 5 (index 9)
            2400,   // CR 6 (index 10)
            3200,   // CR 7 (index 11)
            4800,   // CR 8 (index 12)
            6400,   // CR 9 (index 13)
            9600,   // CR 10 (index 14)
            12800,  // CR 11 (index 15)
            19200,  // CR 12 (index 16)
            25600,  // CR 13 (index 17)
            38400,  // CR 14 (index 18)
            51200,  // CR 15 (index 19)
            76800,  // CR 16 (index 20)
            102400, // CR 17 (index 21)
            153600, // CR 18 (index 22)
            204800, // CR 19 (index 23)
            307200, // CR 20 (index 24)
            409600, // CR 21 (index 25)
            614400, // CR 22 (index 26)
            819200, // CR 23 (index 27)
            1228800,// CR 24 (index 28)
            1638400 // CR 25 (index 29)
    };

    /**
     * Get the XP threshold needed to reach a given level.
     */
    public int getXPForLevel(int level, AdvancementTrack track) {
        if (level < 1 || level > 20) {
            throw new IllegalArgumentException("Level must be between 1 and 20, got: " + level);
        }
        int[] table = getTrackTable(track);
        return table[level - 1];
    }

    /**
     * Determine current level based on total XP.
     */
    public int getLevelForXP(int totalXP, AdvancementTrack track) {
        int[] table = getTrackTable(track);
        int level = 1;
        for (int i = 1; i < table.length; i++) {
            if (totalXP >= table[i]) {
                level = i + 1;
            } else {
                break;
            }
        }
        return Math.min(level, 20);
    }

    /**
     * Get leveling progress for current XP.
     */
    public LevelingProgress getProgress(int totalXP, AdvancementTrack track) {
        int currentLevel = getLevelForXP(totalXP, track);
        int currentThreshold = getXPForLevel(currentLevel, track);
        int nextThreshold = currentLevel < 20 ? getXPForLevel(currentLevel + 1, track) : currentThreshold;
        int xpIntoLevel = totalXP - currentThreshold;
        int xpNeeded = nextThreshold - currentThreshold;

        double progressPercent = currentLevel >= 20 ? 100.0
                : (xpNeeded > 0 ? (xpIntoLevel * 100.0 / xpNeeded) : 100.0);

        return LevelingProgress.builder()
                .currentLevel(currentLevel)
                .totalXP(totalXP)
                .currentLevelXP(currentThreshold)
                .nextLevelXP(nextThreshold)
                .xpIntoCurrentLevel(xpIntoLevel)
                .xpToNextLevel(Math.max(0, nextThreshold - totalXP))
                .progressPercent(progressPercent)
                .atMaxLevel(currentLevel >= 20)
                .track(track)
                .build();
    }

    /**
     * Check if a character should level up.
     */
    public boolean shouldLevelUp(int totalXP, int currentLevel, AdvancementTrack track) {
        if (currentLevel >= 20) return false;
        int nextLevelXP = getXPForLevel(currentLevel + 1, track);
        return totalXP >= nextLevelXP;
    }

    /**
     * Get XP award for defeating a creature of a given CR.
     * @param crString CR as string, e.g., "1/2", "3", "10"
     */
    public int getXPAward(String crString) {
        int index = crToIndex(crString);
        if (index < 0 || index >= CR_XP_AWARDS.length) {
            log.warn("CR '{}' out of range, returning 0 XP", crString);
            return 0;
        }
        return CR_XP_AWARDS[index];
    }

    /**
     * Calculate XP award per character for an encounter.
     */
    public int getPerCharacterXP(int totalEncounterXP, int partySize) {
        if (partySize <= 0) return 0;
        return totalEncounterXP / partySize;
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isXpLevelingEnabled(gameId);
    }

    private int[] getTrackTable(AdvancementTrack track) {
        switch (track) {
            case SLOW: return SLOW_XP;
            case FAST: return FAST_XP;
            case MEDIUM:
            default: return MEDIUM_XP;
        }
    }

    private int crToIndex(String crString) {
        if (crString == null) return -1;
        String cr = crString.trim();
        switch (cr) {
            case "1/8": return 0;
            case "1/6": return 1;
            case "1/4": return 2;
            case "1/3": return 3;
            case "1/2": return 4;
            default:
                try {
                    int crInt = Integer.parseInt(cr);
                    return crInt + 4; // CR 1 = index 5, CR 2 = index 6, etc.
                } catch (NumberFormatException e) {
                    return -1;
                }
        }
    }

    @Data
    @Builder
    public static class LevelingProgress {
        private int currentLevel;
        private int totalXP;
        private int currentLevelXP;
        private int nextLevelXP;
        private int xpIntoCurrentLevel;
        private int xpToNextLevel;
        private double progressPercent;
        private boolean atMaxLevel;
        private AdvancementTrack track;
    }
}
