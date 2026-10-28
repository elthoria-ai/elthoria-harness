package ai.elthoria.grid.quest;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * QuestTemplate class that defines reusable quest patterns with objective templates,
 * reward structures, and difficulty scaling.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestTemplate {
    private String id;
    private String name;
    private String type; // main, side, optional
    private String category; // fetch, kill, escort, puzzle, exploration, survival
    private int difficulty; // 1-10 scale
    private List<ObjectiveTemplate> objectiveTemplates;
    private RewardStructure rewardStructure;
    private Map<String, String> requirements;
    private Map<String, Object> properties;

    public QuestTemplate(String id, String name, String type, String category) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.category = category;
        this.objectiveTemplates = new ArrayList<>();
        this.requirements = new HashMap<>();
        this.properties = new HashMap<>();
    }

    // Inner class for objective templates
    @Data
    public static class ObjectiveTemplate {
        private String type; // kill, collect, reach, interact, survive
        private Map<String, Object> parameters;
        private boolean optional;
        private int orderIndex;
        
        public ObjectiveTemplate(String type, int orderIndex) {
            this.type = type;
            this.orderIndex = orderIndex;
            this.parameters = new HashMap<>();
            this.optional = false;
        }
        
    }
    
    // Inner class for reward structure
    @Data
    public static class RewardStructure {
        private int baseExperience;
        private int baseGold;
        private List<String> possibleItems;
        private Map<String, Integer> scalingFactors;
        
        public RewardStructure() {
            this.possibleItems = new ArrayList<>();
            this.scalingFactors = new HashMap<>();
        }
        
        public int getScaledExperience(int difficulty) {
            int factor = scalingFactors.getOrDefault("experience", 100);
            return baseExperience * difficulty * factor / 100;
        }
        
        public int getScaledGold(int difficulty) {
            int factor = scalingFactors.getOrDefault("gold", 100);
            return baseGold * difficulty * factor / 100;
        }
        
    }
    
    // Add objective template
    public void addObjectiveTemplate(ObjectiveTemplate template) {
        objectiveTemplates.add(template);
    }
    
    // Scale difficulty
    public void scaleDifficulty(int newDifficulty) {
        this.difficulty = Math.max(1, Math.min(10, newDifficulty));
    }
    
    // Generate instance from template
    public Map<String, Object> generateInstance(Map<String, Object> context) {
        Map<String, Object> instance = new HashMap<>();
        instance.put("templateId", id);
        instance.put("name", name);
        instance.put("type", type);
        instance.put("category", category);
        instance.put("difficulty", difficulty);
        
        List<Map<String, Object>> objectives = new ArrayList<>();
        for (ObjectiveTemplate template : objectiveTemplates) {
            Map<String, Object> objective = new HashMap<>();
            objective.put("type", template.getType());
            objective.put("optional", template.isOptional());
            objective.put("orderIndex", template.getOrderIndex());
            objective.putAll(template.getParameters());
            objectives.add(objective);
        }
        instance.put("objectives", objectives);
        
        if (rewardStructure != null) {
            Map<String, Object> rewards = new HashMap<>();
            rewards.put("experience", rewardStructure.getScaledExperience(difficulty));
            rewards.put("gold", rewardStructure.getScaledGold(difficulty));
            rewards.put("items", rewardStructure.getPossibleItems());
            instance.put("rewards", rewards);
        }
        
        return instance;
    }
    
}
