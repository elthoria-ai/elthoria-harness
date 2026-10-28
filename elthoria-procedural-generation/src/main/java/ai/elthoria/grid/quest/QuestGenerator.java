package ai.elthoria.grid.quest;

import ai.elthoria.grid.model.Entity;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * QuestGenerator class that generates quests based on grid content and story context.
 * Includes methods for generating main quests, side quests, and quest objectives with proper positioning.
 */
public class QuestGenerator {
    private Random random;
    private List<QuestTemplate> questTemplates;
    private Map<String, Object> generationContext;
    
    // Quest type weights
    private static final Map<String, Integer> QUEST_TYPE_WEIGHTS = new HashMap<>() {{
        put("kill", 30);
        put("collect", 25);
        put("escort", 15);
        put("puzzle", 15);
        put("exploration", 10);
        put("survival", 5);
    }};
    
    // Objective type mapping
    private static final Map<String, List<String>> OBJECTIVE_TYPES = new HashMap<>() {{
        put("kill", Arrays.asList("eliminate_target", "clear_room", "defeat_boss"));
        put("collect", Arrays.asList("gather_items", "find_artifact", "retrieve_object"));
        put("escort", Arrays.asList("protect_npc", "guide_to_exit", "deliver_item"));
        put("puzzle", Arrays.asList("solve_riddle", "unlock_door", "activate_mechanism"));
        put("exploration", Arrays.asList("discover_area", "map_region", "find_secret"));
        put("survival", Arrays.asList("survive_waves", "escape_trap", "endure_time"));
    }};
    
    public QuestGenerator() {
        this.random = new Random();
        this.questTemplates = new ArrayList<>();
        this.generationContext = new HashMap<>();
        initializeDefaultTemplates();
    }
    
    public QuestGenerator(long seed) {
        this.random = new Random(seed);
        this.questTemplates = new ArrayList<>();
        this.generationContext = new HashMap<>();
        initializeDefaultTemplates();
    }
    
    /**
     * Initialize default quest templates
     */
    private void initializeDefaultTemplates() {
        // Main quest templates
        createMainQuestTemplates();
        
        // Side quest templates
        createSideQuestTemplates();
        
        // Optional quest templates
        createOptionalQuestTemplates();
    }
    
    private void createMainQuestTemplates() {
        // Template: Defeat the Boss
        QuestTemplate bossQuest = new QuestTemplate("main_boss", "Defeat the Dungeon Lord", "main", "kill");
        bossQuest.setDifficulty(8);
        
        QuestTemplate.ObjectiveTemplate findBoss = new QuestTemplate.ObjectiveTemplate("reach", 1);
        findBoss.getParameters().put("target", "boss_room");
        findBoss.getParameters().put("description", "Locate the boss chamber");
        
        QuestTemplate.ObjectiveTemplate defeatBoss = new QuestTemplate.ObjectiveTemplate("kill", 2);
        defeatBoss.getParameters().put("target", "boss");
        defeatBoss.getParameters().put("description", "Defeat the dungeon boss");
        
        bossQuest.addObjectiveTemplate(findBoss);
        bossQuest.addObjectiveTemplate(defeatBoss);
        
        QuestTemplate.RewardStructure bossRewards = new QuestTemplate.RewardStructure();
        bossRewards.setBaseExperience(1000);
        bossRewards.setBaseGold(500);
        bossRewards.getPossibleItems().add("legendary_weapon");
        bossRewards.getPossibleItems().add("boss_trophy");
        bossQuest.setRewardStructure(bossRewards);
        
        questTemplates.add(bossQuest);
        
        // Template: Rescue Mission
        QuestTemplate rescueQuest = new QuestTemplate("main_rescue", "Rescue the Prisoner", "main", "escort");
        rescueQuest.setDifficulty(6);
        
        QuestTemplate.ObjectiveTemplate findPrisoner = new QuestTemplate.ObjectiveTemplate("reach", 1);
        findPrisoner.getParameters().put("target", "prison_cell");
        findPrisoner.getParameters().put("description", "Find the prisoner");
        
        QuestTemplate.ObjectiveTemplate freePrisoner = new QuestTemplate.ObjectiveTemplate("interact", 2);
        freePrisoner.getParameters().put("target", "cell_door");
        freePrisoner.getParameters().put("description", "Free the prisoner");
        
        QuestTemplate.ObjectiveTemplate escortOut = new QuestTemplate.ObjectiveTemplate("escort", 3);
        escortOut.getParameters().put("target", "prisoner");
        escortOut.getParameters().put("destination", "entrance");
        escortOut.getParameters().put("description", "Escort prisoner to safety");
        
        rescueQuest.addObjectiveTemplate(findPrisoner);
        rescueQuest.addObjectiveTemplate(freePrisoner);
        rescueQuest.addObjectiveTemplate(escortOut);
        
        questTemplates.add(rescueQuest);
        
        // Template: Artifact Recovery
        QuestTemplate artifactQuest = new QuestTemplate("main_artifact", "Recover the Ancient Artifact", "main", "collect");
        artifactQuest.setDifficulty(7);
        
        QuestTemplate.ObjectiveTemplate findClues = new QuestTemplate.ObjectiveTemplate("collect", 1);
        findClues.getParameters().put("item", "artifact_clue");
        findClues.getParameters().put("count", 3);
        findClues.getParameters().put("description", "Gather clues about the artifact");
        
        QuestTemplate.ObjectiveTemplate solveRiddle = new QuestTemplate.ObjectiveTemplate("puzzle", 2);
        solveRiddle.getParameters().put("target", "artifact_door");
        solveRiddle.getParameters().put("description", "Solve the ancient riddle");
        
        QuestTemplate.ObjectiveTemplate retrieveArtifact = new QuestTemplate.ObjectiveTemplate("collect", 3);
        retrieveArtifact.getParameters().put("item", "ancient_artifact");
        retrieveArtifact.getParameters().put("description", "Retrieve the artifact");
        
        artifactQuest.addObjectiveTemplate(findClues);
        artifactQuest.addObjectiveTemplate(solveRiddle);
        artifactQuest.addObjectiveTemplate(retrieveArtifact);
        
        questTemplates.add(artifactQuest);
    }
    
