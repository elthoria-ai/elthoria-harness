package ai.elthoria.grid.generation;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

/**
 * Represents the assigned purpose and properties for a room during generation.
 * Tracks what content should be placed in the room.
 */
@Data
public class RoomAssignment {
    private String roomId;
    private RoomPurpose purpose;
    private double targetCR;  // Challenge Rating
    private double progress;  // 0.0 to 1.0 progression through dungeon
    private boolean isRestArea;
    private boolean isCriticalPath;
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE) private Set<String> tags;
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE) private Map<String, Object> properties;

    // Content tracking
    @Getter(AccessLevel.NONE) private List<String> plannedEntities;
    @Getter(AccessLevel.NONE) private List<String> plannedTraps;
    @Getter(AccessLevel.NONE) private List<String> plannedPuzzles;
    @Getter(AccessLevel.NONE) private List<String> plannedLoot;
    private String questId;
    
    public RoomAssignment() {
        this.tags = new HashSet<>();
        this.properties = new HashMap<>();
        this.plannedEntities = new ArrayList<>();
        this.plannedTraps = new ArrayList<>();
        this.plannedPuzzles = new ArrayList<>();
        this.plannedLoot = new ArrayList<>();
        this.isRestArea = false;
        this.isCriticalPath = false;
        this.progress = 0.5;
        this.targetCR = 1.0;
    }
    
    // Builder pattern methods for fluent configuration
    
    public RoomAssignment withPurpose(RoomPurpose purpose) {
        this.purpose = purpose;
        return this;
    }
    
    public RoomAssignment withTargetCR(double targetCR) {
        this.targetCR = targetCR;
        return this;
    }
    
    public RoomAssignment withProgress(double progress) {
        this.progress = Math.max(0.0, Math.min(1.0, progress));
        return this;
    }
    
    public RoomAssignment asRestArea() {
        this.isRestArea = true;
        this.targetCR = 0;
        return this;
    }
    
    public RoomAssignment onCriticalPath() {
        this.isCriticalPath = true;
        return this;
    }
    
    public RoomAssignment withTag(String tag) {
        this.tags.add(tag);
        return this;
    }
    
    public RoomAssignment withTags(Collection<String> tags) {
        this.tags.addAll(tags);
        return this;
    }
    
    // Content planning methods
    
    public void planEntity(String entityType) {
        plannedEntities.add(entityType);
    }
    
    public void planEntities(Collection<String> entityTypes) {
        plannedEntities.addAll(entityTypes);
    }
    
    public void planTrap(String trapType) {
        plannedTraps.add(trapType);
    }
    
    public void planPuzzle(String puzzleType) {
        plannedPuzzles.add(puzzleType);
    }
    
    public void planLoot(String lootType) {
        plannedLoot.add(lootType);
    }
    
    // Utility methods
    
    /**
     * Gets the effective difficulty modifier combining purpose and other factors
     */
    public double getEffectiveDifficultyModifier() {
        double modifier = purpose != null ? purpose.getDifficultyModifier() : 1.0;
        
        if (isRestArea) {
            modifier = 0.0;
        } else if (isCriticalPath) {
            modifier *= 0.9; // Slightly easier on critical path
        }
        
        return modifier;
    }
    
    /**
     * Checks if this room should have combat encounters
     */
    public boolean shouldHaveCombat() {
        if (isRestArea) return false;
        if (purpose == null) return targetCR > 0;
        return purpose.hasCombat() && targetCR > 0;
    }
    
    /**
     * Checks if this room should have treasure
     */
    public boolean shouldHaveTreasure() {
        if (purpose == null) return false;
        return purpose.hasTreasure() || tags.contains("treasure");
    }
    
    /**
     * Checks if this room is safe for players
     */
    public boolean isSafe() {
        if (isRestArea) return true;
        if (purpose == null) return false;
        return purpose.isSafe();
    }
    
    /**
     * Gets a description of the assignment for debugging
     */
    public String getDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append("Room Assignment: ");
        if (purpose != null) {
            sb.append(purpose.getDisplayName());
        } else {
            sb.append("Unassigned");
        }
        sb.append(" (CR: ").append(String.format("%.1f", targetCR));
        sb.append(", Progress: ").append(String.format("%.0f%%", progress * 100));
        sb.append(")");
        
        if (isRestArea) sb.append(" [REST]");
        if (isCriticalPath) sb.append(" [CRITICAL]");
        if (!tags.isEmpty()) sb.append(" Tags: ").append(tags);
        
        return sb.toString();
    }
    
    // Getters and setters

    public Set<String> getTags() {
        return new HashSet<>(tags);
    }
    
    public void setTags(Set<String> tags) {
        this.tags = new HashSet<>(tags);
    }
    
    public Map<String, Object> getProperties() {
        return new HashMap<>(properties);
    }
    
    public void setProperty(String key, Object value) {
        properties.put(key, value);
    }
    
    public Object getProperty(String key) {
        return properties.get(key);
    }
    
    public List<String> getPlannedEntities() {
        return new ArrayList<>(plannedEntities);
    }
    
    public List<String> getPlannedTraps() {
        return new ArrayList<>(plannedTraps);
    }
    
    public List<String> getPlannedPuzzles() {
        return new ArrayList<>(plannedPuzzles);
    }
    
    public List<String> getPlannedLoot() {
        return new ArrayList<>(plannedLoot);
    }
    
}
