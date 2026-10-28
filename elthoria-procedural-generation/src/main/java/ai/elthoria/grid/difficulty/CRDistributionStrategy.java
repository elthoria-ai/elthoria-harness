package ai.elthoria.grid.difficulty;

import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import lombok.Getter;

import java.util.*;

/**
 * Implements weighted CR distribution strategies based on dungeon depth,
 * party level, and difficulty settings using Pathfinder 1e encounter guidelines.
 */
@Getter
public class CRDistributionStrategy {
    
    private final Random random;
    private final int partyLevel;
    private final String difficulty; // "easy", "medium", "hard", "deadly"
    private final int dungeonWidth;
    private final int dungeonHeight;
    
    // Pathfinder 1e CR strings
    private static final String[] ALL_CRS = {
        "1/8", "1/6", "1/4", "1/3", "1/2", 
        "1", "2", "3", "4", "5", "6", "7", "8", "9", "10",
        "11", "12", "13", "14", "15", "16", "17", "18", "19", "20"
    };
    
    public CRDistributionStrategy(Random random, int partyLevel, String difficulty, 
                                   int dungeonWidth, int dungeonHeight) {
        this.random = random;
        this.partyLevel = partyLevel;
        this.difficulty = difficulty != null ? difficulty : "medium";
        this.dungeonWidth = dungeonWidth;
        this.dungeonHeight = dungeonHeight;
    }
    
    /**
     * Selects an appropriate CR for a given room based on its depth from entrance
     */
    public String selectCRForRoom(Room room, Position entrancePos) {
        double depth = calculateRoomDepth(room, entrancePos);
        return selectCRByDepth(depth);
    }
    
    /**
     * Selects CR based on normalized depth (0.0 = entrance, 1.0 = furthest)
     */
    public String selectCRByDepth(double normalizedDepth) {
        // Clamp depth between 0 and 1
        normalizedDepth = Math.max(0.0, Math.min(1.0, normalizedDepth));
        
        // Get CR range for this depth
        CRRange range = getCRRangeForDepth(normalizedDepth);
        
        // Select CR from range with weighted probability
        return selectWeightedCR(range);
    }
    
    /**
     * Determines if a room should contain a boss entity
     */
    public boolean shouldPlaceBoss(Room room, Position entrancePos, int totalRooms) {
        double depth = calculateRoomDepth(room, entrancePos);
        
        // Boss rooms are in the deepest 20% of the dungeon
        if (depth < 0.8) {
            return false;
        }
        
        // Higher chance for larger rooms
        int roomSize = room.getPositions() != null ? room.getPositions().size() : 0;
        double sizeBonus = roomSize > 50 ? 0.3 : (roomSize > 30 ? 0.2 : 0.1);
        
        // Random chance with size bonus
        return random.nextDouble() < (0.15 + sizeBonus);
    }
    
    /**
     * Gets boss CR based on party level and depth
     */
    public String getBossCR(double normalizedDepth) {
        // Boss is typically APL+3 to APL+5 depending on difficulty
        int crAdjustment = 3;
        
        switch (difficulty.toLowerCase()) {
            case "easy":
                crAdjustment = 2;
                break;
            case "medium":
                crAdjustment = 3;
                break;
            case "hard":
                crAdjustment = 4;
                break;
            case "deadly":
                crAdjustment = 5;
                break;
        }
        
        int bossCR = partyLevel + crAdjustment;
        bossCR = Math.max(1, Math.min(20, bossCR)); // Clamp between 1 and 20
        
        return String.valueOf(bossCR);
    }
    
    /**
     * Calculates normalized room depth (0.0 to 1.0)
     */
    public double calculateRoomDepth(Room room, Position entrancePos) {
        if (room == null || room.getCenterPosition() == null || entrancePos == null) {
            return 0.5; // Default to mid-depth
        }
        
        Position center = room.getCenterPosition();
        
        // Calculate distance from entrance
        int dx = center.getX() - entrancePos.getX();
        int dy = center.getY() - entrancePos.getY();
        double distance = Math.sqrt(dx * dx + dy * dy);
        
        // Calculate maximum possible distance (corner to corner)
        double maxDistance = Math.sqrt(dungeonWidth * dungeonWidth + dungeonHeight * dungeonHeight);
        
        // Normalize to 0.0 - 1.0
        return Math.min(1.0, distance / maxDistance);
    }
    
