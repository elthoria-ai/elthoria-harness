package ai.elthoria.grid.difficulty;

import java.util.*;

/**
 * Calculates XP budgets for encounter balancing using Pathfinder 1e guidelines.
 * Reference: Pathfinder 1e Core Rulebook, Chapter 12: Game Mastering
 */
public class EntityBudgetCalculator {
    
    // Pathfinder 1e XP awards by CR (per creature)
    private static final Map<String, Integer> CR_TO_XP = new HashMap<>();
    
    static {
        CR_TO_XP.put("1/8", 50);
        CR_TO_XP.put("1/6", 65);
        CR_TO_XP.put("1/4", 100);
        CR_TO_XP.put("1/3", 135);
        CR_TO_XP.put("1/2", 200);
        CR_TO_XP.put("1", 400);
        CR_TO_XP.put("2", 600);
        CR_TO_XP.put("3", 800);
        CR_TO_XP.put("4", 1200);
        CR_TO_XP.put("5", 1600);
        CR_TO_XP.put("6", 2400);
        CR_TO_XP.put("7", 3200);
        CR_TO_XP.put("8", 4800);
        CR_TO_XP.put("9", 6400);
        CR_TO_XP.put("10", 9600);
        CR_TO_XP.put("11", 12800);
        CR_TO_XP.put("12", 19200);
        CR_TO_XP.put("13", 25600);
        CR_TO_XP.put("14", 38400);
        CR_TO_XP.put("15", 51200);
        CR_TO_XP.put("16", 76800);
        CR_TO_XP.put("17", 102400);
        CR_TO_XP.put("18", 153600);
        CR_TO_XP.put("19", 204800);
        CR_TO_XP.put("20", 307200);
    }
    
    private final int partySize;
    private final int partyLevel;
    private final String difficulty;
    
    public EntityBudgetCalculator(int partySize, int partyLevel, String difficulty) {
        this.partySize = Math.max(1, partySize);
        this.partyLevel = Math.max(1, partyLevel);
        this.difficulty = difficulty != null ? difficulty : "medium";
    }
    
    /**
     * Calculates total XP budget for the entire dungeon
     */
    public int calculateDungeonBudget(int numberOfRooms) {
        // Base XP per encounter at party's APL
        int baseXPPerEncounter = getXPForCR(String.valueOf(partyLevel));
        
        // Adjust for party size (Pathfinder assumes 4 players)
        double partySizeMultiplier = partySize / 4.0;
        
        // Adjust for difficulty
        double difficultyMultiplier = getDifficultyMultiplier();
        
        // Total budget = base * rooms * adjustments
        return (int) (baseXPPerEncounter * numberOfRooms * partySizeMultiplier * difficultyMultiplier);
    }
    
    /**
     * Calculates XP budget for a single room based on depth
     */
    public int calculateRoomBudget(double normalizedDepth, int totalDungeonBudget, int numberOfRooms) {
        // Base allocation per room
        int baseRoomBudget = totalDungeonBudget / numberOfRooms;
        
        // Weight by depth (deeper rooms get more XP)
        // Entrance (0.0): 0.7x base
        // Mid (0.5): 1.0x base
        // Deep (1.0): 1.5x base
        double depthMultiplier = 0.7 + (normalizedDepth * 0.8);
        
        return (int) (baseRoomBudget * depthMultiplier);
    }
    
    /**
     * Gets XP value for a given CR
     */
    public int getXPForCR(String cr) {
        return CR_TO_XP.getOrDefault(cr, 400); // Default to CR 1 if unknown
    }
    
    /**
     * Determines how many creatures of a given CR fit within XP budget
     */
    public int getCreatureCountForBudget(int xpBudget, String cr) {
        int xpPerCreature = getXPForCR(cr);
        if (xpPerCreature == 0) {
            return 1;
        }
        
        int count = xpBudget / xpPerCreature;
        return Math.max(1, Math.min(8, count)); // Clamp between 1 and 8 creatures
    }
    
    /**
     * Calculates Encounter Difficulty (Easy, Average, Challenging, Hard, Epic)
     */
    public String calculateEncounterDifficulty(int encounterXP) {
        int baseXP = getXPForCR(String.valueOf(partyLevel)) * partySize;
        
        if (encounterXP < baseXP * 0.5) {
            return "Easy";
        } else if (encounterXP < baseXP * 0.75) {
            return "Average";
        } else if (encounterXP < baseXP * 1.25) {
            return "Challenging";
        } else if (encounterXP < baseXP * 1.75) {
            return "Hard";
        } else {
            return "Epic";
        }
    }
    
    /**
     * Suggests CR values that fit within a budget
     */
    public List<String> suggestCRsForBudget(int xpBudget) {
        List<String> suggestions = new ArrayList<>();
        
        for (Map.Entry<String, Integer> entry : CR_TO_XP.entrySet()) {
            if (entry.getValue() <= xpBudget) {
                int count = xpBudget / entry.getValue();
                if (count > 0 && count <= 8) {
                    suggestions.add(entry.getKey() + " (x" + count + ")");
                }
            }
        }
        
        return suggestions;
    }
    
    /**
     * Gets difficulty multiplier
     */
    private double getDifficultyMultiplier() {
        switch (difficulty.toLowerCase()) {
            case "easy":
                return 0.7;
            case "medium":
                return 1.0;
            case "hard":
                return 1.3;
            case "deadly":
                return 1.6;
            default:
                return 1.0;
        }
    }
    
    /**
     * Calculates Average Party Level (APL) considering party composition
     */
    public static int calculateAPL(List<Integer> partyLevels) {
        if (partyLevels == null || partyLevels.isEmpty()) {
            return 1;
        }
        
        int sum = 0;
        for (int level : partyLevels) {
            sum += level;
        }
        
        return Math.max(1, sum / partyLevels.size());
    }
    
    /**
     * Gets recommended CR range for party
     */
    public String getRecommendedCRRange() {
        int minCR = Math.max(1, partyLevel - 2);
        int maxCR = partyLevel + 2;
        return minCR + "-" + maxCR;
    }
}
