package ai.elthoria.grid.encounter;

import ai.elthoria.grid.model.Entity;
import lombok.Data;

import java.util.*;

/**
 * Represents a combat encounter with monsters, environmental factors, and objectives.
 */
@Data
public class Encounter {
    
    private String id;
    private String name;
    private String description;
    private double targetCR;
    private double actualCR;
    private int totalXP;
    private String template;
    
    private List<Entity> entities;
    private Map<String, String> environmentalFactors;
    private List<String> objectives;
    private Map<String, Object> properties;
    
    // Tactical information
    private String terrain;
    private String lighting;
    private List<String> hazards;
    private Map<String, Position> startingPositions;
    
    public Encounter() {
        this.id = UUID.randomUUID().toString();
        this.entities = new ArrayList<>();
        this.environmentalFactors = new HashMap<>();
        this.objectives = new ArrayList<>();
        this.properties = new HashMap<>();
        this.hazards = new ArrayList<>();
        this.startingPositions = new HashMap<>();
    }
    
    public Encounter(String name) {
        this();
        this.name = name;
    }
    
    /**
     * Adds an entity to the encounter
     */
    public void addEntity(Entity entity) {
        entities.add(entity);
    }
    
    /**
     * Adds an environmental factor
     */
    public void addEnvironmentalFactor(String factor, String value) {
        environmentalFactors.put(factor, value);
    }
    
    /**
     * Adds an objective for the encounter
     */
    public void addObjective(String objective) {
        objectives.add(objective);
    }
    
    /**
     * Adds a hazard to the encounter
     */
    public void addHazard(String hazard) {
        hazards.add(hazard);
    }
    
    /**
     * Sets starting position for an entity
     */
    public void setStartingPosition(String entityId, Position position) {
        startingPositions.put(entityId, position);
    }
    
    /**
     * Gets entities by role
     */
    public List<Entity> getEntitiesByRole(String role) {
        List<Entity> matching = new ArrayList<>();
        for (Entity entity : entities) {
            if (role.equals(entity.getProperty("role"))) {
                matching.add(entity);
            }
        }
        return matching;
    }
    
    /**
     * Gets the primary threat (highest CR entity)
     */
    public Entity getPrimaryThreat() {
        return entities.stream()
            .max(Comparator.comparing(e -> {
                Object cr = e.getProperty("challenge_rating");
                return cr instanceof Number ? ((Number) cr).doubleValue() : 0.0;
            }))
            .orElse(null);
    }
    
    /**
     * Checks if encounter has specific environmental factor
     */
    public boolean hasEnvironmentalFactor(String factor) {
        return environmentalFactors.containsKey(factor);
    }
    
    /**
     * Gets a summary of the encounter
     */
    public String getSummary() {
        StringBuilder summary = new StringBuilder();
        
        summary.append("Encounter: ").append(name != null ? name : "Unnamed");
        summary.append("\nTarget CR: ").append(String.format("%.1f", targetCR));
        summary.append(" (Actual: ").append(String.format("%.1f", actualCR)).append(")");
        summary.append("\nTotal XP: ").append(totalXP);
        
        if (template != null) {
            summary.append("\nTemplate: ").append(template);
        }
        
        summary.append("\n\nCreatures (").append(entities.size()).append("):");
        Map<String, Integer> creatureCounts = new HashMap<>();
        for (Entity entity : entities) {
            String type = entity.getType();
            creatureCounts.put(type, creatureCounts.getOrDefault(type, 0) + 1);
        }
        
        for (Map.Entry<String, Integer> entry : creatureCounts.entrySet()) {
            summary.append("\n  - ").append(entry.getValue()).append("x ").append(entry.getKey());
        }
        
        if (!environmentalFactors.isEmpty()) {
            summary.append("\n\nEnvironmental Factors:");
            for (Map.Entry<String, String> entry : environmentalFactors.entrySet()) {
                summary.append("\n  - ").append(entry.getKey()).append(": ").append(entry.getValue());
            }
        }
        
        if (!objectives.isEmpty()) {
            summary.append("\n\nObjectives:");
            for (String objective : objectives) {
                summary.append("\n  - ").append(objective);
            }
        }
        
        if (!hazards.isEmpty()) {
            summary.append("\n\nHazards:");
            for (String hazard : hazards) {
                summary.append("\n  - ").append(hazard);
            }
        }
        
        return summary.toString();
    }
    
    public List<Entity> getEntities() {
        return new ArrayList<>(entities);
    }
    
    public void setEntities(List<Entity> entities) {
        this.entities = new ArrayList<>(entities);
    }
    
    public Map<String, String> getEnvironmentalFactors() {
        return new HashMap<>(environmentalFactors);
    }
    
    public void setEnvironmentalFactors(Map<String, String> factors) {
        this.environmentalFactors = new HashMap<>(factors);
    }
    
    public List<String> getObjectives() {
        return new ArrayList<>(objectives);
    }
    
    public void setObjectives(List<String> objectives) {
        this.objectives = new ArrayList<>(objectives);
    }
    
    public List<String> getHazards() {
        return new ArrayList<>(hazards);
    }
    
    public void setHazards(List<String> hazards) {
        this.hazards = new ArrayList<>(hazards);
    }
    
    public Map<String, Position> getStartingPositions() {
        return new HashMap<>(startingPositions);
    }
    
    public void setStartingPositions(Map<String, Position> positions) {
        this.startingPositions = new HashMap<>(positions);
    }
    
    public Object getProperty(String key) {
        return properties.get(key);
    }
    
    public void setProperty(String key, Object value) {
        properties.put(key, value);
    }
    
    public Map<String, Object> getProperties() {
        return new HashMap<>(properties);
    }
    
    /**
     * Simple position class for encounter positioning
     */
    public static class Position {
        private final int x;
        private final int y;
        
        public Position(int x, int y) {
            this.x = x;
            this.y = y;
        }
        
        public int getX() { return x; }
        public int getY() { return y; }
        
        @Override
        public String toString() {
            return "(" + x + "," + y + ")";
        }
    }
}