    private void createSideQuestTemplates() {
        // Template: Clear the Infestation
        QuestTemplate clearQuest = new QuestTemplate("side_clear", "Clear the Infestation", "side", "kill");
        clearQuest.setDifficulty(4);
        
        QuestTemplate.ObjectiveTemplate killCreatures = new QuestTemplate.ObjectiveTemplate("kill", 1);
        killCreatures.getParameters().put("enemy_type", "pest");
        killCreatures.getParameters().put("count", 10);
        killCreatures.getParameters().put("description", "Eliminate the pests");
        
        clearQuest.addObjectiveTemplate(killCreatures);
        questTemplates.add(clearQuest);
        
        // Template: Treasure Hunt
        QuestTemplate treasureQuest = new QuestTemplate("side_treasure", "Hidden Treasure", "side", "exploration");
        treasureQuest.setDifficulty(3);
        
        QuestTemplate.ObjectiveTemplate findMap = new QuestTemplate.ObjectiveTemplate("collect", 1);
        findMap.getParameters().put("item", "treasure_map");
        findMap.getParameters().put("description", "Find the treasure map");
        
        QuestTemplate.ObjectiveTemplate followMap = new QuestTemplate.ObjectiveTemplate("reach", 2);
        followMap.getParameters().put("description", "Follow the map to the treasure");
        
        treasureQuest.addObjectiveTemplate(findMap);
        treasureQuest.addObjectiveTemplate(followMap);
        questTemplates.add(treasureQuest);
    }
    
    private void createOptionalQuestTemplates() {
        // Template: Secret Discovery
        QuestTemplate secretQuest = new QuestTemplate("optional_secret", "Uncover the Secret", "optional", "exploration");
        secretQuest.setDifficulty(5);
        
        QuestTemplate.ObjectiveTemplate findSecret = new QuestTemplate.ObjectiveTemplate("discover", 1);
        findSecret.getParameters().put("target", "secret_room");
        findSecret.getParameters().put("description", "Discover the hidden chamber");
        findSecret.setOptional(true);
        
        secretQuest.addObjectiveTemplate(findSecret);
        questTemplates.add(secretQuest);
    }
    
    /**
     * Generate quests based on grid content and story context
     */
    public List<Map<String, Object>> generateQuests(Map<String, Object> gridContext, int numQuests) {
        List<Map<String, Object>> quests = new ArrayList<>();
        this.generationContext = gridContext;
        
        // Analyze grid content
        Map<String, Object> analysis = analyzeGridContent(gridContext);
        
        // Generate main quest (always at least one)
        Map<String, Object> mainQuest = generateMainQuest(analysis);
        if (mainQuest != null) {
            quests.add(mainQuest);
        }
        
        // Generate side quests
        int sideQuestCount = Math.max(0, numQuests - 1);
        for (int i = 0; i < sideQuestCount; i++) {
            Map<String, Object> sideQuest = generateSideQuest(analysis);
            if (sideQuest != null) {
                quests.add(sideQuest);
            }
        }
        
        // Link quests if possible
        linkQuests(quests);
        
        // Place quest objectives on grid
        placeQuestObjectives(quests, gridContext);
        
        return quests;
    }
    
