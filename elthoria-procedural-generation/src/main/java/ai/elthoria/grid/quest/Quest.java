package ai.elthoria.grid.quest;

import lombok.Data;

import java.util.*;

/**
 * Represents a quest that can be generated within a dungeon
 */
@Data
public class Quest {
    private String id;
    private String name;
    private String description;
    private QuestType type;
    private List<QuestObjective> objectives;
    private Map<String, Object> rewards;
    private Map<String, String> properties;
    private QuestStatus status;
    private int recommendedLevel;
    private double difficultyRating;

    public Quest(String id, String name, QuestType type) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.objectives = new ArrayList<>();
        this.rewards = new HashMap<>();
        this.properties = new HashMap<>();
        this.status = QuestStatus.NOT_STARTED;
        this.recommendedLevel = 1;
        this.difficultyRating = 1.0;
    }

    public enum QuestType {
        FETCH("Retrieve an item"),
        KILL("Defeat specific enemies"),
        ESCORT("Guide someone safely"),
        EXPLORE("Discover locations"),
        PUZZLE("Solve puzzles"),
        SURVIVAL("Survive for duration"),
        INTERACT("Talk to NPCs"),
        COLLECTION("Gather multiple items"),
        BOSS("Defeat boss enemy"),
        MULTI_STAGE("Complete multiple stages");

        private final String description;

        QuestType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum QuestStatus {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        ABANDONED
    }

    public void addObjective(QuestObjective objective) { this.objectives.add(objective); }

    public void addReward(String key, Object value) { this.rewards.put(key, value); }

    public void addProperty(String key, String value) { this.properties.put(key, value); }

    /**
     * Check if all objectives are completed
     */
    public boolean isComplete() {
        return objectives.stream().allMatch(QuestObjective::isCompleted);
    }

    /**
     * Get progress percentage (0-100)
     */
    public int getProgressPercentage() {
        if (objectives.isEmpty()) return 0;
        long completed = objectives.stream().filter(QuestObjective::isCompleted).count();
        return (int) ((completed * 100) / objectives.size());
    }

    @Override
    public String toString() {
        return String.format("Quest{id='%s', name='%s', type=%s, progress=%d%%}", 
            id, name, type, getProgressPercentage());
    }
}
