package ai.elthoria.grid.builders;

import ai.elthoria.grid.model.Room;

/**
 * Builder for calculating and managing dungeon difficulty.
 * Handles challenge ratings, encounter balancing, and difficulty curves.
 */
public class DifficultyBuilder {
    
    private static final double BASE_CR = 1.0;
    private static final double MAX_CR_MULTIPLIER = 10.0;
    
    // Difficulty presets
    public enum DifficultyPreset {
        EASY(0.5, 0.8, 0.3),
        NORMAL(0.8, 1.2, 0.5),
        HARD(1.2, 1.5, 0.7),
        DEADLY(1.5, 2.0, 0.9);
        
        final double minMultiplier;
        final double maxMultiplier;
        final double curveExponent;
        
        DifficultyPreset(double min, double max, double curve) {
            this.minMultiplier = min;
            this.maxMultiplier = max;
            this.curveExponent = curve;
        }
    }
    
    /**
     * Calculates target challenge rating for a room
     */
    public double calculateTargetCR(Room room, double progress, int partyLevel, String difficulty) {
        DifficultyPreset preset = parsePreset(difficulty);
        
        // Base CR is party level
        double baseCR = partyLevel;
        
        // Apply progress-based scaling
        double progressMultiplier = calculateProgressMultiplier(progress, preset);
        
        // Apply room-based modifiers
        double roomModifier = calculateRoomModifier(room);
        
        // Calculate final CR
        double targetCR = baseCR * progressMultiplier * roomModifier;
        
        // Apply bounds
        targetCR = Math.max(0.125, targetCR); // Minimum CR
        targetCR = Math.min(partyLevel * MAX_CR_MULTIPLIER, targetCR); // Maximum based on party
        
        return targetCR;
    }
    
    /**
     * Calculates difficulty multiplier based on progress
     */
    private double calculateProgressMultiplier(double progress, DifficultyPreset preset) {
        // Use exponential curve for difficulty progression
        double range = preset.maxMultiplier - preset.minMultiplier;
        double scaledProgress = Math.pow(progress, preset.curveExponent);
        
        return preset.minMultiplier + (range * scaledProgress);
    }
    
    /**
     * Calculates room-specific difficulty modifiers
     */
    private double calculateRoomModifier(Room room) {
        double modifier = 1.0;
        
        // Larger rooms can handle more/stronger enemies
        int roomSize = room.getPositions().size();
        if (roomSize > 50) {
            modifier *= 1.2;
        } else if (roomSize > 25) {
            modifier *= 1.1;
        } else if (roomSize < 10) {
            modifier *= 0.9;
        }
        
        return modifier;
    }
    
    /**
     * Parses difficulty string to preset
     */
    private DifficultyPreset parsePreset(String difficulty) {
        if (difficulty == null) return DifficultyPreset.NORMAL;
        
        switch (difficulty.toLowerCase()) {
            case "easy":
                return DifficultyPreset.EASY;
            case "hard":
                return DifficultyPreset.HARD;
            case "deadly":
            case "extreme":
                return DifficultyPreset.DEADLY;
            default:
                return DifficultyPreset.NORMAL;
        }
    }
    
    /**
     * Calculates encounter XP budget for a given CR and party
     */
    public int calculateEncounterBudget(double targetCR, int partySize, int partyLevel) {
        // Basic XP thresholds per character level (simplified)
        int[] xpThresholds = {
            25, 50, 75, 125, 250, 300, 350, 450, 550, 600,
            800, 1000, 1100, 1250, 1400, 1600, 2000, 2100, 2400, 2800
        };
        
        int levelIndex = Math.min(Math.max(partyLevel - 1, 0), xpThresholds.length - 1);
        int baseXP = xpThresholds[levelIndex];
        
        // Multiply by party size and CR factor
        double crFactor = targetCR / partyLevel;
        int budget = (int) (baseXP * partySize * crFactor);
        
        return budget;
    }
    
    /**
     * Distributes difficulty across multiple rooms
     */
    public void distributeDifficulty(Room[] rooms, double[] progress, int partyLevel, String difficulty) {
        DifficultyPreset preset = parsePreset(difficulty);
        
        // Calculate target CRs
        double[] targetCRs = new double[rooms.length];
        double totalCR = 0;
        
        for (int i = 0; i < rooms.length; i++) {
            targetCRs[i] = calculateTargetCR(rooms[i], progress[i], partyLevel, difficulty);
            totalCR += targetCRs[i];
        }
        
        // Apply smoothing to avoid huge difficulty spikes
        smoothDifficultyCurve(targetCRs, preset);
    }
    
    /**
     * Smooths difficulty curve to avoid extreme spikes
     */
    private void smoothDifficultyCurve(double[] targetCRs, DifficultyPreset preset) {
        if (targetCRs.length < 3) return;
        
        // Apply moving average with limits
        for (int i = 1; i < targetCRs.length - 1; i++) {
            double prev = targetCRs[i - 1];
            double curr = targetCRs[i];
            double next = targetCRs[i + 1];
            
            // Check for spikes
            double maxIncrease = prev * 1.5; // Max 50% increase
            if (curr > maxIncrease) {
                targetCRs[i] = (prev + curr + next) / 3.0;
            }
        }
    }
    
    /**
     * Calculates rest area spacing
     */
    public int calculateRestAreaSpacing(String difficulty) {
        switch (parsePreset(difficulty)) {
            case EASY:
                return 3; // Rest every 3 rooms
            case NORMAL:
                return 5; // Rest every 5 rooms
            case HARD:
                return 7; // Rest every 7 rooms
            case DEADLY:
                return 10; // Rest every 10 rooms
            default:
                return 5;
        }
    }
    
    /**
     * Adjusts difficulty for special room types
     */
    public double adjustCRForRoomPurpose(double baseCR, String purpose) {
        switch (purpose.toLowerCase()) {
            case "boss":
                return baseCR * 2.0;
            case "mini_boss":
                return baseCR * 1.5;
            case "vault":
            case "treasure":
                return baseCR * 1.3;
            case "puzzle_combat":
                return baseCR * 1.2;
            case "horde":
                return baseCR * 0.8; // Many weak enemies
            case "rest_area":
            case "safe":
            case "shop":
                return 0;
            default:
                return baseCR;
        }
    }
}
