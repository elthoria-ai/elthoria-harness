package ai.elthoria.grid.encounter;

import ai.elthoria.grid.model.Entity;

import java.util.*;

/**
 * Calculates challenge ratings and XP budgets for encounters.
 * Based on standard D&D 5e encounter building rules.
 */
public class ChallengeRatingCalculator {
    
    // XP values by challenge rating
    private static final Map<Double, Integer> CR_TO_XP = new HashMap<>();
    
    // XP thresholds by character level
    private static final int[][] XP_THRESHOLDS = {
        // Level: Easy, Medium, Hard, Deadly
        {0, 0, 0, 0},           // Level 0 (placeholder)
        {25, 50, 75, 100},      // Level 1
        {50, 100, 150, 200},    // Level 2
        {75, 150, 225, 400},    // Level 3
        {125, 250, 375, 500},   // Level 4
        {250, 500, 750, 1100},  // Level 5
        {300, 600, 900, 1400},  // Level 6
        {350, 750, 1100, 1700}, // Level 7
        {450, 900, 1400, 2100}, // Level 8
        {550, 1100, 1600, 2400},// Level 9
        {600, 1200, 1900, 2800},// Level 10
        {800, 1600, 2400, 3600},// Level 11
        {1000, 2000, 3000, 4500},// Level 12
        {1100, 2200, 3400, 5100},// Level 13
        {1250, 2500, 3800, 5700},// Level 14
        {1400, 2800, 4300, 6400},// Level 15
        {1600, 3200, 4800, 7200},// Level 16
        {2000, 3900, 5900, 8800},// Level 17
        {2100, 4200, 6300, 9500},// Level 18
        {2400, 4900, 7300, 10900},// Level 19
        {2800, 5700, 8500, 12700} // Level 20
    };
    
    // Encounter multipliers based on number of enemies
    private static final Map<Integer, Double> ENCOUNTER_MULTIPLIERS = new HashMap<>();
    
    static {
        // Initialize CR to XP mapping
        CR_TO_XP.put(0.0, 10);
        CR_TO_XP.put(0.125, 25);
        CR_TO_XP.put(0.25, 50);
        CR_TO_XP.put(0.5, 100);
        CR_TO_XP.put(1.0, 200);
        CR_TO_XP.put(2.0, 450);
        CR_TO_XP.put(3.0, 700);
        CR_TO_XP.put(4.0, 1100);
        CR_TO_XP.put(5.0, 1800);
        CR_TO_XP.put(6.0, 2300);
        CR_TO_XP.put(7.0, 2900);
        CR_TO_XP.put(8.0, 3900);
        CR_TO_XP.put(9.0, 5000);
        CR_TO_XP.put(10.0, 5900);
        CR_TO_XP.put(11.0, 7200);
        CR_TO_XP.put(12.0, 8400);
        CR_TO_XP.put(13.0, 10000);
        CR_TO_XP.put(14.0, 11500);
        CR_TO_XP.put(15.0, 13000);
        CR_TO_XP.put(16.0, 15000);
        CR_TO_XP.put(17.0, 18000);
        CR_TO_XP.put(18.0, 20000);
        CR_TO_XP.put(19.0, 22000);
        CR_TO_XP.put(20.0, 25000);
        CR_TO_XP.put(21.0, 33000);
        CR_TO_XP.put(22.0, 41000);
        CR_TO_XP.put(23.0, 50000);
        CR_TO_XP.put(24.0, 62000);
        CR_TO_XP.put(25.0, 75000);
        CR_TO_XP.put(26.0, 90000);
        CR_TO_XP.put(27.0, 105000);
        CR_TO_XP.put(28.0, 120000);
        CR_TO_XP.put(29.0, 135000);
        CR_TO_XP.put(30.0, 155000);
        
        // Initialize encounter multipliers
        ENCOUNTER_MULTIPLIERS.put(1, 1.0);
        ENCOUNTER_MULTIPLIERS.put(2, 1.5);
        ENCOUNTER_MULTIPLIERS.put(3, 2.0);
        ENCOUNTER_MULTIPLIERS.put(4, 2.0);
        ENCOUNTER_MULTIPLIERS.put(5, 2.5);
        ENCOUNTER_MULTIPLIERS.put(6, 2.5);
        ENCOUNTER_MULTIPLIERS.put(7, 3.0);
        ENCOUNTER_MULTIPLIERS.put(8, 3.0);
        ENCOUNTER_MULTIPLIERS.put(9, 3.5);
        ENCOUNTER_MULTIPLIERS.put(10, 3.5);
        ENCOUNTER_MULTIPLIERS.put(11, 4.0);
        ENCOUNTER_MULTIPLIERS.put(12, 4.0);
        ENCOUNTER_MULTIPLIERS.put(13, 4.0);
        ENCOUNTER_MULTIPLIERS.put(14, 4.0);
        ENCOUNTER_MULTIPLIERS.put(15, 4.5);
    }
    