    /**
     * Analyze grid content to determine available quest elements
     */
    private Map<String, Object> analyzeGridContent(Map<String, Object> gridContext) {
        Map<String, Object> analysis = new HashMap<>();
        
        // Extract grid information
        Grid grid = (Grid) gridContext.get("grid");
        if (grid != null) {
            // Count entities by type
            Map<String, Integer> entityCounts = new HashMap<>();
            for (Entity entity : grid.getEntities().values()) {
                String type = entity.getType();
                entityCounts.put(type, entityCounts.getOrDefault(type, 0) + 1);
            }
            analysis.put("entityCounts", entityCounts);
            
            // Identify boss entities
            List<Entity> bosses = grid.getEntities().values().stream()
                .filter(e -> e.getType().contains("boss") || e.getType().contains("lord") || 
                            e.getType().contains("ancient") || e.getType().contains("elite"))
                .collect(Collectors.toList());
            analysis.put("bosses", bosses);
            
            // Count rooms
            analysis.put("roomCount", grid.getRooms().size());
            
            // Find special rooms
            List<Room> specialRooms = identifySpecialRooms(grid);
            analysis.put("specialRooms", specialRooms);
            
            // Count puzzles and traps
            analysis.put("puzzleCount", grid.getPuzzles().size());
            analysis.put("trapCount", grid.getTraps().size());
            
            // Count loot containers
            analysis.put("lootCount", grid.getLoot().size());
            
            // Find NPCs
            List<Entity> npcs = grid.getEntities().values().stream()
                .filter(e -> e.getType().contains("npc") || e.getType().contains("merchant") || 
                            e.getType().contains("prisoner") || e.getType().contains("guide"))
                .collect(Collectors.toList());
            analysis.put("npcs", npcs);
        }
        
        return analysis;
    }
    
    /**
     * Identify special rooms (boss rooms, treasure rooms, etc.)
     */
    private List<Room> identifySpecialRooms(Grid grid) {
        List<Room> specialRooms = new ArrayList<>();
        
        for (Room room : grid.getRooms().values()) {
            // Check if room contains boss
            boolean hasBoss = grid.getEntities().entrySet().stream()
                .anyMatch(entry -> {
                    Position pos = entry.getKey();
                    Entity entity = entry.getValue();
                    return room.getPositions().contains(pos) && 
                           (entity.getType().contains("boss") || entity.getType().contains("lord"));
                });
            
            // Check if room has significant loot
            long lootCount = grid.getLoot().keySet().stream()
                .filter(pos -> room.getPositions().contains(pos))
                .count();
            
            // Check for puzzles
            long puzzleCount = grid.getPuzzles().keySet().stream()
                .filter(pos -> room.getPositions().contains(pos))
                .count();
            
            if (hasBoss || lootCount >= 2 || puzzleCount >= 1) {
                specialRooms.add(room);
            }
        }
        
        return specialRooms;
    }
    
    /**
     * Generate a main quest based on analysis
     */
    private Map<String, Object> generateMainQuest(Map<String, Object> analysis) {
        Map<String, Object> quest = new HashMap<>();
        String questId = "QUEST_MAIN_" + UUID.randomUUID().toString().substring(0, 8);
        quest.put("id", questId);
        quest.put("type", "main");
        quest.put("status", "active");
        quest.put("priority", 1);
        
        // Select appropriate template based on content
        QuestTemplate template = selectMainQuestTemplate(analysis);
        if (template == null) {
            // Create a generic main quest if no template fits
            template = createGenericMainQuest(analysis);
        }
        
        // Generate quest from template
        Map<String, Object> questData = template.generateInstance(analysis);
        quest.putAll(questData);
        
        // Generate objectives
        List<Map<String, Object>> objectives = generateObjectivesFromTemplate(template, analysis);
        quest.put("objectives", objectives);
        
        return quest;
    }
    
