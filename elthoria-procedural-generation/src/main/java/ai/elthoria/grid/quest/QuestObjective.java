package ai.elthoria.grid.quest;

import ai.elthoria.grid.model.Position;
import lombok.Data;
import java.util.*;

/**
 * Represents an objective within a quest
 */
@Data
public class QuestObjective {
    private String id;
    private String description;
    private ObjectiveType type;
    private String targetId;       // ID of target entity/item/location
    private Position targetPosition;
    private int requiredCount;
    private int currentCount;
    private boolean completed;
    private Map<String, String> properties;

    public QuestObjective(String id, String description, ObjectiveType type) {
        this.id = id;
        this.description = description;
        this.type = type;
        this.requiredCount = 1;
        this.currentCount = 0;
        this.completed = false;
        this.properties = new HashMap<>();
    }

    public enum ObjectiveType {
        REACH_LOCATION("Reach a specific location"),
        KILL_ENTITY("Kill specific entity type"),
        COLLECT_ITEM("Collect items"),
        INTERACT_OBJECT("Interact with object"),
        SOLVE_PUZZLE("Solve a puzzle"),
        TALK_TO_NPC("Talk to an NPC"),
        SURVIVE_TIME("Survive for duration"),
        ESCORT_NPC("Escort NPC to location"),
        ACTIVATE_MECHANISM("Activate a mechanism"),
        DISCOVER_SECRET("Discover secret area");

        private final String description;

        ObjectiveType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // Progress tracking methods
    public void incrementProgress() {
        if (currentCount < requiredCount) {
            currentCount++;
            if (currentCount >= requiredCount) {
                completed = true;
            }
        }
    }

    public void setProgress(int count) {
        currentCount = Math.min(count, requiredCount);
        completed = (currentCount >= requiredCount);
    }

    public float getProgressPercentage() {
        if (requiredCount == 0) return 100f;
        return (currentCount * 100f) / requiredCount;
    }

    public void setRequiredCount(int requiredCount) { 
        this.requiredCount = requiredCount;
        this.completed = (currentCount >= requiredCount);
    }

    public void addProperty(String key, String value) { this.properties.put(key, value); }

    @Override
    public String toString() {
        return String.format("Objective{%s: %s (%d/%d)}", 
            type, description, currentCount, requiredCount);
    }
}