    /**
     * Calculates XP budget for an encounter
     */
    public static int calculateXPBudget(double targetCR, int partySize) {
        return calculateXPBudget(targetCR, partySize, 4); // Assume level 4 party by default
    }
    
    /**
     * Calculates XP budget for an encounter with party level
     */
    public static int calculateXPBudget(double targetCR, int partySize, int partyLevel) {
        // Get base XP for target CR
        int baseXP = getXPForCR(targetCR);
        
        // Apply party size adjustment
        double sizeMultiplier = 1.0;
        if (partySize < 3) {
            sizeMultiplier = 1.5; // Harder for small parties
        } else if (partySize > 5) {
            sizeMultiplier = 0.75; // Easier for large parties
        }
        
        return (int) (baseXP * partySize * sizeMultiplier);
    }
    
    /**
     * Calculates the effective CR of an encounter
     */
    public static double calculateEncounterCR(List<Entity> entities, int partySize) {
        if (entities.isEmpty()) return 0;
        
        // Calculate total XP
        int totalXP = 0;
        List<Double> individualCRs = new ArrayList<>();
        
        for (Entity entity : entities) {
            Object crObj = entity.getProperty("challenge_rating");
            if (crObj instanceof Number) {
                double cr = ((Number) crObj).doubleValue();
                individualCRs.add(cr);
                totalXP += getXPForCR(cr);
            }
        }
        
        // Apply encounter multiplier
        double multiplier = getEncounterMultiplier(entities.size(), partySize);
        int adjustedXP = (int) (totalXP * multiplier);
        
        // Convert back to CR
        return xpToCR(adjustedXP / partySize);
    }
    
    /**
     * Gets XP value for a challenge rating
     */
    public static int getXPForCR(double cr) {
        // Try exact match first
        Integer xp = CR_TO_XP.get(cr);
        if (xp != null) return xp;
        
        // Find closest CR
        double closestCR = 0;
        double minDiff = Double.MAX_VALUE;
        
        for (Double knownCR : CR_TO_XP.keySet()) {
            double diff = Math.abs(knownCR - cr);
            if (diff < minDiff) {
                minDiff = diff;
                closestCR = knownCR;
            }
        }
        
        return CR_TO_XP.getOrDefault(closestCR, 10);
    }
    
    /**
     * Converts XP to approximate CR
     */
    public static double xpToCR(int xp) {
        // Find closest match
        double bestCR = 0;
        int minDiff = Integer.MAX_VALUE;
        
        for (Map.Entry<Double, Integer> entry : CR_TO_XP.entrySet()) {
            int diff = Math.abs(entry.getValue() - xp);
            if (diff < minDiff) {
                minDiff = diff;
                bestCR = entry.getKey();
            }
        }
        
        return bestCR;
    }
    
    /**
     * Gets encounter difficulty thresholds for a party
     */
    public static EncounterDifficulty getEncounterDifficulty(int totalXP, int partyLevel, int partySize) {
        if (partyLevel < 1 || partyLevel > 20) {
            partyLevel = Math.max(1, Math.min(20, partyLevel));
        }
        
        int[] thresholds = XP_THRESHOLDS[partyLevel];
        int easyThreshold = thresholds[0] * partySize;
        int mediumThreshold = thresholds[1] * partySize;
        int hardThreshold = thresholds[2] * partySize;
        int deadlyThreshold = thresholds[3] * partySize;
        
        if (totalXP >= deadlyThreshold) {
            return EncounterDifficulty.DEADLY;
        } else if (totalXP >= hardThreshold) {
            return EncounterDifficulty.HARD;
        } else if (totalXP >= mediumThreshold) {
            return EncounterDifficulty.MEDIUM;
        } else if (totalXP >= easyThreshold) {
            return EncounterDifficulty.EASY;
        } else {
            return EncounterDifficulty.TRIVIAL;
        }
    }
    
    /**
     * Gets encounter multiplier based on enemy count and party size
     */
    private static double getEncounterMultiplier(int enemyCount, int partySize) {
        // Adjust enemy count perception based on party size
        if (partySize < 3) {
            // Small party sees more enemies as more dangerous
            enemyCount = (int) (enemyCount * 1.5);
        } else if (partySize > 5) {
            // Large party handles groups better
            enemyCount = (int) (enemyCount * 0.75);
        }
        
        // Cap at 15+ enemies
        enemyCount = Math.min(enemyCount, 15);
        
        // Get multiplier
        for (int i = enemyCount; i >= 1; i--) {
            Double multiplier = ENCOUNTER_MULTIPLIERS.get(i);
            if (multiplier != null) {
                return multiplier;
            }
        }
        
        return 4.5; // Default for 15+ enemies
    }
    
