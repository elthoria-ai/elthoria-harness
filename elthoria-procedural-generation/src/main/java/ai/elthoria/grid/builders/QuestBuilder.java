package ai.elthoria.grid.builders;

import ai.elthoria.grid.quest.QuestTemplate;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Fluent API builder for creating quests with objectives, rewards, and story integration.
 */
public class QuestBuilder {
    private String id;
    private String name;
    private String type = "side"; // main, side, optional
    private String category = "exploration"; // kill, collect, escort, puzzle, exploration, survival
    private String description;
    private int priority = 5;
    private int difficulty = 5;
    private String status = "available"; // available, active, complete, failed, abandoned
    
    private List<Objective> objectives = new ArrayList<>();
    private Rewards rewards;
    private Map<String, String> requirements = new HashMap<>();
    private Map<String, Object> properties = new HashMap<>();
    private List<String> prerequisites = new ArrayList<>();
    private List<String> unlocks = new ArrayList<>();
    private String parentQuest;
    private Integer timeLimit;
    private Position startPosition;
    private Map<String, Object> context = new HashMap<>();
    
    // Story integration
    private String storyTheme;
    private String narrativeRole;
    private List<String> storyBeats = new ArrayList<>();
    private Map<String, String> dialogues = new HashMap<>();
    
    /**
     * Inner class for objectives
     */
    public static class Objective {
        private String id;
        private String type;
        private String name;
        private String description;
        private boolean optional = false;
        private int orderIndex;
        private Position position;
        private Map<String, Object> parameters = new HashMap<>();
        private String status = "pending";
        private Integer targetProgress;
        private Integer currentProgress = 0;
        private List<String> requirements = new ArrayList<>();
        private String hint;
        private Object target;
        
        public Objective(String type, String name) {
            this.id = "OBJ_" + UUID.randomUUID().toString().substring(0, 8);
            this.type = type;
            this.name = name;
        }
        
        public Objective withDescription(String description) {
            this.description = description;
            return this;
        }
        
        public Objective atPosition(Position position) {
            this.position = position;
            return this;
        }
        
        public Objective atPosition(int x, int y) {
            this.position = new Position(x, y);
            return this;
        }
        
        public Objective withTarget(Object target) {
            this.target = target;
            return this;
        }
        
        public Objective withProgress(int targetProgress) {
            this.targetProgress = targetProgress;
            this.currentProgress = 0;
            return this;
        }
        
        public Objective optional() {
            this.optional = true;
            return this;
        }
        
        public Objective withOrder(int order) {
            this.orderIndex = order;
            return this;
        }
        
        public Objective withHint(String hint) {
            this.hint = hint;
            return this;
        }
        
        public Objective requiring(String... requirements) {
            this.requirements.addAll(Arrays.asList(requirements));
            return this;
        }
        
        public Objective withParameter(String key, Object value) {
            this.parameters.put(key, value);
            return this;
        }
        
        public Map<String, Object> build() {
            Map<String, Object> obj = new HashMap<>();
            obj.put("id", id);
            obj.put("type", type);
            obj.put("name", name);
            obj.put("description", description);
            obj.put("optional", optional);
            obj.put("orderIndex", orderIndex);
            obj.put("status", status);
            
            if (position != null) {
                obj.put("position", position);
                obj.put("x", position.getX());
                obj.put("y", position.getY());
            }
            
            if (targetProgress != null) {
                obj.put("targetProgress", targetProgress);
                obj.put("currentProgress", currentProgress);
            }
            
            if (hint != null) {
                obj.put("hint", hint);
            }
            
            if (target != null) {
                obj.put("target", target);
            }
            
            if (!requirements.isEmpty()) {
                obj.put("requirements", requirements);
            }
            
            obj.putAll(parameters);
            
            return obj;
        }
        
        // Getters
        public String getId() { return id; }
        public String getType() { return type; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public boolean isOptional() { return optional; }
        public Position getPosition() { return position; }
        public Map<String, Object> getParameters() { return parameters; }
    }
    
    /**
     * Inner class for rewards
     */
    public static class Rewards {
        private int experience = 0;
        private int gold = 0;
        private List<String> items = new ArrayList<>();
        private Map<String, Integer> reputation = new HashMap<>();
        private List<String> unlocks = new ArrayList<>();
        private Map<String, Object> custom = new HashMap<>();
        
        public Rewards withExperience(int xp) {
            this.experience = xp;
            return this;
        }
        
        public Rewards withGold(int gold) {
            this.gold = gold;
            return this;
        }
        
        public Rewards withItem(String item) {
            this.items.add(item);
            return this;
        }
        
