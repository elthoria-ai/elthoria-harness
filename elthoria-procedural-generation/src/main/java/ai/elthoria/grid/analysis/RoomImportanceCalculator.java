package ai.elthoria.grid.analysis;

import ai.elthoria.grid.model.Room;

import java.util.*;

/**
 * Calculates importance scores for rooms based on various factors
 * including topology, flow, and strategic positioning.
 */
public class RoomImportanceCalculator {
    
    private static final double CRITICAL_PATH_WEIGHT = 1.0;
    private static final double HUB_WEIGHT = 0.5;
    private static final double DEAD_END_WEIGHT = 0.3;
    private static final double CONNECTION_WEIGHT = 0.1;
    private static final double LATE_GAME_WEIGHT = 0.2;
    private static final double ENTRANCE_EXIT_WEIGHT = 0.8;
    
    /**
     * Calculates comprehensive importance scores for all rooms
     */
    public Map<Room, Double> calculateImportance(Collection<Room> rooms, DungeonFlow flow) {
        Map<Room, Double> importanceScores = new HashMap<>();
        
        for (Room room : rooms) {
            double score = calculateRoomImportance(room, flow);
            importanceScores.put(room, score);
        }
        
        // Normalize scores
        normalizeScores(importanceScores);
        
        return importanceScores;
    }
    
    /**
     * Calculates importance score for a single room
     */
    private double calculateRoomImportance(Room room, DungeonFlow flow) {
        double score = 0.0;
        String roomId = room.getId();
        
        // Critical path importance
        if (flow.isOnCriticalPath(roomId)) {
            score += CRITICAL_PATH_WEIGHT;
        }
        
        // Hub importance (crossroads)
        if (flow.getHubs().contains(roomId)) {
            score += HUB_WEIGHT;
        }
        
        // Dead end importance (good for treasures/bosses)
        if (flow.getDeadEnds().contains(roomId)) {
            score += DEAD_END_WEIGHT;
        }
        
        // Connection count importance
        int connections = flow.getConnectionCount(roomId);
        score += connections * CONNECTION_WEIGHT;
        
        // Progress-based importance
        double progress = flow.getRoomProgress(room);
        score += calculateProgressImportance(progress);
        
        // Special room importance
        if (roomId.equals(flow.getEntranceRoomId()) || roomId.equals(flow.getExitRoomId())) {
            score += ENTRANCE_EXIT_WEIGHT;
        }
        
        // Room size factor
        score += calculateSizeImportance(room);
        
        return score;
    }
    
    /**
     * Calculates importance based on room progress
     */
    private double calculateProgressImportance(double progress) {
        // Late game rooms (70%+ progress) get bonus
        if (progress > 0.7) {
            return LATE_GAME_WEIGHT;
        }
        // Early rooms (< 30%) get small bonus for tutorial content
        else if (progress < 0.3) {
            return LATE_GAME_WEIGHT * 0.5;
        }
        return 0.0;
    }
    
    /**
     * Calculates importance based on room size
     */
    private double calculateSizeImportance(Room room) {
        int size = room.getPositions().size();
        
        // Larger rooms are generally more important
        if (size > 50) {
            return 0.3;
        } else if (size > 25) {
            return 0.2;
        } else if (size > 15) {
            return 0.1;
        }
        return 0.0;
    }
    
    /**
     * Normalizes importance scores to 0-1 range
     */
    private void normalizeScores(Map<Room, Double> scores) {
        if (scores.isEmpty()) return;
        
        // Find min and max scores
        double minScore = scores.values().stream()
                .mapToDouble(Double::doubleValue)
                .min()
                .orElse(0.0);
                
        double maxScore = scores.values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(1.0);
        
        double range = maxScore - minScore;
        if (range == 0) range = 1.0;
        
        // Normalize each score
        final double finalMinScore = minScore;
        final double finalRange = range;
        scores.replaceAll((room, score) -> (score - finalMinScore) / finalRange);
    }
    
    /**
     * Categorizes rooms by importance level
     */
    public Map<ImportanceLevel, List<Room>> categorizeByImportance(Map<Room, Double> importanceScores) {
        Map<ImportanceLevel, List<Room>> categories = new EnumMap<>(ImportanceLevel.class);
        
        // Initialize categories
        for (ImportanceLevel level : ImportanceLevel.values()) {
            categories.put(level, new ArrayList<>());
        }
        
        // Categorize rooms
        for (Map.Entry<Room, Double> entry : importanceScores.entrySet()) {
            Room room = entry.getKey();
            double score = entry.getValue();
            
            ImportanceLevel level;
            if (score >= 0.8) {
                level = ImportanceLevel.CRITICAL;
            } else if (score >= 0.6) {
                level = ImportanceLevel.HIGH;
            } else if (score >= 0.4) {
                level = ImportanceLevel.MEDIUM;
            } else if (score >= 0.2) {
                level = ImportanceLevel.LOW;
            } else {
                level = ImportanceLevel.TRIVIAL;
            }
            
            categories.get(level).add(room);
        }
        
        return categories;
    }
    
    /**
     * Importance level categories
     */
    public enum ImportanceLevel {
        CRITICAL("Critical importance - main path, boss rooms"),
        HIGH("High importance - major encounters, key items"),
        MEDIUM("Medium importance - standard encounters"),
        LOW("Low importance - minor content"),
        TRIVIAL("Trivial importance - empty or transition areas");
        
        private final String description;
        
        ImportanceLevel(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}