    /**
     * Validates if an encounter is balanced
     */
    public static boolean isEncounterBalanced(List<Entity> entities, int partyLevel, int partySize, 
                                              EncounterDifficulty targetDifficulty) {
        // Calculate total XP
        int totalXP = 0;
        for (Entity entity : entities) {
            Object crObj = entity.getProperty("challenge_rating");
            if (crObj instanceof Number) {
                double cr = ((Number) crObj).doubleValue();
                totalXP += getXPForCR(cr);
            }
        }
        
        // Apply multiplier
        double multiplier = getEncounterMultiplier(entities.size(), partySize);
        int adjustedXP = (int) (totalXP * multiplier);
        
        // Check difficulty
        EncounterDifficulty actualDifficulty = getEncounterDifficulty(adjustedXP, partyLevel, partySize);
        
        // Allow one step variance
        int targetOrdinal = targetDifficulty.ordinal();
        int actualOrdinal = actualDifficulty.ordinal();
        
        return Math.abs(targetOrdinal - actualOrdinal) <= 1;
    }
    
    /**
     * Suggests adjustments to balance an encounter
     */
    public static List<String> suggestEncounterAdjustments(List<Entity> entities, int partyLevel, 
                                                            int partySize, EncounterDifficulty targetDifficulty) {
        List<String> suggestions = new ArrayList<>();
        
        // Calculate current state
        int totalXP = 0;
        double averageCR = 0;
        for (Entity entity : entities) {
            Object crObj = entity.getProperty("challenge_rating");
            if (crObj instanceof Number) {
                double cr = ((Number) crObj).doubleValue();
                totalXP += getXPForCR(cr);
                averageCR += cr;
            }
        }
        
        if (!entities.isEmpty()) {
            averageCR /= entities.size();
        }
        
        double multiplier = getEncounterMultiplier(entities.size(), partySize);
        int adjustedXP = (int) (totalXP * multiplier);
        
        EncounterDifficulty currentDifficulty = getEncounterDifficulty(adjustedXP, partyLevel, partySize);
        
        // Get target XP range
        int[] thresholds = XP_THRESHOLDS[partyLevel];
        int targetMin = thresholds[targetDifficulty.ordinal()] * partySize;
        int targetMax = (targetDifficulty.ordinal() < 3) ? 
            thresholds[targetDifficulty.ordinal() + 1] * partySize : 
            targetMin * 2;
        
        // Make suggestions
        if (currentDifficulty.ordinal() < targetDifficulty.ordinal()) {
            // Too easy
            suggestions.add("Encounter is too easy. Consider:");
            suggestions.add("- Add " + calculateCreaturesToAdd(adjustedXP, targetMin, averageCR) + " more creatures");
            suggestions.add("- Replace some creatures with higher CR versions");
            suggestions.add("- Add environmental hazards or terrain advantages for enemies");
        } else if (currentDifficulty.ordinal() > targetDifficulty.ordinal()) {
            // Too hard
            suggestions.add("Encounter is too difficult. Consider:");
            suggestions.add("- Remove " + calculateCreaturesToRemove(entities.size(), adjustedXP, targetMax) + " creatures");
            suggestions.add("- Replace some creatures with lower CR versions");
            suggestions.add("- Add terrain advantages for the party or healing opportunities");
        } else {
            suggestions.add("Encounter is appropriately balanced for " + targetDifficulty + " difficulty");
        }
        
        return suggestions;
    }
    
    /**
     * Calculate creatures to add to reach target difficulty
     */
    private static int calculateCreaturesToAdd(int currentXP, int targetXP, double averageCR) {
        int xpNeeded = targetXP - currentXP;
        int xpPerCreature = getXPForCR(averageCR);
        return Math.max(1, xpNeeded / xpPerCreature);
    }
    
    /**
     * Calculate creatures to remove to reach target difficulty
     */
    private static int calculateCreaturesToRemove(int creatureCount, int currentXP, int targetXP) {
        if (creatureCount <= 1) return 0;
        
        int xpToRemove = currentXP - targetXP;
        int avgXpPerCreature = currentXP / creatureCount;
        return Math.min(creatureCount - 1, Math.max(1, xpToRemove / avgXpPerCreature));
    }
    
    /**
     * Encounter difficulty levels
     */
    public enum EncounterDifficulty {
        TRIVIAL("Trivial", "No real threat"),
        EASY("Easy", "Minor resource expenditure"),
        MEDIUM("Medium", "Moderate challenge"),
        HARD("Hard", "Significant resource expenditure"),
        DEADLY("Deadly", "Risk of character death");
        
        private final String name;
        private final String description;
        
        EncounterDifficulty(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
}