    /**
     * Gets CR range based on depth and party level
     */
    private CRRange getCRRangeForDepth(double depth) {
        // Base CR around Average Party Level (APL)
        int baseCR = partyLevel;
        
        // Adjust based on depth
        // Entrance area: APL-2 to APL-1
        // Early area: APL-1 to APL
        // Mid area: APL to APL+1
        // Deep area: APL+1 to APL+2
        
        int minCR, maxCR;
        double[] weights; // [low, medium, high] probability distribution
        
        if (depth < 0.25) {
            // Entrance area (0-25% depth)
            minCR = Math.max(1, baseCR - 2);
            maxCR = baseCR - 1;
            weights = new double[]{0.6, 0.3, 0.1}; // Mostly weak enemies
        } else if (depth < 0.50) {
            // Early area (25-50% depth)
            minCR = Math.max(1, baseCR - 1);
            maxCR = baseCR;
            weights = new double[]{0.4, 0.4, 0.2}; // Mixed
        } else if (depth < 0.75) {
            // Mid area (50-75% depth)
            minCR = baseCR;
            maxCR = baseCR + 1;
            weights = new double[]{0.3, 0.4, 0.3}; // Balanced
        } else {
            // Deep area (75-100% depth)
            minCR = baseCR + 1;
            maxCR = baseCR + 2;
            weights = new double[]{0.2, 0.3, 0.5}; // Mostly strong enemies
        }
        
        // Adjust for difficulty setting
        switch (difficulty.toLowerCase()) {
            case "easy":
                minCR = Math.max(1, minCR - 1);
                maxCR = Math.max(1, maxCR - 1);
                break;
            case "hard":
                minCR = Math.min(20, minCR + 1);
                maxCR = Math.min(20, maxCR + 1);
                break;
            case "deadly":
                minCR = Math.min(20, minCR + 2);
                maxCR = Math.min(20, maxCR + 2);
                break;
            // "medium" uses default values
        }
        
        return new CRRange(minCR, maxCR, weights);
    }
    
    /**
     * Selects a CR from the range using weighted probabilities
     */
    private String selectWeightedCR(CRRange range) {
        double roll = random.nextDouble();
        double cumulative = 0.0;
        
        int crDiff = range.maxCR - range.minCR;
        
        if (crDiff == 0) {
            return getCRString(range.minCR);
        }
        
        // Divide range into thirds (low, medium, high)
        int lowThreshold = range.minCR;
        int midThreshold = range.minCR + (crDiff / 2);
        int highThreshold = range.maxCR;
        
        cumulative += range.weights[0];
        if (roll < cumulative) {
            // Select from low tier
            if (lowThreshold == midThreshold) {
                return getCRString(lowThreshold);
            }
            int cr = lowThreshold + random.nextInt(Math.max(1, midThreshold - lowThreshold));
            return getCRString(cr);
        }
        
        cumulative += range.weights[1];
        if (roll < cumulative) {
            // Select from medium tier
            if (midThreshold == highThreshold) {
                return getCRString(midThreshold);
            }
            int cr = midThreshold + random.nextInt(Math.max(1, highThreshold - midThreshold));
            return getCRString(cr);
        }
        
        // Select from high tier
        return getCRString(highThreshold);
    }
    
    /**
     * Converts CR integer to string (handles fractional CRs)
     */
    private String getCRString(int cr) {
        if (cr < 1) {
            // Handle fractional CRs
            switch (cr) {
                case 0: return "1/8";
                default: return "1/2";
            }
        }
        return String.valueOf(Math.min(20, cr));
    }
    
    /**
     * Gets number of entities to place in a room based on size and CR
     */
    public int getEntityCountForRoom(Room room, String cr) {
        if (room == null || room.getPositions() == null) {
            return 1;
        }
        
        int roomSize = room.getPositions().size();
        double crValue = CRStatCalculator.parseCRToDouble(cr);
        
        // Smaller rooms or higher CR = fewer entities
        if (roomSize < 20) {
            return 1;
        } else if (roomSize < 40) {
            return crValue >= 5 ? 1 : (1 + random.nextInt(2)); // 1-2
        } else if (roomSize < 80) {
            return crValue >= 7 ? 1 : (1 + random.nextInt(3)); // 1-3
        } else {
            return crValue >= 10 ? 1 : (2 + random.nextInt(3)); // 2-4
        }
    }
    
    /**
     * Inner class to hold CR range information
     */
    private static class CRRange {
        int minCR;
        int maxCR;
        double[] weights; // [low, medium, high]
        
        CRRange(int minCR, int maxCR, double[] weights) {
            this.minCR = minCR;
            this.maxCR = maxCR;
            this.weights = weights;
        }
    }
}