    /**
     * Generate a side quest based on analysis
     */
    private Map<String, Object> generateSideQuest(Map<String, Object> analysis) {
        Map<String, Object> quest = new HashMap<>();
        String questId = "QUEST_SIDE_" + UUID.randomUUID().toString().substring(0, 8);
        quest.put("id", questId);
        quest.put("type", "side");
        quest.put("status", "available");
        quest.put("priority", 2);
        
        // Select side quest template
        QuestTemplate template = selectSideQuestTemplate(analysis);
        if (template == null) {
            return null; // No suitable side quest
        }
        
        // Generate quest from template
        Map<String, Object> questData = template.generateInstance(analysis);
        quest.putAll(questData);
        
        // Generate objectives
        List<Map<String, Object>> objectives = generateObjectivesFromTemplate(template, analysis);
        quest.put("objectives", objectives);
        
        return quest;
    }
    
    /**
     * Select appropriate main quest template
     */
    private QuestTemplate selectMainQuestTemplate(Map<String, Object> analysis) {
        List<Entity> bosses = (List<Entity>) analysis.get("bosses");
        List<Entity> npcs = (List<Entity>) analysis.get("npcs");
        
        // If there's a boss, prioritize boss quest
        if (bosses != null && !bosses.isEmpty()) {
            return questTemplates.stream()
                .filter(t -> t.getId().equals("main_boss"))
                .findFirst()
                .orElse(null);
        }
        
        // If there are NPCs that could be prisoners, use rescue quest
        if (npcs != null && npcs.stream().anyMatch(npc -> npc.getType().contains("prisoner"))) {
            return questTemplates.stream()
                .filter(t -> t.getId().equals("main_rescue"))
                .findFirst()
                .orElse(null);
        }
        
        // Default to artifact quest
        return questTemplates.stream()
            .filter(t -> t.getId().equals("main_artifact"))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Select appropriate side quest template
     */
    private QuestTemplate selectSideQuestTemplate(Map<String, Object> analysis) {
        Map<String, Integer> entityCounts = (Map<String, Integer>) analysis.get("entityCounts");
        Integer lootCount = (Integer) analysis.get("lootCount");
        
        List<QuestTemplate> sideTemplates = questTemplates.stream()
            .filter(t -> t.getType().equals("side"))
            .collect(Collectors.toList());
        
        if (sideTemplates.isEmpty()) {
            return null;
        }
        
        // Prefer clear quest if many enemies
        if (entityCounts != null && entityCounts.values().stream().mapToInt(Integer::intValue).sum() > 10) {
            return sideTemplates.stream()
                .filter(t -> t.getCategory().equals("kill"))
                .findFirst()
                .orElse(sideTemplates.get(random.nextInt(sideTemplates.size())));
        }
        
        // Prefer treasure quest if loot available
        if (lootCount != null && lootCount > 3) {
            return sideTemplates.stream()
                .filter(t -> t.getCategory().equals("exploration"))
                .findFirst()
                .orElse(sideTemplates.get(random.nextInt(sideTemplates.size())));
        }
        
        return sideTemplates.get(random.nextInt(sideTemplates.size()));
    }
    
    /**
     * Create a generic main quest if no template fits
     */
    private QuestTemplate createGenericMainQuest(Map<String, Object> analysis) {
        QuestTemplate quest = new QuestTemplate("generic_main", "Complete the Dungeon", "main", "exploration");
        quest.setDifficulty(5);
        
        // Add exploration objective
        QuestTemplate.ObjectiveTemplate explore = new QuestTemplate.ObjectiveTemplate("exploration", 1);
        explore.getParameters().put("description", "Explore all rooms");
        quest.addObjectiveTemplate(explore);
        
        // Add combat objective if enemies exist
        Map<String, Integer> entityCounts = (Map<String, Integer>) analysis.get("entityCounts");
        if (entityCounts != null && !entityCounts.isEmpty()) {
            QuestTemplate.ObjectiveTemplate combat = new QuestTemplate.ObjectiveTemplate("kill", 2);
            combat.getParameters().put("description", "Defeat all enemies");
            quest.addObjectiveTemplate(combat);
        }
        
        return quest;
    }
    
    /**
     * Generate objectives from template
     */
    private List<Map<String, Object>> generateObjectivesFromTemplate(QuestTemplate template, Map<String, Object> analysis) {
        List<Map<String, Object>> objectives = new ArrayList<>();
        
        for (QuestTemplate.ObjectiveTemplate objTemplate : template.getObjectiveTemplates()) {
            Map<String, Object> objective = new HashMap<>();
            String objId = "OBJ_" + UUID.randomUUID().toString().substring(0, 8);
            objective.put("id", objId);
            objective.put("type", objTemplate.getType());
            objective.put("status", "pending");
            objective.put("optional", objTemplate.isOptional());
            objective.put("orderIndex", objTemplate.getOrderIndex());
            
            // Copy parameters
            objective.putAll(objTemplate.getParameters());
            
            // Set specific targets based on analysis
            setObjectiveTargets(objective, analysis);
            
            objectives.add(objective);
        }
        
        return objectives;
    }
    
    /**
     * Set specific targets for objectives based on grid content
     */
    private void setObjectiveTargets(Map<String, Object> objective, Map<String, Object> analysis) {
        String type = (String) objective.get("type");
        
        switch (type) {
            case "kill":
                List<Entity> bosses = (List<Entity>) analysis.get("bosses");
                if (bosses != null && !bosses.isEmpty() && objective.get("target").equals("boss")) {
                    Entity boss = bosses.get(0);
                    objective.put("targetEntity", boss.getId());
                    objective.put("targetName", boss.getName());
                }
                break;
                
            case "reach":
                List<Room> specialRooms = (List<Room>) analysis.get("specialRooms");
                if (specialRooms != null && !specialRooms.isEmpty()) {
                    Room targetRoom = specialRooms.get(random.nextInt(specialRooms.size()));
                    objective.put("targetRoom", targetRoom.getId());
                }
                break;
                
            case "escort":
                List<Entity> npcs = (List<Entity>) analysis.get("npcs");
                if (npcs != null && !npcs.isEmpty()) {
                    Entity npc = npcs.get(0);
                    objective.put("targetNPC", npc.getId());
                    objective.put("npcName", npc.getName());
                }
                break;
        }
    }
    
    /**
     * Link related quests together
     */
    private void linkQuests(List<Map<String, Object>> quests) {
        // Find main quest
        Map<String, Object> mainQuest = quests.stream()
            .filter(q -> "main".equals(q.get("type")))
            .findFirst()
            .orElse(null);
        
        if (mainQuest != null) {
            // Link side quests to main quest
            for (Map<String, Object> quest : quests) {
                if ("side".equals(quest.get("type"))) {
                    quest.put("parentQuest", mainQuest.get("id"));
                }
            }
        }
    }
    
    /**
     * Place quest objectives on the grid
     */
    private void placeQuestObjectives(List<Map<String, Object>> quests, Map<String, Object> gridContext) {
        Grid grid = (Grid) gridContext.get("grid");
        if (grid == null) return;
        
        for (Map<String, Object> quest : quests) {
            List<Map<String, Object>> objectives = (List<Map<String, Object>>) quest.get("objectives");
            if (objectives == null) continue;
            
            for (Map<String, Object> objective : objectives) {
                Position position = determineObjectivePosition(objective, grid);
                if (position != null) {
                    objective.put("position", position);
                    objective.put("gridX", position.getX());
                    objective.put("gridY", position.getY());
                }
            }
        }
    }
    
    /**
     * Determine position for an objective
     */
    private Position determineObjectivePosition(Map<String, Object> objective, Grid grid) {
        String type = (String) objective.get("type");
        
        switch (type) {
            case "kill":
                String targetEntity = (String) objective.get("targetEntity");
                if (targetEntity != null) {
                    // Find entity position
                    return grid.getEntities().entrySet().stream()
                        .filter(e -> e.getValue().getId().equals(targetEntity))
                        .map(Map.Entry::getKey)
                        .findFirst()
                        .orElse(null);
                }
                break;
                
            case "reach":
                String targetRoom = (String) objective.get("targetRoom");
                if (targetRoom != null) {
                    Room room = grid.getRooms().get(targetRoom);
                    if (room != null) {
                        return room.getCenterPosition();
                    }
                }
                break;
                
            case "collect":
                // Find a loot container position
                if (!grid.getLoot().isEmpty()) {
                    List<Position> lootPositions = new ArrayList<>(grid.getLoot().keySet());
                    return lootPositions.get(random.nextInt(lootPositions.size()));
                }
                break;
        }
        
        return null;
    }
    
    // Getters and setters
    public List<QuestTemplate> getQuestTemplates() {
        return questTemplates;
    }
    
    public void addQuestTemplate(QuestTemplate template) {
        questTemplates.add(template);
    }
    
    public Map<String, Object> getGenerationContext() {
        return generationContext;
    }
}