        public Rewards withItems(String... items) {
            this.items.addAll(Arrays.asList(items));
            return this;
        }
        
        public Rewards withReputation(String faction, int amount) {
            this.reputation.put(faction, amount);
            return this;
        }
        
        public Rewards unlocking(String... questIds) {
            this.unlocks.addAll(Arrays.asList(questIds));
            return this;
        }
        
        public Rewards withCustomReward(String key, Object value) {
            this.custom.put(key, value);
            return this;
        }
        
        public Map<String, Object> build() {
            Map<String, Object> rewardMap = new HashMap<>();
            rewardMap.put("experience", experience);
            rewardMap.put("gold", gold);
            
            if (!items.isEmpty()) {
                rewardMap.put("items", items);
            }
            
            if (!reputation.isEmpty()) {
                rewardMap.put("reputation", reputation);
            }
            
            if (!unlocks.isEmpty()) {
                rewardMap.put("unlocks", unlocks);
            }
            
            rewardMap.putAll(custom);
            
            return rewardMap;
        }
    }
    
    // Constructor
    public QuestBuilder(String name) {
        this.id = "QUEST_" + UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
    }
    
    public QuestBuilder withId(String id) {
        this.id = id;
        return this;
    }
    
    // Type and category
    public QuestBuilder asMainQuest() {
        this.type = "main";
        this.priority = 1;
        return this;
    }
    
    public QuestBuilder asSideQuest() {
        this.type = "side";
        this.priority = 5;
        return this;
    }
    
    public QuestBuilder asOptionalQuest() {
        this.type = "optional";
        this.priority = 10;
        return this;
    }
    
    public QuestBuilder withType(String type) {
        this.type = type;
        return this;
    }
    
    public QuestBuilder withCategory(String category) {
        this.category = category;
        return this;
    }
    
    // Basic properties
    public QuestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }
    
    public QuestBuilder withPriority(int priority) {
        this.priority = priority;
        return this;
    }
    
    public QuestBuilder withDifficulty(int difficulty) {
        this.difficulty = Math.max(1, Math.min(10, difficulty));
        return this;
    }
    
    public QuestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }
    
    public QuestBuilder startingAt(Position position) {
        this.startPosition = position;
        return this;
    }
    
    public QuestBuilder startingAt(int x, int y) {
        this.startPosition = new Position(x, y);
        return this;
    }
    
    public QuestBuilder withTimeLimit(int seconds) {
        this.timeLimit = seconds;
        return this;
    }
    
    // Objectives
    public QuestBuilder withObjective(Objective objective) {
        objective.orderIndex = objectives.size() + 1;
        objectives.add(objective);
        return this;
    }
    
    public QuestBuilder withObjective(Consumer<Objective> objectiveBuilder) {
        Objective obj = new Objective("custom", "Objective " + (objectives.size() + 1));
        objectiveBuilder.accept(obj);
        obj.orderIndex = objectives.size() + 1;
        objectives.add(obj);
        return this;
    }
    
    // Convenience objective methods
    public QuestBuilder withKillObjective(String targetName, int count) {
        Objective obj = new Objective("kill", "Eliminate " + targetName)
                .withDescription("Defeat " + count + " " + targetName)
                .withProgress(count)
                .withParameter("targetType", targetName)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    public QuestBuilder withCollectObjective(String itemName, int count) {
        Objective obj = new Objective("collect", "Collect " + itemName)
                .withDescription("Gather " + count + " " + itemName)
                .withProgress(count)
                .withParameter("itemType", itemName)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    public QuestBuilder withReachObjective(String location, Position position) {
        Objective obj = new Objective("reach", "Reach " + location)
                .withDescription("Travel to " + location)
                .atPosition(position)
                .withParameter("locationName", location)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    public QuestBuilder withEscortObjective(String npcName, Position from, Position to) {
        Objective obj = new Objective("escort", "Escort " + npcName)
                .withDescription("Safely escort " + npcName + " to their destination")
                .atPosition(from)
                .withParameter("npcName", npcName)
                .withParameter("destination", to)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    public QuestBuilder withPuzzleObjective(String puzzleName, String hint) {
        Objective obj = new Objective("puzzle", "Solve " + puzzleName)
                .withDescription("Solve the " + puzzleName)
                .withHint(hint)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    public QuestBuilder withSurvivalObjective(int duration) {
        Objective obj = new Objective("survive", "Survive")
                .withDescription("Survive for " + duration + " seconds")
                .withParameter("duration", duration)
                .withProgress(duration)
                .withOrder(objectives.size() + 1);
        objectives.add(obj);
        return this;
    }
    
    // Rewards
    public QuestBuilder withRewards(Rewards rewards) {
        this.rewards = rewards;
        return this;
    }
    
    public QuestBuilder withRewards(Consumer<Rewards> rewardsBuilder) {
        Rewards r = new Rewards();
        rewardsBuilder.accept(r);
        this.rewards = r;
        return this;
    }
    
    public QuestBuilder withReward(int experience, int gold) {
        this.rewards = new Rewards()
                .withExperience(experience)
                .withGold(gold);
        return this;
    }
    
    // Requirements and prerequisites
    public QuestBuilder requiring(String key, String value) {
        requirements.put(key, value);
        return this;
    }
    
    public QuestBuilder requiringLevel(int minLevel) {
        requirements.put("minLevel", String.valueOf(minLevel));
        return this;
    }
    
    public QuestBuilder requiringQuest(String questId) {
        prerequisites.add(questId);
        return this;
    }
    
    public QuestBuilder requiringItem(String itemId) {
        requirements.put("requiredItem", itemId);
        return this;
    }
    
    public QuestBuilder requiringReputation(String faction, int minRep) {
        requirements.put("reputation_" + faction, String.valueOf(minRep));
        return this;
    }
    
    // Quest chains
    public QuestBuilder withParentQuest(String parentId) {
        this.parentQuest = parentId;
        return this;
    }
    
    public QuestBuilder unlocking(String... questIds) {
        this.unlocks.addAll(Arrays.asList(questIds));
        return this;
    }
    
    // Story integration
    public QuestBuilder withStoryTheme(String theme) {
        this.storyTheme = theme;
        return this;
    }
    
    public QuestBuilder withNarrativeRole(String role) {
        this.narrativeRole = role;
        return this;
    }
    
    public QuestBuilder withStoryBeat(String beat) {
        this.storyBeats.add(beat);
        return this;
    }
    
    public QuestBuilder withDialogue(String npcId, String dialogue) {
        this.dialogues.put(npcId, dialogue);
        return this;
    }
    
    // Properties
    public QuestBuilder withProperty(String key, Object value) {
        properties.put(key, value);
        return this;
    }
    
    public QuestBuilder withContext(String key, Object value) {
        context.put(key, value);
        return this;
    }
    
    // Complex quest patterns
    public QuestBuilder asFetchQuest(String itemName, String npcGiver, String npcReceiver) {
        this.category = "collect";
        this.description = "Retrieve " + itemName + " for " + npcReceiver;
        
        withCollectObjective(itemName, 1);
        withReachObjective(npcReceiver + "'s location", null);
        withDialogue(npcGiver, "Please find the " + itemName + " and deliver it to " + npcReceiver);
        withDialogue(npcReceiver, "Thank you for bringing me the " + itemName);
        
        return this;
    }
    
    public QuestBuilder asBossQuest(String bossName, Position bossLocation, int bossHP) {
        this.category = "kill";
        this.asMainQuest();
        this.description = "Defeat " + bossName + ", the dungeon's master";
        
        withReachObjective(bossName + "'s lair", bossLocation);
        
        Objective bossFight = new Objective("kill", "Defeat " + bossName)
                .withDescription("Vanquish " + bossName + " once and for all")
                .atPosition(bossLocation)
                .withParameter("bossName", bossName)
                .withParameter("bossHP", bossHP)
                .withOrder(2);
        withObjective(bossFight);
        
        return this;
    }
    
    public QuestBuilder asRescueQuest(String prisonerName, Position prisonLocation, Position exitLocation) {
        this.category = "escort";
        this.description = "Rescue " + prisonerName + " from captivity";
        
        withReachObjective("Prison cell", prisonLocation);
        
        Objective freePrisoner = new Objective("interact", "Free " + prisonerName)
                .withDescription("Release " + prisonerName + " from their cell")
                .atPosition(prisonLocation)
                .withOrder(2);
        withObjective(freePrisoner);
        
        withEscortObjective(prisonerName, prisonLocation, exitLocation);
        
        return this;
    }
    
    public QuestBuilder asExplorationQuest(List<Room> rooms) {
        this.category = "exploration";
        this.description = "Explore and map the dungeon";
        
        int roomCount = 0;
        for (Room room : rooms) {
            if (room.getCenterPosition() != null) {
                roomCount++;
                Objective explore = new Objective("reach", "Explore " + room.getDescription())
                        .withDescription("Discover " + room.getDescription())
                        .atPosition(room.getCenterPosition())
                        .withParameter("roomId", room.getId())
                        .withOrder(roomCount);
                
                if (roomCount > 3) {
                    explore.optional();
                }
                
                withObjective(explore);
            }
        }
        
        return this;
    }
    
    // Build methods
    public Map<String, Object> build() {
        Map<String, Object> quest = new HashMap<>();
        
        quest.put("id", id);
        quest.put("name", name);
        quest.put("type", type);
        quest.put("category", category);
        quest.put("description", description);
        quest.put("priority", priority);
        quest.put("difficulty", difficulty);
        quest.put("status", status);
        
        // Build objectives
        List<Map<String, Object>> builtObjectives = objectives.stream()
                .map(Objective::build)
                .collect(Collectors.toList());
        quest.put("objectives", builtObjectives);
        
        // Build rewards
        if (rewards != null) {
            quest.put("rewards", rewards.build());
        }
        
        // Add optional fields
        if (!requirements.isEmpty()) {
            quest.put("requirements", requirements);
        }
        
        if (!prerequisites.isEmpty()) {
            quest.put("prerequisites", prerequisites);
        }
        
        if (!unlocks.isEmpty()) {
            quest.put("unlocks", unlocks);
        }
        
        if (parentQuest != null) {
            quest.put("parentQuest", parentQuest);
        }
        
        if (timeLimit != null) {
            quest.put("timeLimit", timeLimit);
        }
        
        if (startPosition != null) {
            quest.put("startPosition", startPosition);
        }
        
        // Story integration
        if (storyTheme != null) {
            quest.put("storyTheme", storyTheme);
        }
        
        if (narrativeRole != null) {
            quest.put("narrativeRole", narrativeRole);
        }
        
        if (!storyBeats.isEmpty()) {
            quest.put("storyBeats", storyBeats);
        }
        
        if (!dialogues.isEmpty()) {
            quest.put("dialogues", dialogues);
        }
        
        // Add custom properties
        quest.putAll(properties);
        
        if (!context.isEmpty()) {
            quest.put("context", context);
        }
        
        return quest;
    }
    
    public QuestTemplate buildTemplate() {
        QuestTemplate template = new QuestTemplate(id, name, type, category);
        template.setDifficulty(difficulty);
        
        // Convert objectives to template format
        for (Objective obj : objectives) {
            QuestTemplate.ObjectiveTemplate objTemplate = 
                new QuestTemplate.ObjectiveTemplate(obj.getType(), obj.orderIndex);
            objTemplate.setParameters(obj.getParameters());
            objTemplate.setOptional(obj.isOptional());
            template.addObjectiveTemplate(objTemplate);
        }
        
        // Set reward structure if present
        if (rewards != null) {
            QuestTemplate.RewardStructure rewardStructure = new QuestTemplate.RewardStructure();
            Map<String, Object> rewardMap = rewards.build();
            rewardStructure.setBaseExperience((Integer) rewardMap.get("experience"));
            rewardStructure.setBaseGold((Integer) rewardMap.get("gold"));
            
            @SuppressWarnings("unchecked")
            List<String> items = (List<String>) rewardMap.get("items");
            if (items != null) {
                rewardStructure.setPossibleItems(items);
            }
            
            template.setRewardStructure(rewardStructure);
        }
        
        template.setRequirements(requirements);
        template.setProperties(properties);
        
        return template;
    }
    
    // Static factory methods
    public static QuestBuilder mainQuest(String name) {
        return new QuestBuilder(name).asMainQuest();
    }
    
    public static QuestBuilder sideQuest(String name) {
        return new QuestBuilder(name).asSideQuest();
    }
    
    public static QuestBuilder optionalQuest(String name) {
        return new QuestBuilder(name).asOptionalQuest();
    }
    
    // Validation
    public boolean isValid() {
        return name != null && !name.isEmpty() &&
               !objectives.isEmpty() &&
               type != null &&
               category != null;
    }
    
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        
        if (name == null || name.isEmpty()) {
            errors.add("Quest name is required");
        }
        
        if (objectives.isEmpty()) {
            errors.add("Quest must have at least one objective");
        }
        
        if (type == null) {
            errors.add("Quest type is required");
        }
        
        if (category == null) {
            errors.add("Quest category is required");
        }
        
        if (difficulty < 1 || difficulty > 10) {
            errors.add("Quest difficulty must be between 1 and 10");
        }
        
        // Validate objectives
        for (int i = 0; i < objectives.size(); i++) {
            Objective obj = objectives.get(i);
            if (obj.getName() == null || obj.getName().isEmpty()) {
                errors.add("Objective " + (i + 1) + " has no name");
            }
            if (obj.getType() == null) {
                errors.add("Objective " + (i + 1) + " has no type");
            }
        }
        
        return errors;
    }
    
    // Getters for testing/debugging
    public String getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public int getDifficulty() { return difficulty; }
    public List<Objective> getObjectives() { return new ArrayList<>(objectives); }
}
