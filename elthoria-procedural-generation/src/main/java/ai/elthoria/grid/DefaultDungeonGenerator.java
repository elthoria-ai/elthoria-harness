package ai.elthoria.grid;

import ai.elthoria.grid.difficulty.CRDistributionStrategy;
import ai.elthoria.grid.difficulty.CRStatCalculator;
import ai.elthoria.grid.difficulty.EntityBudgetCalculator;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.quest.Quest;
import ai.elthoria.grid.quest.QuestGenerator;
import ai.elthoria.grid.quest.QuestObjective;
import ai.elthoria.grid.story.StoryContext;
import ai.elthoria.grid.story.StoryElement;
import ai.elthoria.grid.story.StoryGenerator;
import ai.elthoria.grid.themes.*;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.themes.*;


import java.util.*;
import java.util.stream.Collectors;

/**
 * Default dungeon generator that creates a simple room-and-corridor layout.
 * Includes checks and connections for isolated rooms and regions.
 */
public class DefaultDungeonGenerator implements IGridGenerator {
    protected int width;
    protected int height;
    protected long seed;
    protected Random random;
    protected Map<String, Object> parameters;

    // Default parameters
    protected int minRoomSize = 3;
    protected int maxRoomSize = 8;
    protected int maxRooms = 10;
    protected boolean allowRoomOverlap = false;
    protected int passageWidth = 1; // Default width for standard corridors

    // Default element counts
    protected int numTraps = 3;
    protected int numPuzzles = 2;
    protected int numEntities = 5;
    protected int numLoot = 3;
    protected int numPassages = 2; // For additional/secret passages
    protected int numObstacles = 2;

    protected int numMagicalFeatures = 2;
    protected int numNaturalFeatures = 3;
    protected int numResourceNodes = 3;

    // Position management
    protected RoomPositionManager positionManager;

    // CR-based entity generation
    protected CRDistributionStrategy crDistribution;
    protected EntityBudgetCalculator entityBudget;
    protected int partyLevel = 5; // Default party level
    protected int partySize = 4; // Default party size

    // Story and Quest generation
    protected StoryGenerator storyGenerator;
    protected QuestGenerator questGenerator;
    protected StoryContext storyContext;

    // Theme-based generation
    protected ThemeGeneratorFacade themeGenerator;
    protected ThemeConfiguration themeConfig;
    protected String biome = "dungeon";
    protected Map<String, Object> storyContextMap;
    protected String requestedTheme;
    protected boolean generateStory = true;
    protected boolean generateQuests = true;



    // Default element types
    protected final String[] trapTypes = {"spike", "pit", "fire", "poison", "arrow", "falling"};
    protected final String[] puzzleTypes = {"riddle", "lock", "code", "magic", "pattern", "pressure"};
    // NPC types (non-combatants only) - kept for backwards compatibility
    protected final String[] npcTypes = {
            "villager", "merchant", "blacksmith", "alchemist", "sage",
            "noble", "child", "elder", "priest", "wizard", "bard",
            "questgiver", "guide", "refugee", "prisoner", "traveler"
    };

    /**
     * Generate themed NPCs instead of generic ones
     */
    protected void placeThemedNPCs(Grid grid, char[][] cells, List<Position> availablePositions, int count) {
        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        List<Position> candidates = availablePositions.stream()
                .filter(p -> !usedPositions.contains(p))
                .collect(Collectors.toList());

        Collections.shuffle(candidates, random);

        int npcsPlaced = 0;
        NPCArchetype[] friendlyArchetypes = {
            NPCArchetype.MERCHANT, NPCArchetype.SCHOLAR, NPCArchetype.GUIDE,
            NPCArchetype.HEALER, NPCArchetype.QUEST_GIVER
        };

        for (int i = 0; i < count && npcsPlaced < candidates.size(); i++) {
            Position pos = candidates.get(npcsPlaced);

            // Select random friendly archetype
            NPCArchetype archetype = friendlyArchetypes[random.nextInt(friendlyArchetypes.length)];
            NPCThemeGenerator.NPCProfile npcProfile = themeGenerator.generateNPC(archetype, themeConfig);

            String npcId = "npc_" + (grid.getEntities().size() + 1);
            Entity npcEntity = new Entity(npcId, "npc", npcProfile.getName());
            npcEntity.setSymbol('N');
            npcEntity.addProperty("archetype", archetype.getDisplayName());
            npcEntity.addProperty("personality", npcProfile.getPersonality().getDisplayName());
            npcEntity.addProperty("motivation", npcProfile.getMotivation().getDisplayName());
            npcEntity.addProperty("backstory", npcProfile.getBackstory());
            npcEntity.addProperty("dialogue_hook", npcProfile.getDialogueHook());

            grid.addEntity(pos, npcEntity);
            npcsPlaced++;
        }

        System.out.println("Placed " + npcsPlaced + " themed NPCs.");
    }

    // CR-based entity generation (monsters use numeric CRs, not race types)
    // Symbols: '0'-'9' represent CR tiers, 'N' for NPCs

    // Resource node types
    protected final String[] resourceTypes = {
            "metal_ore", "herbs", "gems", "woodpile", "water_source",
            "magic_crystal", "fossil", "food_source", "enchanted_material"
    };

    // Magical feature types
    protected final String[] magicalFeatureTypes = {
            "arcane_rune", "sacred_shrine", "corrupted_area", "magic_circle",
            "planar_gate", "ley_line", "summoning_circle", "teleportation_pad"
    };

    // Natural feature types
    protected final String[] naturalFeatureTypes = {
            "vegetation", "rock_formation", "chasm", "bridge", "slope",
            "alcove", "pillar", "ledge", "stalactite", "stalagmite"
    };

    protected final String[] obstacleTypes = {"table", "bed", "bookshelf", "chest", "chair", "desk", "statue", "altar"};



    public DefaultDungeonGenerator(int width, int height, long seed, Map<String, Object> parameters) {
        this.width = width;
        this.height = height;
        this.seed = seed;
        this.random = new Random(seed);
        this.parameters = parameters;

        // Initialize story and quest generators with same seed for consistency
        this.storyGenerator = new StoryGenerator(seed);
        this.questGenerator = new QuestGenerator(seed);

// Initialize story and quest generators with same seed for consistency
        this.storyGenerator = new StoryGenerator(seed);
        this.questGenerator = new QuestGenerator(seed);

        // Initialize theme generator
        this.themeGenerator = new ThemeGeneratorFacade(seed);

        // Initialize theme configuration from parameters or use default
        initializeThemeConfiguration();
        // Override defaults with any provided parameters
        if (parameters.containsKey("minRoomSize")) {
            this.minRoomSize = Integer.parseInt(parameters.get("minRoomSize").toString());
        }
        if (parameters.containsKey("maxRoomSize")) {
            this.maxRoomSize = Integer.parseInt(parameters.get("maxRoomSize").toString());
        }
        if (parameters.containsKey("maxRooms")) {
            this.maxRooms = Integer.parseInt(parameters.get("maxRooms").toString());
        }
        if (parameters.containsKey("allowRoomOverlap")) {
            this.allowRoomOverlap = Boolean.valueOf(parameters.get("allowRoomOverlap").toString());
        }
        if (parameters.containsKey("passageWidth")) {
            this.passageWidth = Integer.parseInt(parameters.get("passageWidth").toString());
            if (this.passageWidth < 1) this.passageWidth = 1;
            if (this.passageWidth > 3) this.passageWidth = 3;
        }
        if (parameters.containsKey("numTraps")) {
            this.numTraps = Integer.parseInt(parameters.get("numTraps").toString());
        }
        if (parameters.containsKey("numPuzzles")) {
            this.numPuzzles = Integer.parseInt(parameters.get("numPuzzles").toString());
        }
        if (parameters.containsKey("numEntities")) {
            this.numEntities = Integer.parseInt(parameters.get("numEntities").toString());
        }
        if (parameters.containsKey("numLoot")) {
            this.numLoot = Integer.parseInt(parameters.get("numLoot").toString());
        }
        if (parameters.containsKey("numPassages")) {
            this.numPassages = Integer.parseInt(parameters.get("numPassages").toString());
        }
        if (parameters.containsKey("numObstacles")) {
            this.numObstacles = Integer.parseInt(parameters.get("numObstacles").toString());
        }

        if (parameters.containsKey("numMagicalFeatures")) {
            this.numMagicalFeatures = Integer.parseInt(parameters.get("numMagicalFeatures").toString());
        } else {
            this.numMagicalFeatures = 2; // Default value
        }

        if (parameters.containsKey("numNaturalFeatures")) {
            this.numNaturalFeatures = Integer.parseInt(parameters.get("numNaturalFeatures").toString());
        } else {
            this.numNaturalFeatures = 3; // Default value
        }

        if (parameters.containsKey("numResourceNodes")) {
            this.numResourceNodes = Integer.parseInt(parameters.get("numResourceNodes").toString());
        } else {
            this.numResourceNodes = 3; // Default value
        }
        if (parameters.containsKey("numMagicalFeatures")) {
            this.numMagicalFeatures = Integer.parseInt(parameters.get("numMagicalFeatures").toString());
        } else {
            this.numMagicalFeatures = 2; // Default value
        }

        if (parameters.containsKey("numNaturalFeatures")) {
            this.numNaturalFeatures = Integer.parseInt(parameters.get("numNaturalFeatures").toString());
        } else {
            this.numNaturalFeatures = 3; // Default value
        }

        if (parameters.containsKey("numResourceNodes")) {
            this.numResourceNodes = Integer.parseInt(parameters.get("numResourceNodes").toString());
        } else {
            this.numResourceNodes = 3; // Default value
        }

        // Party configuration for CR distribution
        if (parameters.containsKey("partyLevel")) {
            this.partyLevel = Integer.parseInt(parameters.get("partyLevel").toString());
        }
        if (parameters.containsKey("partySize")) {
            this.partySize = Integer.parseInt(parameters.get("partySize").toString());
        }

        // Initialize CR distribution strategy
        String difficultyStr = parameters.containsKey("difficulty") ?
                parameters.get("difficulty").toString() : "medium";
        this.crDistribution = new CRDistributionStrategy(random, partyLevel, difficultyStr, width, height);
        this.entityBudget = new EntityBudgetCalculator(partySize, partyLevel, difficultyStr);

        // Story and quest parameters
        if (parameters.containsKey("generateStory")) {
            this.generateStory = Boolean.valueOf(parameters.get("generateStory").toString());
        }
        if (parameters.containsKey("generateQuests")) {
            this.generateQuests = Boolean.valueOf(parameters.get("generateQuests").toString());
        }
        if (parameters.containsKey("storyTheme")) {
            this.requestedTheme = parameters.get("storyTheme").toString();
        }
        if (parameters.containsKey("biome")) {
            this.biome = parameters.get("biome").toString();
        }
    }



    /**
     * Initialize theme configuration from parameters
     */
    protected void initializeThemeConfiguration() {
        if (parameters.containsKey("themePreset")) {
            String preset = parameters.get("themePreset").toString();
            this.themeConfig = ThemeGeneratorFacade.createPresetTheme(preset);
        } else if (parameters.containsKey("primaryTheme")) {
            String primaryThemeName = parameters.get("primaryTheme").toString();
            ThemeCategory primaryTheme = ThemeCategory.valueOf(primaryThemeName.toUpperCase());
            this.themeConfig = new ThemeConfiguration(primaryTheme);

            // Add secondary themes if specified
            if (parameters.containsKey("secondaryThemes")) {
                String[] secondaryThemeNames = parameters.get("secondaryThemes").toString().split(",");
                for (String themeName : secondaryThemeNames) {
                    try {
                        ThemeCategory secondary = ThemeCategory.valueOf(themeName.trim().toUpperCase());
                        this.themeConfig.addSecondaryTheme(secondary);
                    } catch (IllegalArgumentException e) {
                        System.out.println("Warning: Invalid secondary theme: " + themeName);
                    }
                }
            }

            // Set intensity if specified
            if (parameters.containsKey("themeIntensity")) {
                int intensity = Integer.parseInt(parameters.get("themeIntensity").toString());
                this.themeConfig.setIntensity(intensity);
            }
        } else {
            // Default: generic dungeon theme based on biome
            this.themeConfig = getDefaultThemeForBiome(biome);
        }

        System.out.println("Initialized theme: " + themeConfig);
    }

    /**
     * Get default theme based on biome
     */
    protected ThemeConfiguration getDefaultThemeForBiome(String biome) {
        switch (biome.toLowerCase()) {
            case "crypt":
            case "tomb":
            case "necropolis":
                return ThemeGeneratorFacade.createPresetTheme("tomb");
            case "cave":
            case "cavern":
                return ThemeGeneratorFacade.createPresetTheme("caves");
            case "castle":
            case "fortress":
                return ThemeGeneratorFacade.createPresetTheme("fortress");
            case "tower":
                return ThemeGeneratorFacade.createPresetTheme("tower");
            case "temple":
            case "shrine":
                return ThemeGeneratorFacade.createPresetTheme("temple");
            case "mine":
                return ThemeGeneratorFacade.createPresetTheme("mine");
            default:
                return new ThemeConfiguration(ThemeCategory.STONE)
                    .addSecondaryTheme(ThemeCategory.TIME)
                    .setIntensity(5);
        }
    }

    /**
     * Generates story context for the dungeon before room generation
     */
    protected void generateStoryContext(Grid grid) {
        System.out.println("Generating story context...");

        int numStoryElements = parameters.containsKey("numStoryElements") ?
                Integer.parseInt(parameters.get("numStoryElements").toString()) : 5;

        // Build context for story generation
        Map<String, Object> gridContext = new HashMap<>();
        gridContext.put("grid", grid);
        gridContext.put("width", width);
        gridContext.put("height", height);
        gridContext.put("roomCount", maxRooms);

        // Generate the story context
        storyContextMap = storyGenerator.generateStoryContext(gridContext, biome, requestedTheme, numStoryElements);

        if (storyContextMap != null) {
            System.out.println("Story theme: " + storyContextMap.get("theme"));
            System.out.println("Main conflict: " + storyContextMap.get("conflict"));

            // Create StoryContext object from the map
            StoryContext storyContext =
                    new StoryContext((String)storyContextMap.get("theme"));

            storyContext.setSetting(biome);
            storyContext.setMainConflict((String)storyContextMap.get("conflict"));

            // Add narrative beats
            List<Map<String, Object>> storyBeats = (List<Map<String, Object>>) storyContextMap.get("storyBeats");
            if (storyBeats != null) {
                for (Map<String, Object> beat : storyBeats) {
                    storyContext.addNarrativeBeat((String)beat.get("description"));
                }
            }

            // Add story elements
            List<Map<String, Object>> elements = (List<Map<String, Object>>) storyContextMap.get("elements");
            if (elements != null) {
                for (Map<String, Object> elem : elements) {
                    String elemId = (String) elem.get("id");
                    String elemTitle = (String) elem.get("title");
                    String elemType = (String) elem.get("type");

                    // Map string type to ElementType enum
                    StoryElement.ElementType elementType =
                            StoryElement.ElementType.EVENT;

                    if ("LORE".equals(elemType)) {
                        elementType = StoryElement.ElementType.ENVIRONMENTAL;
                    }

                    StoryElement storyElement =
                            new StoryElement(elemId, elemTitle, elementType);
                    storyElement.setDescription((String) elem.get("content"));
                    storyContext.addStoryElement(storyElement);
                }
            }

            // Generate and set narrative text
            String narrative = storyGenerator.generateNarrative(storyContextMap);
            storyContext.addProperty("narrative", narrative);

            grid.setStoryContext(storyContext);
            grid.setNarrative(narrative);
        }
    }

    /**
     * Integrates story elements into the dungeon after basic generation
     */
    protected void integrateStoryElements(Grid grid, char[][] cells, List<Position> floorPositions) {
        if (storyContextMap == null) return;

        System.out.println("Integrating story elements...");

        // Place story-specific NPCs
        placeStoryNPCs(grid, cells, floorPositions);

        // Enhance existing entities based on story theme
        enhanceEntitiesForStory(grid);
    }

    /**
     * Places NPCs from the story context
     */
    protected void placeStoryNPCs(Grid grid, char[][] cells, List<Position> availablePositions) {
        List<Map<String, Object>> storyNPCs = (List<Map<String, Object>>) storyContextMap.get("storyNPCs");
        if (storyNPCs == null || storyNPCs.isEmpty()) return;

        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        List<Position> candidates = availablePositions.stream()
                .filter(p -> !usedPositions.contains(p))
                .collect(Collectors.toList());

        Collections.shuffle(candidates, random);

        int npcsPlaced = 0;
        for (Map<String, Object> npcData : storyNPCs) {
            if (npcsPlaced >= candidates.size() || npcsPlaced >= 3) break;

            Position pos = candidates.get(npcsPlaced);
            String npcId = (String) npcData.get("id");
            String npcRole = (String) npcData.get("role");

            // Use theme generator to create richer NPC
            NPCArchetype archetype = selectNPCArchetypeForRole(npcRole);
            NPCThemeGenerator.NPCProfile npcProfile = themeGenerator.generateNPC(archetype, themeConfig);

            Entity npcEntity = new Entity(npcId, "npc_" + npcRole, npcProfile.getName());
            npcEntity.setSymbol('N');
            npcEntity.addProperty("story_role", npcRole);
            npcEntity.addProperty("personality", npcProfile.getPersonality().getDisplayName());
            npcEntity.addProperty("motivation", npcProfile.getMotivation().getDisplayName());
            npcEntity.addProperty("backstory", npcProfile.getBackstory());
            npcEntity.addProperty("dialogue_hook", npcProfile.getDialogueHook());

            // Add secrets if any
            if (!npcProfile.getSecrets().isEmpty()) {
                for (int i = 0; i < npcProfile.getSecrets().size(); i++) {
                    npcEntity.addProperty("secret_" + i, npcProfile.getSecrets().get(i));
                }
            }

            grid.addEntity(pos, npcEntity);
            npcsPlaced++;
        }

        System.out.println("Placed " + npcsPlaced + " themed story NPCs.");
    }

    /**
     * Select appropriate NPC archetype for story role
     */
    protected NPCArchetype selectNPCArchetypeForRole(String role) {
        switch (role.toLowerCase()) {
            case "merchant": return NPCArchetype.MERCHANT;
            case "prisoner": return NPCArchetype.PRISONER;
            case "guide": return NPCArchetype.GUIDE;
            case "scholar": return NPCArchetype.SCHOLAR;
            case "traitor": return NPCArchetype.TRAITOR;
            case "guard": return NPCArchetype.GUARD;
            case "questgiver": return NPCArchetype.QUEST_GIVER;
            default: return NPCArchetype.WANDERER;
        }
    }

    /**
     * Enhances existing entities based on story theme
     */
    protected void enhanceEntitiesForStory(Grid grid) {
        if (storyContextMap == null) return;

        String theme = (String) storyContextMap.get("theme");
        if (theme == null) return;

        StoryContext storyContext = grid.getStoryContext();
        if (storyContext == null) return;

        // Enhance entities with story flavor (doesn't change CR, just adds flavor)
        int enhanced = 0;
        for (Entity entity : grid.getEntities().values()) {
            if (enhanced >= 3) break;

            // Skip NPCs and already enhanced entities
            if (entity.isNPC() || entity.getProperties().containsKey("story_role")) continue;

            // Add story-themed properties to monsters
            if (entity.isMonster() && random.nextDouble() < 0.3) {
                entity.addProperty("story_enhanced", "true");
                entity.addProperty("story_theme", theme);

                // Update entity name in stat block to reflect theme
                if (entity.getStatBlock() != null) {
                    String themedName = theme + " " + entity.getStatBlock().getName();
                    entity.getStatBlock().setName(themedName);
                    entity.setName(themedName);
                }

                enhanced++;
            }
        }

        System.out.println("Enhanced " + enhanced + " entities with story theme.");
    }

    /**
     * Generates and integrates quests based on dungeon content
     */
    protected void generateAndIntegrateQuests(Grid grid) {
        System.out.println("Generating themed quests...");

        // Determine quest count based on dungeon size
        int questCount = Math.min(5, Math.max(2, grid.getRooms().size() / 3));

        // Generate main quest
        QuestThemeGenerator.QuestProfile mainQuestProfile = themeGenerator.generateQuest(
            QuestArchetype.ARTIFACT_RECOVERY,
            themeConfig,
            partyLevel
        );
        Quest mainQuest = createQuestFromProfile(mainQuestProfile, "MAIN_QUEST", Quest.QuestType.EXPLORE);
        grid.addQuest(mainQuest);

        // Generate side quests
        for (int i = 1; i < questCount; i++) {
            QuestThemeGenerator.QuestProfile sideQuestProfile = themeGenerator.generateRandomQuest(
                themeConfig,
                Math.max(1, partyLevel - 2)
            );
            Quest sideQuest = createQuestFromProfile(sideQuestProfile, "SIDE_QUEST_" + i, Quest.QuestType.COLLECTION);
            grid.addQuest(sideQuest);
        }

        System.out.println("Generated " + questCount + " themed quests.");
    }

    /**
     * Create Quest object from themed quest profile
     */
    protected Quest createQuestFromProfile(QuestThemeGenerator.QuestProfile profile, String questId, Quest.QuestType fallbackType) {
        Quest quest = new Quest(questId, profile.getName(), fallbackType);
        quest.setDescription(profile.getDescription());
        quest.setDifficultyRating(profile.getDifficultyLevel());
        quest.setRecommendedLevel(Math.max(1, profile.getDifficultyLevel() / 2));

        // Add objectives
        int objIndex = 0;
        for (String objectiveDesc : profile.getObjectives()) {
            String objId = questId + "_OBJ_" + objIndex;
            QuestObjective objective = new QuestObjective(
                objId,
                objectiveDesc,
                QuestObjective.ObjectiveType.REACH_LOCATION
            );
            quest.addObjective(objective);
            objIndex++;
        }

        // Add rewards
        quest.setRewards(profile.getRewards());

        // Add complications as properties
        if (!profile.getComplications().isEmpty()) {
            for (int i = 0; i < profile.getComplications().size(); i++) {
                quest.addProperty("complication_" + i, profile.getComplications().get(i).getDisplayName());
            }
        }

        return quest;
    }

    /**
     * Creates a Quest object from quest data map
     */
    protected Quest createQuestFromData(Map<String, Object> questData) {
        String id = (String) questData.get("id");
        String name = (String) questData.getOrDefault("name", "Unknown Quest");
        String category = (String) questData.getOrDefault("category", "exploration");

        // Map category to QuestType enum
        Quest.QuestType questType = Quest.QuestType.EXPLORE;
        switch (category.toLowerCase()) {
            case "kill": questType = Quest.QuestType.KILL; break;
            case "collect": questType = Quest.QuestType.COLLECTION; break;
            case "escort": questType = Quest.QuestType.ESCORT; break;
            case "puzzle": questType = Quest.QuestType.PUZZLE; break;
            case "survival": questType = Quest.QuestType.SURVIVAL; break;
            case "boss": questType = Quest.QuestType.BOSS; break;
        }

        Quest quest = new Quest(id, name, questType);
        quest.setDescription((String) questData.getOrDefault("description", "Complete this quest"));

        // Set difficulty
        Integer difficulty = (Integer) questData.get("difficulty");
        if (difficulty != null) {
            quest.setDifficultyRating(difficulty);
            quest.setRecommendedLevel(Math.max(1, difficulty / 2));
        }

        // Add objectives
        List<Map<String, Object>> objectives = (List<Map<String, Object>>) questData.get("objectives");
        if (objectives != null) {
            for (Map<String, Object> objData : objectives) {
                QuestObjective objective = createObjectiveFromData(objData);
                quest.addObjective(objective);
            }
        }

        // Add rewards
        Map<String, Object> rewards = (Map<String, Object>) questData.get("rewards");
        if (rewards != null) {
            quest.setRewards(rewards);
        }

        return quest;
    }

    /**
     * Creates a QuestObjective from data map
     */
    protected QuestObjective createObjectiveFromData(Map<String, Object> objData) {
        String id = (String) objData.get("id");
        String description = (String) objData.getOrDefault("description", "Complete objective");
        String type = (String) objData.get("type");

        // Map string type to ObjectiveType enum
        QuestObjective.ObjectiveType objectiveType = QuestObjective.ObjectiveType.REACH_LOCATION;
        switch (type) {
            case "kill": objectiveType = QuestObjective.ObjectiveType.KILL_ENTITY; break;
            case "collect": objectiveType = QuestObjective.ObjectiveType.COLLECT_ITEM; break;
            case "reach": objectiveType = QuestObjective.ObjectiveType.REACH_LOCATION; break;
            case "interact": objectiveType = QuestObjective.ObjectiveType.INTERACT_OBJECT; break;
            case "puzzle": objectiveType = QuestObjective.ObjectiveType.SOLVE_PUZZLE; break;
            case "escort": objectiveType = QuestObjective.ObjectiveType.ESCORT_NPC; break;
            case "discover": objectiveType = QuestObjective.ObjectiveType.DISCOVER_SECRET; break;
        }

        QuestObjective objective = new QuestObjective(id, description, objectiveType);

        // Set target
        String target = (String) objData.get("target");
        if (target != null) {
            objective.setTargetId(target);
        }

        // Set count
        Integer count = (Integer) objData.get("count");
        if (count != null) {
            objective.setRequiredCount(count);
        }

        // Set position if available
        Position pos = (Position) objData.get("position");
        if (pos != null) {
            objective.setTargetPosition(pos);
        }

        return objective;
    }
    /**
     * Enhanced generate method with simplified and improved connectivity strategies,
     * including check and connection for isolated rooms.
     */
    @Override
    public Grid generate() {
        // Initialize grid with walls
        char[][] cells = new char[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(cells[y], '#');
        }
        Grid grid = new Grid(cells);

        // Initialize position manager for consistent room tracking
        this.positionManager = new RoomPositionManager(grid, parameters.containsKey("debug"));

        // Handle story mode configuration
        String storyMode = parameters.containsKey("storyMode") ? parameters.get("storyMode").toString() : "none";
        if ("generate".equals(storyMode)) {
            // Auto-generate story
            generateStoryContext(grid);
        } else if ("custom".equals(storyMode) && parameters.containsKey("customStoryContext")) {
            // Use custom story context
            StoryContext customStory =
                    (StoryContext) parameters.get("customStoryContext");
            grid.setStoryContext(customStory);
            if (customStory.getProperties() != null && customStory.getProperties().containsKey("narrative")) {
                grid.setNarrative(customStory.getProperty("narrative"));
            }
            storyContextMap = new HashMap<>(); // Initialize for compatibility with other methods
            storyContextMap.put("theme", customStory.getTheme());
            storyContextMap.put("conflict", customStory.getMainConflict());
        }

        List<Room> createdRooms = new ArrayList<>(); // Local list tracking rooms created in this generator instance
        List<Position> roomCenters = new ArrayList<>();
        Set<Position> floorPositionSet = new HashSet<>(); // Master set of all floor tiles

        // --- ROOM PLACEMENT ---
        boolean isWideGrid = width > height * 1.5;
        boolean isNarrowGrid = width < height * 0.8 || width < 15;

        int maxRoomWidth = isNarrowGrid ? Math.min(maxRoomSize, width / 2) : maxRoomSize;
        int maxRoomHeight = isWideGrid ? Math.min(maxRoomSize, height / 2) : maxRoomSize;
        maxRoomWidth = Math.max(minRoomSize, maxRoomWidth);
        maxRoomHeight = Math.max(minRoomSize, maxRoomHeight);

        // Adjust maxRooms based on grid size to avoid excessive density
        int adjustedMaxRooms = Math.min(maxRooms, (width * height) / (minRoomSize * minRoomSize * 4));
        adjustedMaxRooms = Math.max(adjustedMaxRooms, 2); // Ensure at least 2 rooms if possible

        int roomPlacementAttempts = 0;
        int maxRoomPlacementAttempts = adjustedMaxRooms * 30; // Increased attempts for better packing

        System.out.println("Attempting to place up to " + adjustedMaxRooms + " rooms...");

        while (createdRooms.size() < adjustedMaxRooms && roomPlacementAttempts < maxRoomPlacementAttempts) {
            roomPlacementAttempts++;

            // Determine room size
            int currentMaxW = Math.max(minRoomSize, maxRoomWidth);
            int currentMaxH = Math.max(minRoomSize, maxRoomHeight);
            int widthRange = Math.max(0, currentMaxW - minRoomSize);
            int heightRange = Math.max(0, currentMaxH - minRoomSize);
            int roomWidth = minRoomSize + (widthRange > 0 ? random.nextInt(widthRange + 1) : 0);
            int roomHeight = minRoomSize + (heightRange > 0 ? random.nextInt(heightRange + 1) : 0);

            // Determine room position (ensure within bounds, leaving 1-tile border)
            int maxStartX = width - roomWidth - 1;
            int maxStartY = height - roomHeight - 1;
            if (maxStartX < 1 || maxStartY < 1) {
                // Room dimensions too large for grid with border
                continue;
            }
            int x = random.nextInt(maxStartX) + 1; // +1 to avoid edge
            int y = random.nextInt(maxStartY) + 1; // +1 to avoid edge

            // Check for overlaps if not allowed
            boolean overlaps = false;
            if (!allowRoomOverlap) {
                for (Room existingRoom : createdRooms) {
                    // Get bounding box of existing room
                    int existingX = 0, existingY = 0, existingW = 0, existingH = 0;
                    List<Position> existingPositions = existingRoom.getPositions();
                    if (existingPositions != null && !existingPositions.isEmpty()) {
                        int minX=Integer.MAX_VALUE, minY=Integer.MAX_VALUE, maxX=Integer.MIN_VALUE, maxY=Integer.MIN_VALUE;
                        for(Position p : existingPositions){ minX=Math.min(minX, p.getX()); minY=Math.min(minY, p.getY()); maxX=Math.max(maxX, p.getX()); maxY=Math.max(maxY, p.getY()); }
                        existingX=minX; existingY=minY; existingW=maxX-minX+1; existingH=maxY-minY+1;
                    } else if (existingRoom.getCenterPosition() != null) {
                        // Fallback using center (less accurate)
                        existingX=existingRoom.getCenterPosition().getX()-existingRoom.getPositions().size()/2; // Rough estimate
                        existingY=existingRoom.getCenterPosition().getY()-existingRoom.getPositions().size()/2;
                        existingW=existingRoom.getPositions().size(); existingH=existingRoom.getPositions().size(); // Very rough
                    } else continue; // Cannot check overlap without position info

                    if (roomsOverlap(x, y, roomWidth, roomHeight, existingX, existingY, existingW, existingH)) {
                        overlaps = true;
                        break;
                    }
                }
            }

            if (!overlaps) {
                String roomId = "RM" + (createdRooms.size() + 1);
                Room room = new Room(roomId, "Room " + (createdRooms.size() + 1));
                List<Position> currentRoomPositions = new ArrayList<>(); // Local list for this room's carving

                // Carve the room and populate the local positions list AND the global floor set
                carveRoomAndGetPositions(cells, x, y, roomWidth, roomHeight, floorPositionSet, currentRoomPositions);

                System.out.println("Initial room placement complete. Rooms: " + grid.getRooms().size() + ", Floor tiles: " + floorPositionSet.size());

                // Calculate and set center position
                Position centerPos = new Position(x + roomWidth / 2, y + roomHeight / 2);
                // Validate center position is within grid bounds
                if (centerPos.getX() < 0 || centerPos.getX() >= width || centerPos.getY() < 0 || centerPos.getY() >= height) {
                    System.out.println("Warning: Room " + roomId + " has invalid center " + centerPos + ". Attempting to recalculate from positions.");
                    // Try recalculating center from actual carved positions
                    if (!room.getPositions().isEmpty()){
                        long sumX = 0, sumY = 0;
                        for(Position p : room.getPositions()){ sumX += p.getX(); sumY += p.getY(); }
                        centerPos = new Position((int)(sumX / room.getPositions().size()), (int)(sumY / room.getPositions().size()));
                        if (centerPos.getX() < 0 || centerPos.getX() >= width || centerPos.getY() < 0 || centerPos.getY() >= height) {
                            System.out.println("Warning: Recalculated center " + centerPos + " still invalid for " + roomId +". Skipping room.");
                            // Consider reverting carving here if needed, though complex
                            continue;
                        }
                        System.out.println(" -> Using recalculated center: " + centerPos);
                    } else {
                        System.out.println("Warning: Cannot recalculate center for " + roomId + " (no positions). Skipping room.");
                        continue;
                    }
                }
                room.setCenterPosition(centerPos);

                // Add the validated room to generator's list and grid model
                roomCenters.add(centerPos);
                createdRooms.add(room);

                // Register with position manager for consistent tracking
                positionManager.registerRoom(room);
                grid.addRoom(room);

                // Validate positions are consistent
                if (!positionManager.validateRoomPositions(room.getId())) {
                    System.out.println("WARNING: Position validation failed for " + room.getId() + ", attempting repair");
                    positionManager.repairRoom(room.getId());
                }

            } // End if !overlaps
        } // End while loop for room placement

        // --- Post Room Placement ---
        // Convert the master set of floor tiles to a list for methods needing list access
        List<Position> floorPositions = new ArrayList<>(floorPositionSet);

        // Force create rooms if too few were placed randomly
        if (createdRooms.size() < 2 && width >= (minRoomSize + 2) * 2 && height >= minRoomSize + 2) {
            System.out.println("Warning: Could only create " + createdRooms.size() + " valid rooms randomly. Forcing creation...");
            // forceCreateRooms modifies cells, createdRooms, roomCenters, and floorPositions list
            forceCreateRooms(grid, cells, createdRooms, roomCenters, floorPositions);
            floorPositionSet = new HashSet<>(floorPositions); // Re-synchronize the master set from the potentially modified list
        }

        System.out.println("Initial room placement complete. Rooms: " + grid.getRooms().size() + ", Floor tiles: " + floorPositionSet.size());


        // --- Connect Isolated Rooms ---
        if (grid.getRooms().size() > 1) {
            System.out.println("\n--- Checking for and Connecting Isolated Rooms ---");
            // Use the latest floor position set and grid's room map
            Set<Position> currentFloorTileSet = new HashSet<>(floorPositionSet);
            Map<Position, String> currentRoomPosMap = grid.getRoomPositions(); // Get current map from grid
            List<Room> roomsToCheck = new ArrayList<>(grid.getRooms().values());
            boolean changed = false;
            for (Room room : roomsToCheck) {
                // Use the grid's map primarily for isolation check if available, fallback to room's list if map is empty/unreliable
                Map<Position, String> mapForCheck = currentRoomPosMap.isEmpty() ? null : currentRoomPosMap;
                if (isRoomIsolated(room, cells, mapForCheck != null ? mapForCheck : new HashMap<>())) { // Pass empty map if grid map failed
                    System.out.println(" -> Found isolated room: " + room.getId());
                    // connectIsolatedRoom modifies 'cells' and the 'floorPositions' list
                    connectIsolatedRoomToNearestFloor(room, cells, currentFloorTileSet, floorPositions);
                    changed = true;
                }
            }
            if (changed) {
                // If connections were made, update the master floor set and potentially the room map
                floorPositionSet = new HashSet<>(floorPositions);
                currentFloorTileSet = new HashSet<>(floorPositionSet); // Update local copy
                // Re-populating grid.roomPositions after arbitrary carving is hard.
                // Relying on later connectivity steps to handle this.
                System.out.println(" -> Floor set updated after isolated room connection. New size: " + floorPositionSet.size());
            }

            System.out.println("--- Isolated Room Connection Phase Complete ---");
        }

        // --- Main Connectivity ---
        boolean narrowOrWideGridConnected = false; // Flag if shape-specific strategy ran
        if (grid.getRooms().size() >= 2) {
            System.out.println("\n--- Starting Main Connectivity Phase for " + grid.getRooms().size() + " rooms ---");
            // Get current state of rooms and centers from the grid model
            List<Room> currentRoomsInGrid = new ArrayList<>(grid.getRooms().values());
            List<Position> currentRoomCenters = currentRoomsInGrid.stream()
                    .map(Room::getCenterPosition)
                    .filter(Objects::nonNull) // Filter out null centers
                    // Also filter centers outside grid bounds
                    .filter(p -> p.getX() >= 0 && p.getX() < width && p.getY() >= 0 && p.getY() < height)
                    .collect(Collectors.toList());

            if (currentRoomCenters.size() < 2) {
                System.out.println("Skipping main connectivity - fewer than 2 valid room centers remain.");
            } else {
                // Use the most up-to-date floorPositions list
                List<Position> currentFloorPositions = new ArrayList<>(floorPositionSet);

                // Apply shape-specific strategies first (these modify 'cells' and 'currentFloorPositions')
                boolean narrowRan = connectNarrowGridRooms(grid, cells, currentFloorPositions);
                boolean wideRan = false;
                if (!narrowRan) { // Don't run wide if narrow already ran
                    wideRan = connectWideGridRooms(grid, cells, currentFloorPositions);
                }
                narrowOrWideGridConnected = narrowRan || wideRan;

                // Sync floorPositionSet back after potential carving
                floorPositionSet.addAll(currentFloorPositions);
                floorPositions = new ArrayList<>(floorPositionSet); // Update main list reference

                System.out.println("Verifying connectivity after shape-specific strategy...");
                verifyPhysicalConnectivity(grid, cells); // Verify using current grid state

                // Connect remaining rooms using MST, passing the updated floorPositions list
                enhancedConnectAllRooms(grid, cells, currentRoomCenters, floorPositions, narrowOrWideGridConnected);
                floorPositionSet.addAll(floorPositions); // Sync again after MST carving
                floorPositions = new ArrayList<>(floorPositionSet); // Update reference

                System.out.println("Verifying connectivity after MST (+ loops)...");
                verifyPhysicalConnectivity(grid, cells);

                // Set entrance/exit (modifies floorPositions if ensureClearArea is called)
                setStrategicEntranceAndExit(grid, cells, floorPositions);
                floorPositionSet.addAll(floorPositions); // Sync again
                floorPositions = new ArrayList<>(floorPositionSet); // Update reference

                // Final check and connection for any remaining disconnected regions
                // This primarily handles cases where corridors didn't merge properly
                connectDisconnectedRegions(grid, cells, floorPositions);
                floorPositionSet.addAll(floorPositions); // Sync again
                floorPositions = new ArrayList<>(floorPositionSet); // Update reference

                System.out.println("Performing final connectivity verification...");
                if (!verifyPhysicalConnectivity(grid, cells)) {
                    System.out.println("CRITICAL WARNING: Dungeon connectivity failed final check after all steps!");
                } else {
                    System.out.println("Final connectivity verification passed.");
                }
            }
            System.out.println("--- Main Connectivity Phase Complete ---");

        } else { // Less than 2 rooms
            System.out.println("Skipping main connectivity steps (less than 2 rooms).");
            // Set entrance/exit for single room case
            List<Room> finalRooms = new ArrayList<>(grid.getRooms().values());
            if (!finalRooms.isEmpty()) {
                Room room = finalRooms.get(0);
                Position enterExitPos = findWalkableInRoom(room, cells);
                if (enterExitPos == null) enterExitPos = room.getCenterPosition(); // Fallback

                if (enterExitPos != null) {
                    grid.setEntrancePosition(enterExitPos);
                    grid.setExitPosition(enterExitPos);
                    System.out.println("Set Entrance/Exit in single room " + room.getId() + " at " + enterExitPos);
                    // Ensure area is clear, updating floorPositions
                    ensureClearArea(cells, enterExitPos.getX(), enterExitPos.getY(), 1, floorPositions);
                    floorPositionSet.addAll(floorPositions); // Sync
                    floorPositions = new ArrayList<>(floorPositionSet); // Update reference
                } else {
                    System.out.println("Warning: Could not find valid position for Entrance/Exit in single room " + room.getId());
                }
            } else {
                System.out.println("No rooms available to place entrance/exit.");
                // Maybe place on random floor tile if any exist?
                if (!floorPositionSet.isEmpty()) {
                    Position randomFloor = floorPositionSet.iterator().next();
                    grid.setEntrancePosition(randomFloor);
                    grid.setExitPosition(randomFloor);
                    System.out.println("Placed Entrance/Exit on random floor tile " + randomFloor + " as no rooms exist.");
                    ensureClearArea(cells, randomFloor.getX(), randomFloor.getY(), 1, floorPositions);
                    floorPositionSet.addAll(floorPositions);
                }
            }
        }

        // --- PLACE ELEMENTS ---
        System.out.println("\n--- Starting Element Placement ---");
        // Use the final, unique set of floor positions
        List<Position> finalFloorPositions = new ArrayList<>(floorPositionSet);
        finalFloorPositions.removeAll(grid.getObstaclePositions()); // Remove obstacle tiles as they aren't placeable floor

        // Filter to only positions reachable from the entrance to prevent placing items
        // in disconnected regions that players cannot access
        Position entranceForReachability = grid.getEntrancePosition();
        if (entranceForReachability != null) {
            Set<Position> reachableFromEntrance = computeReachableFloorPositions(cells, entranceForReachability);
            int beforeSize = finalFloorPositions.size();
            finalFloorPositions.retainAll(reachableFromEntrance);
            int unreachableCount = beforeSize - finalFloorPositions.size();
            if (unreachableCount > 0) {
                System.out.println("Filtered out " + unreachableCount + " unreachable floor positions for element placement.");
            }
        }

        if (!finalFloorPositions.isEmpty()) {
            System.out.println("Available reachable floor positions for element placement: " + finalFloorPositions.size());
            // Pass copies to placement methods to avoid concurrent modification issues
            placeTraps(grid, cells, new ArrayList<>(finalFloorPositions));
            placePuzzles(grid, cells, new ArrayList<>(finalFloorPositions));
            placeLoot(grid, cells, new ArrayList<>(finalFloorPositions));
            placeEntities(grid, cells, new ArrayList<>(finalFloorPositions));
            // Obstacle placement modifies 'cells' and 'grid.obstacles'
            placeObstacles(grid, cells, new ArrayList<>(finalFloorPositions));
            placeMagicalFeatures(grid, cells, new ArrayList<>(finalFloorPositions));
            placeNaturalFeatures(grid, cells, new ArrayList<>(finalFloorPositions));
            placeResourceNodes(grid, cells, new ArrayList<>(finalFloorPositions));


            // Update floorPositionSet and floorPositions list after obstacle placement
            grid.getObstaclePositions().forEach(floorPositionSet::remove);
            floorPositions = new ArrayList<>(floorPositionSet); // Update main list reference

            // Place logical passages (no carving)
            placeAdditionalPassages(grid);
        } else {
            System.out.println("Skipping element placement - no floor positions available.");
        }
        System.out.println("--- Element Placement Complete ---");

        // Final sanity check/clearing around entrance/exit using the latest floorPositions list
        if (grid.getEntrancePosition() != null) ensureClearArea(cells, grid.getEntrancePosition().getX(), grid.getEntrancePosition().getY(), 1, floorPositions);
        if (grid.getExitPosition() != null && !grid.getExitPosition().equals(grid.getEntrancePosition())) {
            ensureClearArea(cells, grid.getExitPosition().getX(), grid.getExitPosition().getY(), 1, floorPositions);
        }
        floorPositionSet.addAll(floorPositions); // Final sync before finishing

        // Integrate story elements after basic generation
        if (("generate".equals(storyMode) || "custom".equals(storyMode)) && grid.getStoryContext() != null) {
            integrateStoryElements(grid, cells, new ArrayList<>(floorPositionSet));
        }

        // Handle quest mode configuration
        String questMode = parameters.containsKey("questMode") ? parameters.get("questMode").toString() : "none";
        if ("generate".equals(questMode)) {
            // Auto-generate quests
            int numQuests = parameters.containsKey("numQuests") ?
                    Integer.parseInt(parameters.get("numQuests").toString()) : 3;

            // Build context for quest generation
            Map<String, Object> gridContext = new HashMap<>();
            gridContext.put("grid", grid);

            // Add story context if available
            if (storyContextMap != null) {
                gridContext.put("storyTheme", storyContextMap.get("theme"));
                gridContext.put("storyConflict", storyContextMap.get("conflict"));
            }

            // Generate quest data
            List<Map<String, Object>> questDataList = questGenerator.generateQuests(gridContext, numQuests);

            // Convert to Quest objects and add to grid
            for (Map<String, Object> questData : questDataList) {
                Quest quest = createQuestFromData(questData);
                grid.addQuest(quest);
            }

            System.out.println("Generated " + questDataList.size() + " quests.");

        } else if ("custom".equals(questMode) && parameters.containsKey("customQuests")) {
            // Use custom quests
            @SuppressWarnings("unchecked")
            List<Quest> customQuests = (List<Quest>) parameters.get("customQuests");
            if (customQuests != null) {
                for (Quest quest : customQuests) {
                    grid.addQuest(quest);
                }
                System.out.println("Added " + customQuests.size() + " custom quests.");
            }
        }

        // Ensure the grid object has the final state of the cells array
        grid.setCellsArray(cells);

        System.out.println("\nDungeon Generation Complete. Final Grid State:");
        System.out.println(grid.toString()); // Use Grid's toString for final visual output

        // Final position validation
        System.out.println("\n=== Final Room Position Validation ===");
        Map<String, Boolean> validation = positionManager.validateAllRooms();
        long failures = validation.values().stream().filter(v -> !v).count();

        if (failures > 0) {
            System.out.println("WARNING: " + failures + " rooms have position inconsistencies");
            System.out.println(positionManager.generateDiagnosticReport());
            int repaired = positionManager.repairAllRooms();
            System.out.println("Repaired " + repaired + " rooms");
        } else {
            System.out.println("✓ All room positions validated successfully");
        }

        return grid;
    }




    // =======================================================
    // ==               HELPER METHODS START                ==
    // =======================================================

    // --- Room Placement Helpers ---


    protected boolean roomsOverlap(int x1, int y1, int w1, int h1, int x2, int y2, int w2, int h2) {
        // Check overlap with a buffer of 1 tile
        return (x1 - 1 < x2 + w2 && x1 + w1 + 1 > x2 && y1 - 1 < y2 + h2 && y1 + h1 + 1 > y2);
    }

    // --- forceCreateRooms (Modified for new carve method) ---
    /**
     * Force creates up to two rooms if random placement failed, ensuring positions are populated.
     * Uses carveRoomAndGetPositions.
     *
     * @param grid             The Grid object.
     * @param cells            The grid cells array.
     * @param createdRooms     List of successfully created rooms (updated).
     * @param roomCenters      List of room centers (updated).
     * @param floorPositionsList Master list of floor positions (updated).
     */
    protected void forceCreateRooms(Grid grid, char[][] cells, List<Room> createdRooms, List<Position> roomCenters, List<Position> floorPositionsList) {
        Set<Position> floorPositionSet = new HashSet<>(floorPositionsList); // Work with a set internally

        int forceRoomW = Math.max(minRoomSize, Math.min(minRoomSize + 1, width / 3));
        int forceRoomH = Math.max(minRoomSize, Math.min(minRoomSize + 1, height / 3));
        if (width < forceRoomW * 2 + 3 || height < forceRoomH * 2 + 3) {
            System.out.println("Grid too small to force create two rooms.");
            // Try creating just one if possible?
            if (createdRooms.isEmpty() && width >= forceRoomW+2 && height >= forceRoomH+2) {
                int x = 1; int y = 1;
                Room room = new Room("RM_FORCED_1", "Forced Room 1");
                List<Position> roomPosList = new ArrayList<>();
                carveRoomAndGetPositions(cells, x, y, forceRoomW, forceRoomH, floorPositionSet, roomPosList); // Use new carve
                room.setPositions(roomPosList);
                Position center = new Position(x + forceRoomW / 2, y + forceRoomH / 2); room.setCenterPosition(center);
                if(!roomPosList.isEmpty()) {
                    room.setPositions(roomPosList);
                    createdRooms.add(room);
                    roomCenters.add(center);
                    positionManager.registerRoom(room);
                    grid.addRoom(room);

                    if (!positionManager.validateRoomPositions(room.getId())) {
                        System.out.println("WARNING: Position validation failed, attempting repair");
                        positionManager.repairRoom(room.getId());
                    }
                    System.out.println("Forced creation of 1 room.");
                }
            }
            // Update the original list before returning if only one room was added
            floorPositionsList.clear();
            floorPositionsList.addAll(floorPositionSet);
            return;
        }

        // Room 1
        int x1 = 1, y1 = 1;
        if (width > forceRoomW + 2) x1 = random.nextInt(width / 2 - forceRoomW) + 1;
        if (height > forceRoomH + 2) y1 = random.nextInt(height / 2 - forceRoomH) + 1;

        if (createdRooms.isEmpty()) {
            String roomId1 = "RM_FORCED_1"; Room room1 = new Room(roomId1, "Forced Room 1");
            List<Position> room1Positions = new ArrayList<>();
            carveRoomAndGetPositions(cells, x1, y1, forceRoomW, forceRoomH, floorPositionSet, room1Positions); // Use new carve
            room1.setPositions(room1Positions);
            Position center1 = new Position(x1 + forceRoomW / 2, y1 + forceRoomH / 2); room1.setCenterPosition(center1);
            if (!room1Positions.isEmpty()){
                positionManager.registerRoom(room1);
                createdRooms.add(room1);
                roomCenters.add(center1);
                grid.addRoom(room1);
            }
        }

        // Room 2
        if (createdRooms.size() < 2) {
            int x2 = width - forceRoomW - 1, y2 = height - forceRoomH - 1;
            if (width > forceRoomW + 2) x2 = width / 2 + random.nextInt(width / 2 - forceRoomW - 1);
            if (height > forceRoomH + 2) y2 = height / 2 + random.nextInt(height / 2 - forceRoomH - 1);

            if (roomsOverlap(x1, y1, forceRoomW, forceRoomH, x2, y2, forceRoomW, forceRoomH)) {
                x2 = width - forceRoomW - 1; y2 = height - forceRoomH - 1;
                if (roomsOverlap(x1, y1, forceRoomW, forceRoomH, x2, y2, forceRoomW, forceRoomH)) {
                    System.out.println("Warning: Could not place second forced room without overlap.");
                    // Update the original list before returning
                    floorPositionsList.clear();
                    floorPositionsList.addAll(floorPositionSet);
                    return;
                }
            }

            String roomId2 = "RM_FORCED_2"; Room room2 = new Room(roomId2, "Forced Room 2");
            List<Position> room2Positions = new ArrayList<>();
            carveRoomAndGetPositions(cells, x2, y2, forceRoomW, forceRoomH, floorPositionSet, room2Positions); // Use new carve
            room2.setPositions(room2Positions);
            Position center2 = new Position(x2 + forceRoomW / 2, y2 + forceRoomH / 2); room2.setCenterPosition(center2);
            if (!room2Positions.isEmpty()) {
                createdRooms.add(room2);
                roomCenters.add(center2);
                positionManager.registerRoom(room2);
                grid.addRoom(room2);
            }
        }
        // Update the original list from the set
        floorPositionsList.clear();
        floorPositionsList.addAll(floorPositionSet);
        System.out.println("Forced creation of rooms completed. Total rooms: " + createdRooms.size());
    }

    // --- Connectivity Checks Helpers ---

    protected boolean isWalkable(char cellType) {
        switch (cellType) {
            case '.': case '+': case 'O': case '>': case '<':
            case 'T': case 'P': case 'L': case 'E':
            case 'G': case 'Z': case 'S': case 'R': case 'C': case 'B': case 'M':
                return true;
            case '#': case '~': case '^': case '_': case 'F':
                return false;
            default:
                return false; // Treat unknown as non-walkable
        }
    }

    /**
     * Carves a room into the cells array AND populates a list with the specific
     * positions that constitute the room's floor. Also updates the master
     * floor position set to track all floor tiles globally.
     *
     * @param cells             The grid's character array.
     * @param x                 The top-left x-coordinate of the room.
     * @param y                 The top-left y-coordinate of the room.
     * @param roomWidth         The width of the room to carve.
     * @param roomHeight        The height of the room to carve.
     * @param floorPositionSet  The master set of all floor positions (updated).
     * @param roomPositionsList A list to be populated with the positions of this specific room.
     */
    /**
     * Carves a room into the cells array AND populates a list with the specific
     * valid positions within the grid bounds that constitute the room's floor.
     * Also updates the master floor position set to track all floor tiles globally.
     *
     * @param cells             The grid's character array.
     * @param x                 The top-left x-coordinate of the room.
     * @param y                 The top-left y-coordinate of the room.
     * @param roomWidth         The width of the room to carve.
     * @param roomHeight        The height of the room to carve.
     * @param floorPositionSet  The master set of all floor positions (updated).
     * @param roomPositionsList A list to be populated with the positions of this specific room.
     */
    /**
     * Carves a room into the cells array AND populates a list with the specific
     * valid positions within the grid bounds that constitute the room's floor.
     * Also updates the master floor position set. Ensures roomPositionsList reflects
     * all grid cells within the intended room area.
     */
    /**
     * Carves a room into the cells array AND populates a list with the specific
     * valid positions within the grid bounds that constitute the room's floor.
     * Also updates the master floor position set. Ensures roomPositionsList reflects
     * all grid cells within the intended room area.
     */
    protected void carveRoomAndGetPositions(char[][] cells, int x, int y, int roomWidth, int roomHeight,
                                            Set<Position> floorPositionSet, List<Position> roomPositionsList) {
        roomPositionsList.clear(); // Start fresh for this room
        System.out.println(" -> Carving room at (" + x + "," + y + ") size " + roomWidth + "x" + roomHeight);

        for (int j = y; j < y + roomHeight; j++) {
            for (int i = x; i < x + roomWidth; i++) {
                // Strict Bounds check BEFORE array access
                if (i >= 0 && i < width && j >= 0 && j < height) {
                    Position currentPos = new Position(i, j);
                    // Always add this position to the room's list if within bounds
                    roomPositionsList.add(currentPos);

                    // Carve floor if it's currently a wall '#'
                    if (cells[j][i] == '#') {
                        cells[j][i] = '.';
                        floorPositionSet.add(currentPos); // Add to master set
                    }
                    // If it was already floor '.', ensure it's in the master set anyway
                    else if (cells[j][i] == '.') {
                        floorPositionSet.add(currentPos);
                    }
                    // Ignore other characters, but still include position in room list
                }
            }
        }
        System.out.println(" -> Carving complete. Positions in list: " + roomPositionsList.size());
    }

    protected boolean pathExists(char[][] cells, Position from, Position to) {
        if (from == null || to == null ||
                from.getX() < 0 || from.getX() >= width || from.getY() < 0 || from.getY() >= height ||
                to.getX() < 0 || to.getX() >= width || to.getY() < 0 || to.getY() >= height ||
                !isWalkable(cells[from.getY()][from.getX()]) ||
                !isWalkable(cells[to.getY()][to.getX()])) {
            return false;
        }

        boolean[][] visited = new boolean[height][width];
        Queue<Position> queue = new LinkedList<>();
        queue.add(from);
        visited[from.getY()][from.getX()] = true;

        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(to)) {
                return true;
            }
            for (int[] dir : dirs) {
                int newX = current.getX() + dir[0];
                int newY = current.getY() + dir[1];
                if (newX >= 0 && newX < width && newY >= 0 && newY < height &&
                        isWalkable(cells[newY][newX]) && !visited[newY][newX]) {
                    visited[newY][newX] = true;
                    queue.add(new Position(newX, newY));
                }
            }
        }
        return false;
    }

    protected boolean verifyPhysicalConnectivity(Grid grid, char[][] cells) {
        List<Room> rooms = new ArrayList<>(grid.getRooms().values());
        if (rooms.size() <= 1) {
            return true;
        }

        Position startPos = null;
        Room startRoom = null;
        for(Room r : rooms) {
            startPos = findWalkableInRoom(r, cells);
            if (startPos != null) {
                startRoom = r;
                break;
            }
        }

        if (startPos == null) {
            System.out.println("ERROR: Cannot start physical connectivity check - no walkable tile found in ANY starting room!");
            boolean anyWalkable = false;
            for (int y = 0; y < height && !anyWalkable; y++) for (int x=0; x<width; x++) if (isWalkable(cells[y][x])) anyWalkable = true;
            return !anyWalkable;
        }

        boolean[][] visited = new boolean[height][width];
        Set<String> reachedRooms = new HashSet<>();
        Queue<Position> queue = new LinkedList<>();
        queue.add(startPos);
        visited[startPos.getY()][startPos.getX()] = true;

        if (startRoom != null) {
            reachedRooms.add(startRoom.getId());
        }


        while (!queue.isEmpty()) {
            Position current = queue.poll();
            String currentRoomId = grid.getRoomPositions().get(current);
            if (currentRoomId != null) {
                reachedRooms.add(currentRoomId);
            }

            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height &&
                        isWalkable(cells[ny][nx]) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.add(new Position(nx, ny));
                }
            }
        }

        boolean allConnected = reachedRooms.size() == grid.getRooms().size();
        if (!allConnected) {
            System.out.println("WARNING: verifyPhysicalConnectivity found only " + reachedRooms.size() + " out of " + grid.getRooms().size() + " rooms are connected.");
            List<String> disconnectedRooms = new ArrayList<>();
            for (String roomId : grid.getRooms().keySet()) {
                if (!reachedRooms.contains(roomId)) {
                    disconnectedRooms.add(roomId);
                }
            }
            System.out.println("Disconnected rooms: " + String.join(", ", disconnectedRooms));
        }
        return allConnected;
    }

    protected boolean areAllRoomsConnected(Grid grid, char[][] cells) {
        return verifyPhysicalConnectivity(grid, cells);
    }

    protected boolean verifyAllRegionsConnected(char[][] cells) {
        Position start = null;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (isWalkable(cells[y][x])) {
                    start = new Position(x, y); break;
                }
            }
            if (start != null) break;
        }
        if (start == null) return true;

        boolean[][] visited = new boolean[height][width];
        Queue<Position> queue = new LinkedList<>();
        queue.add(start);
        visited[start.getY()][start.getX()] = true;

        int totalWalkable = 0;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) if (isWalkable(cells[y][x])) totalWalkable++;
        if (totalWalkable == 0) return true;

        int reachable = 1;
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height &&
                        isWalkable(cells[ny][nx]) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.add(new Position(nx, ny));
                    reachable++;
                }
            }
        }
        boolean allConnected = reachable == totalWalkable;
        if (!allConnected) {
            System.out.println("Warning: verifyAllRegionsConnected found disconnected walkable regions (" + reachable + "/" + totalWalkable + " reachable).");
        }
        return allConnected;
    }

    // --- Isolated Room Check & Connect ---

    /**
     * Checks if a room is completely surrounded by walls ('#'),
     * meaning none of its floor tiles are adjacent (orthogonally) to a floor tile
     * that doesn't belong to the same room.
     *
     * @param room          The room to check. Should have its positions list populated.
     * @param cells         The current state of the grid cells.
     * @param roomPositionsMap A map linking grid positions to their room ID (used to identify external floor).
     * @return True if the room is isolated by walls or only adjacent to its own tiles, false otherwise.
     */
    /**
     * Checks if a room is completely surrounded by walls ('#'),
     * meaning none of its floor tiles are adjacent (orthogonally) to a floor tile
     * that doesn't belong to the same room.
     *
     * @param room          The room to check. Should have its positions list populated.
     * @param cells         The current state of the grid cells.
     * @param roomPositionsMap A map linking grid positions to their room ID (used to identify external floor).
     * @return True if the room is isolated by walls or only adjacent to its own tiles, false otherwise.
     */
    protected boolean isRoomIsolated(Room room, char[][] cells, Map<Position, String> roomPositionsMap) {
        if (room == null || room.getPositions() == null || room.getPositions().isEmpty()) {
            System.out.println(" -> isRoomIsolated check: Room is null or has no positions."); // Debug
            return true; // An empty or null room is considered isolated
        }

        Set<Position> roomTiles = new HashSet<>(room.getPositions()); // Efficient lookup for internal tiles

        for (Position pos : room.getPositions()) {
            // Basic check: is the position valid?
            if (pos == null || pos.getX() < 0 || pos.getX() >= width || pos.getY() < 0 || pos.getY() >= height) {
                continue; // Skip invalid positions within the room's list
            }

            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}}; // 4 orthogonal directions
            for (int[] dir : dirs) {
                int nx = pos.getX() + dir[0];
                int ny = pos.getY() + dir[1];

                // Check bounds of neighbor
                if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                    Position neighborPos = new Position(nx, ny);
                    // Check if neighbor is floor ('.') AND it's NOT part of the current room
                    // Note: Using cells[ny][nx] == '.' assumes corridors are also '.'
                    // A potentially safer check uses isWalkable if corridors might use other symbols
                    if (cells[ny][nx] == '.' && !roomTiles.contains(neighborPos)) {
                        System.out.println(" -> isRoomIsolated check for " + room.getId() + ": Found external floor at " + neighborPos); // Debug
                        return false; // Found connection to an external floor tile
                    }
                }
            }
        }

        // If loop completes without finding an external floor neighbor
        System.out.println(" -> isRoomIsolated check for " + room.getId() + ": No external floor connection found."); // Debug
        return true;
    }

    /**
     * Connects an isolated room to the nearest external floor tile by carving a path.
     * Uses carveGuaranteedWidePassage for robust connection.
     *
     * @param isolatedRoom   The room confirmed to be isolated.
     * @param cells          The grid cells array (will be modified).
     * @param allFloorTiles  A collection of ALL floor tiles currently existing on the grid (used to find external tiles).
     * @param floorPositions The master list of floor positions (will be updated by carving).
     */
    /**
     * Connects an isolated room to the nearest external floor tile by carving a path.
     * Uses carveGuaranteedWidePassage for robust connection.
     *
     * @param isolatedRoom   The room confirmed to be isolated.
     * @param cells          The grid cells array (will be modified).
     * @param allFloorTiles  A collection of ALL floor tiles currently existing on the grid (used to find external tiles).
     * @param floorPositions The master list of floor positions (will be updated by carving).
     */
    protected void connectIsolatedRoomToNearestFloor(Room isolatedRoom, char[][] cells, Collection<Position> allFloorTiles, List<Position> floorPositions) {
        System.out.println(" -> Attempting connection for isolated room: " + isolatedRoom.getId());
        // Ensure room and its positions are valid
        if (isolatedRoom == null || isolatedRoom.getPositions() == null || isolatedRoom.getPositions().isEmpty()) {
            System.out.println(" -> Cannot connect room " + (isolatedRoom != null ? isolatedRoom.getId() : "null") + ": Room data is invalid or empty.");
            return;
        }

        Set<Position> isolatedRoomTiles = new HashSet<>(isolatedRoom.getPositions());

        // Filter out nulls and tiles belonging to the isolated room
        List<Position> externalFloorTiles = allFloorTiles.stream()
                .filter(p -> p != null &&
                        p.getX() >= 0 && p.getX() < width && // Bounds check external tiles
                        p.getY() >= 0 && p.getY() < height &&
                        isWalkable(cells[p.getY()][p.getX()]) && // Ensure target is walkable
                        !isolatedRoomTiles.contains(p))
                .collect(Collectors.toList());

        if (externalFloorTiles.isEmpty()) {
            System.out.println(" -> Cannot connect room " + isolatedRoom.getId() + ": No external walkable floor tiles exist!");
            return;
        }

        // Find the closest pair of tiles (one inside, one outside)
        Position bestInternalPos = null;
        Position bestExternalPos = null;
        int minDistanceSq = Integer.MAX_VALUE;

        // Find a valid starting point within the isolated room (prefer center if walkable)
        Position internalStart = findWalkableInRoom(isolatedRoom, cells);
        if (internalStart == null) internalStart = isolatedRoom.getCenterPosition(); // Use center as fallback target
        // If center is also null/invalid, try first position from list
        if (internalStart == null && !isolatedRoomTiles.isEmpty()) {
            internalStart = isolatedRoomTiles.stream().filter(Objects::nonNull).findFirst().orElse(null);
        }

        if (internalStart == null) {
            System.out.println(" -> ERROR: Cannot find any valid starting position within isolated room " + isolatedRoom.getId());
            return; // Cannot proceed
        }


        // Find closest external tile to the chosen internal start point
        for (Position externalPos : externalFloorTiles) {
            int dx = internalStart.getX() - externalPos.getX();
            int dy = internalStart.getY() - externalPos.getY();
            int distSq = dx * dx + dy * dy;
            if (distSq < minDistanceSq) {
                minDistanceSq = distSq;
                bestInternalPos = internalStart; // Keep internal start fixed
                bestExternalPos = externalPos;
            }
        }

        // If a closest pair was found, carve a path between them
        if (bestInternalPos != null && bestExternalPos != null) {
            System.out.println(" -> Connecting " + isolatedRoom.getId() + " from " + bestInternalPos + " to nearest external floor at " + bestExternalPos);
            // Use the most robust carving method to break through walls
            carveGuaranteedWidePassage(cells, bestInternalPos.getX(), bestInternalPos.getY(),
                    bestExternalPos.getX(), bestExternalPos.getY(), floorPositions); // Pass List to update

            // Verify path exists after carving (optional debug)
            if (!pathExists(cells, bestInternalPos, bestExternalPos)) {
                System.out.println(" -> WARNING: Carving attempt might have failed between " + bestInternalPos + " and " + bestExternalPos);
            } else {
                System.out.println(" -> Connection for isolated room carved successfully.");
            }
        } else {
            System.out.println(" -> ERROR: Could not find a closest external floor tile to connect room " + isolatedRoom.getId());
        }
    }

    // --- Connectivity Implementation Helpers ---

    protected void connectDisconnectedRegions(Grid grid, char[][] cells, List<Position> floorPositions) {
        System.out.println("Checking for and connecting disconnected walkable regions...");
        boolean[][] visited = new boolean[height][width];
        List<List<Position>> regions = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (isWalkable(cells[y][x]) && !visited[y][x]) {
                    Set<Position> regionSet = new HashSet<>();
                    floodFillRegion(cells, visited, x, y, regionSet);
                    if (!regionSet.isEmpty()) {
                        regions.add(new ArrayList<>(regionSet));
                    }
                }
            }
        }

        int regionCount = regions.size();
        System.out.println("Found " + regionCount + " distinct walkable regions.");
        if (regionCount <= 1) {
            System.out.println("No disconnected regions to connect.");
            return;
        }

        List<Position> regionCenters = new ArrayList<>();
        for (List<Position> region : regions) {
            if (region.isEmpty()) continue;
            int sumX = 0, sumY = 0;
            for (Position pos : region) { sumX += pos.getX(); sumY += pos.getY(); }
            int avgX = sumX / region.size(); int avgY = sumY / region.size();
            Position closestWalkableCenter = findClosestWalkable(region, avgX, avgY, cells);
            if (closestWalkableCenter != null) {
                regionCenters.add(closestWalkableCenter);
            } else {
                System.out.println("Warning: Could not find walkable center for a region, using first element.");
                regionCenters.add(region.get(0));
            }
        }

        if (regionCenters.size() <= 1) return;

        System.out.println("Connecting " + regionCenters.size() + " region centers using MST...");
        List<RegionEdge> edges = new ArrayList<>();
        for (int i = 0; i < regionCenters.size(); i++) {
            for (int j = i + 1; j < regionCenters.size(); j++) {
                Position from = regionCenters.get(i); Position to = regionCenters.get(j);
                int distance = Math.abs(from.getX() - to.getX()) + Math.abs(from.getY() - to.getY());
                edges.add(new RegionEdge(i, j, distance));
            }
        }
        Collections.sort(edges);

        int[] parent = new int[regionCenters.size()];
        for (int i = 0; i < parent.length; i++) parent[i] = i;

        for (RegionEdge edge : edges) {
            int root1 = findRoot(parent, edge.region1); int root2 = findRoot(parent, edge.region2);
            if (root1 != root2) {
                Position from = regionCenters.get(edge.region1); Position to = regionCenters.get(edge.region2);
                System.out.println(" -> Connecting region " + edge.region1 + " (" + from + ") to region " + edge.region2 + " (" + to + ")");
                carveGuaranteedWidePassage(cells, from.getX(), from.getY(), to.getX(), to.getY(), floorPositions);
                unionSets(parent, root1, root2);

                String passageId = "region_connector_" + edge.region1 + "_" + edge.region2;
                Passage passage = new Passage(passageId, "corridor", "Region connector corridor");
                passage.setFromPosition(from); passage.setToPosition(to);
                Map<String, String> properties = new HashMap<>(); properties.put("width", "3");
                passage.setProperties(properties); grid.addPassage(passage);
            }
        }
        boolean finalCheck = verifyAllRegionsConnected(cells);
        System.out.println("Region connection complete. All regions connected: " + finalCheck);
        if (!finalCheck) System.out.println("WARNING: Regions still disconnected after MST connection!");
    }

    protected void setStrategicEntranceAndExit(Grid grid, char[][] cells, List<Position> floorPositions) {
        List<Room> rooms = new ArrayList<>(grid.getRooms().values());
        rooms.removeIf(r -> r.getCenterPosition() == null); // Ensure rooms have centers

        if (rooms.isEmpty()) {
            System.out.println("Cannot set entrance/exit - no valid rooms available.");
            if (!floorPositions.isEmpty()) {
                grid.setEntrancePosition(floorPositions.get(random.nextInt(floorPositions.size())));
                grid.setExitPosition(floorPositions.get(random.nextInt(floorPositions.size())));
                System.out.println("Placed entrance/exit randomly on floor due to no rooms.");
                if (grid.getEntrancePosition() != null) ensureClearArea(cells, grid.getEntrancePosition().getX(), grid.getEntrancePosition().getY(), 1, floorPositions);
                if (grid.getExitPosition() != null) ensureClearArea(cells, grid.getExitPosition().getX(), grid.getExitPosition().getY(), 1, floorPositions);
            }
            return;
        }
        if (rooms.size() == 1) {
            Position center = findWalkableInRoom(rooms.get(0), cells);
            if (center == null) center = rooms.get(0).getCenterPosition();
            grid.setEntrancePosition(center); grid.setExitPosition(center);
            System.out.println("Set entrance/exit in the only room.");
            if (center != null) ensureClearArea(cells, center.getX(), center.getY(), 1, floorPositions);
            return;
        }

        Room entranceRoom = null; Room exitRoom = null;
        boolean isWideGrid = width > height * 1.5; boolean isNarrowGrid = width < height * 0.8 || width < 15;

        if (isWideGrid) {
            rooms.sort(Comparator.comparingInt(r -> r.getCenterPosition().getX()));
            entranceRoom = rooms.get(0); exitRoom = rooms.get(rooms.size() - 1);
        } else if (isNarrowGrid) {
            rooms.sort(Comparator.comparingInt(r -> r.getCenterPosition().getY()));
            entranceRoom = rooms.get(0); exitRoom = rooms.get(rooms.size() - 1);
        } else {
            double maxDistanceSq = -1;
            for (int i = 0; i < rooms.size(); i++) {
                for (int j = i + 1; j < rooms.size(); j++) {
                    Position p1 = rooms.get(i).getCenterPosition(); Position p2 = rooms.get(j).getCenterPosition();
                    int dx = p1.getX() - p2.getX(); int dy = p1.getY() - p2.getY(); double distSq = dx*dx + dy*dy;
                    if (distSq > maxDistanceSq) { maxDistanceSq = distSq; entranceRoom = rooms.get(i); exitRoom = rooms.get(j); }
                }
            }
        }
        if (entranceRoom == null) entranceRoom = rooms.get(0);
        if (exitRoom == null) exitRoom = rooms.get(rooms.size() - 1);
        if (entranceRoom == exitRoom) { // Ensure they are different if possible
            exitRoom = (entranceRoom == rooms.get(0)) ? rooms.get(1) : rooms.get(0);
        }


        Position entrancePos = findWalkableInRoom(entranceRoom, cells); Position exitPos = findWalkableInRoom(exitRoom, cells);
        if (entrancePos == null) entrancePos = entranceRoom.getCenterPosition(); if (exitPos == null) exitPos = exitRoom.getCenterPosition();

        // Ensure positions are not null before setting
        if (entrancePos != null) grid.setEntrancePosition(entrancePos); else System.out.println("Warning: Failed to find valid entrance position.");
        if (exitPos != null) grid.setExitPosition(exitPos); else System.out.println("Warning: Failed to find valid exit position.");

        if (entrancePos != null) System.out.println("Set Entrance in Room " + entranceRoom.getId() + " at " + entrancePos);
        if (exitPos != null) System.out.println("Set Exit in Room " + exitRoom.getId() + " at " + exitPos);

        if (entrancePos != null) ensureClearArea(cells, entrancePos.getX(), entrancePos.getY(), 1, floorPositions);
        if (exitPos != null) ensureClearArea(cells, exitPos.getX(), exitPos.getY(), 1, floorPositions);
    }

    /**
     * Applies a connection strategy suitable for wide grids (width > 1.5 * height).
     * Creates a central horizontal corridor and connects rooms vertically to it.
     * Modifies the `cells` array and updates the `floorPositions` list.
     *
     * @param grid           The Grid object.
     * @param cells          The grid cells array (modified).
     * @param floorPositions The master list of floor positions (updated).
     * @return True if the strategy was applied, false otherwise (e.g., grid not wide enough or too few rooms).
     */
    protected boolean connectWideGridRooms(Grid grid, char[][] cells, List<Position> floorPositions) {
        // Condition to apply this strategy: grid is wide AND has at least 2 rooms
        if (width <= height * 1.5 || grid.getRooms().size() < 2) {
            // System.out.println("Skipping wide grid connection strategy."); // Optional log
            return false; // Strategy not applied
        }

        System.out.println("Applying specialized wide grid connection strategy...");
        List<Room> rooms = new ArrayList<>(grid.getRooms().values());
        // Ensure rooms have valid centers within grid bounds
        rooms.removeIf(r -> {
            Position center = r.getCenterPosition();
            return center == null || center.getX() < 0 || center.getX() >= width || center.getY() < 0 || center.getY() >= height;
        });

        if(rooms.size() < 2) {
            System.out.println(" -> Wide grid strategy skipped: Fewer than 2 rooms with valid centers.");
            return false; // Not enough valid rooms to connect
        }

        rooms.sort(Comparator.comparingInt(r -> r.getCenterPosition().getX())); // Sort rooms by X coordinate

        int mainCorridorY = height / 2; // Place main horizontal corridor in the middle
        int corridorRadius = 0; // Reduced from 1 to 0 for narrower corridors

        // Carve the main horizontal corridor
        System.out.println(" -> Carving main horizontal corridor at y=" + mainCorridorY + " (width " + (corridorRadius * 2 + 1) + ")");
        Set<Position> newlyCarved = new HashSet<>(); // Track newly carved floor tiles
        for (int x = 0; x < width; x++) {
            for (int dy = -corridorRadius; dy <= corridorRadius; dy++) {
                int y = mainCorridorY + dy;
                if (y >= 0 && y < height) { // Check bounds
                    Position p = new Position(x, y);
                    if (cells[y][x] != '.') { // If not already floor
                        cells[y][x] = '.'; // Force carve floor '.'
                        newlyCarved.add(p);
                    } else {
                        // Ensure existing floor tiles of the corridor are tracked if needed elsewhere,
                        // though floorPositionSet should ideally already contain them.
                        // For safety, we can add them to newlyCarved too, Set handles duplicates.
                        newlyCarved.add(p);
                    }
                }
            }
        }

        // Connect each room vertically to the main corridor
        for (Room room : rooms) {
            Position center = room.getCenterPosition(); // Already validated non-null and within bounds
            int connectX = center.getX(); // X position for the vertical connection
            int startY = Math.min(center.getY(), mainCorridorY);
            int endY = Math.max(center.getY(), mainCorridorY);

            // System.out.println(" -> Connecting room " + room.getId() + " vertically at x=" + connectX + " from y=" + startY + " to y=" + endY);

            // Carve the vertical connection corridor
            for (int y = startY; y <= endY; y++) {
                for (int dx = -corridorRadius; dx <= corridorRadius; dx++) {
                    int x = connectX + dx;
                    if (x >= 0 && x < width && y >= 0 && y < height) { // Check bounds
                        Position p = new Position(x, y);
                        if (cells[y][x] != '.') { // If not already floor
                            cells[y][x] = '.'; // Force carve floor '.'
                            newlyCarved.add(p);
                        } else {
                            newlyCarved.add(p); // Track existing floor tiles along path too
                        }
                    }
                }
            }

            // Add passage model (optional, primarily for metadata/visualization)
            String passageId = "PS_wide_" + room.getId();
            Passage passage = grid.getPassages().computeIfAbsent(passageId, id -> new Passage(id, "corridor", "Connection to main wide corridor"));
            passage.setFromPosition(center); // Room center
            passage.setToPosition(new Position(connectX, mainCorridorY)); // Point on main corridor
            passage.addProperty("width", String.valueOf(corridorRadius*2+1));
            passage.addProperty("type", "wide_grid_connection");
        }

        // Update the master floorPositions list efficiently
        if (!newlyCarved.isEmpty()) {
            Set<Position> floorSet = new HashSet<>(floorPositions); // Use existing list to build set
            int before = floorSet.size();
            boolean addedAny = floorSet.addAll(newlyCarved); // Add all newly carved/traversed tiles

            if (addedAny || floorSet.size() != floorPositions.size()) { // Check if set size changed or list was out of sync
                floorPositions.clear();
                floorPositions.addAll(floorSet);
                System.out.println(" -> Updated floor positions list after wide grid carving. New size: " + floorPositions.size());
            }
        }


        System.out.println("Wide grid connection strategy applied successfully.");
        return true; // Strategy was applied
    }


    protected boolean connectNarrowGridRooms(Grid grid, char[][] cells, List<Position> floorPositions) {
        if (width >= 15 || grid.getRooms().size() < 2) return false;

        System.out.println("Applying specialized narrow grid connection strategy...");
        List<Room> rooms = new ArrayList<>(grid.getRooms().values());
        rooms.removeIf(r -> r.getCenterPosition() == null); // Ensure rooms have centers
        if(rooms.size() < 2) return false; // Need at least 2 rooms with centers
        rooms.sort(Comparator.comparingInt(r -> r.getCenterPosition().getY()));

        int mainCorridorX = width / 2;
        int corridorHalfWidth = 0; // Reduced to 0 for single-width corridor

        for (int y = 0; y < height; y++) {
            for (int dx = -corridorHalfWidth; dx <= corridorHalfWidth; dx++) {
                int x = mainCorridorX + dx;
                if (x >= 0 && x < width) {
                    cells[y][x] = '.';
                    Position pos = new Position(x, y);
                    if (!floorPositions.contains(pos)) floorPositions.add(pos);
                }
            }
        }
        System.out.println(" -> Forced central vertical corridor at x=" + mainCorridorX);

        for (Room room : rooms) {
            Position center = room.getCenterPosition();
            if (center == null) continue; // Skip rooms without valid center

            int startX = Math.min(center.getX(), mainCorridorX);
            int endX = Math.max(center.getX(), mainCorridorX);
            int connectY = center.getY();
            if (connectY < 0 || connectY >= height) continue;

            for (int x = startX; x <= endX; x++) {
                for (int dy = -corridorHalfWidth; dy <= corridorHalfWidth; dy++) {
                    int y = connectY + dy;
                    if (y >= 0 && y < height && x >= 0 && x < width) {
                        cells[y][x] = '.';
                        Position pos = new Position(x, y);
                        if (!floorPositions.contains(pos)) floorPositions.add(pos);
                    }
                }
            }
            System.out.println(" -> Forced horizontal connection for room " + room.getId() + " at y=" + connectY);

            String passageId = "PS_main_" + room.getId();
            Passage passage = grid.getPassages().computeIfAbsent(passageId, id -> new Passage(id, "corridor", "Connection to main corridor"));
            passage.setFromPosition(center);
            passage.setToPosition(new Position(mainCorridorX, connectY));
            passage.addProperty("width", String.valueOf(corridorHalfWidth * 2 + 1));
            passage.addProperty("type", "narrow_grid_connection");
            if(!grid.getPassages().containsKey(passageId)) grid.addPassage(passage);
        }
        System.out.println("Narrow grid connection strategy applied forcefully.");
        return true;
    }

    protected void enhancedConnectAllRooms(Grid grid, char[][] cells, List<Position> roomCenters, List<Position> floorPositions, boolean narrowGridConnected) {
        if (roomCenters.isEmpty() || roomCenters.size() < 2) {
            System.out.println("Skipping enhancedConnectAllRooms (0 or 1 room center).");
            return;
        }
        System.out.println("Connecting rooms with enhanced MST algorithm... (Narrow grid strategy was run: " + narrowGridConnected + ")");

        // Map room center positions back to Room objects/IDs for logging/passage creation
        Map<Position, String> centerToIdMap = new HashMap<>();
        for(Room r : grid.getRooms().values()){
            if(r.getCenterPosition() != null) {
                centerToIdMap.put(r.getCenterPosition(), r.getId());
            }
        }


        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < roomCenters.size(); i++) {
            for (int j = i + 1; j < roomCenters.size(); j++) {
                Position pos1 = roomCenters.get(i);
                Position pos2 = roomCenters.get(j);
                if (pos1 == null || pos2 == null) continue; // Skip if center is null
                double distance = Math.abs(pos1.getX() - pos2.getX()) + Math.abs(pos1.getY() - pos2.getY());
                edges.add(new Edge(i, j, distance));
            }
        }
        Collections.sort(edges);

        int[] parent = new int[roomCenters.size()];
        for (int i = 0; i < parent.length; i++) parent[i] = i;

        List<int[]> createdPassagesIndices = new ArrayList<>();

        for (Edge edge : edges) {
            int root1 = find(parent, edge.room1);
            int root2 = find(parent, edge.room2);

            if (root1 != root2) {
                Position fromPos = roomCenters.get(edge.room1);
                Position toPos = roomCenters.get(edge.room2);
                if (fromPos == null || toPos == null) continue; // Should not happen if filtered earlier

                String fromRoomId = centerToIdMap.getOrDefault(fromPos, "RM?" + edge.room1);
                String toRoomId = centerToIdMap.getOrDefault(toPos, "RM?" + edge.room2);

                boolean alreadyPhysicallyConnected = pathExists(cells, fromPos, toPos);

                if (narrowGridConnected && alreadyPhysicallyConnected) {
                    System.out.println(" -> Rooms " + fromRoomId + " and " + toRoomId + " already connected (narrow grid), skipping MST carve.");
                    union(parent, root1, root2);
                    createdPassagesIndices.add(new int[]{edge.room1, edge.room2});
                    addPassageModel(grid, fromPos, toPos, fromRoomId, toRoomId, false, "_narrow"); // Indicate source
                    continue;
                }

                System.out.println(" -> MST requires connecting Room " + fromRoomId + " to Room " + toRoomId + ". Forcing connection.");
                carveGuaranteedWidePassage(cells, fromPos.getX(), fromPos.getY(), toPos.getX(), toPos.getY(), floorPositions);

                boolean connectedAfterCarve = pathExists(cells, fromPos, toPos);
                if (!connectedAfterCarve) {
                    System.out.println(" -> CRITICAL ERROR: Failed to connect rooms " + fromRoomId + " and " + toRoomId + " even with forced wide corridor!");
                } else {
                    System.out.println(" -> Connection " + fromRoomId + "-" + toRoomId + " successful.");
                }

                addPassageModel(grid, fromPos, toPos, fromRoomId, toRoomId, !connectedAfterCarve, "_mst"); // Mark as forced if carve failed

                createdPassagesIndices.add(new int[]{edge.room1, edge.room2});
                union(parent, root1, root2);
            }
        }

        addRandomAdditionalConnections(grid, cells, roomCenters, floorPositions, createdPassagesIndices);
        System.out.println("Finished enhanced room connection.");
    }

    protected void addPassageModel(Grid grid, Position fromPos, Position toPos, String fromRoomId, String toRoomId, boolean forced, String suffix) {
        String baseId = "PS_" + fromRoomId + "_" + toRoomId;
        String passageId = baseId;
        int count = 0;
        // Ensure unique ID
        while (grid.getPassages().containsKey(passageId)) {
            passageId = baseId + suffix + (++count);
        }

        Passage passage = new Passage(passageId, "corridor", "Corridor connecting rooms " + fromRoomId + " and " + toRoomId);
        passage.setFromPosition(fromPos);
        passage.setToPosition(toPos);
        Map<String, String> properties = new HashMap<>();
        properties.put("width", "3"); // Reflects the guaranteed wide passage width
        if (forced) {
            properties.put("connection_forced", "true");
        }
        passage.setProperties(properties);
        grid.addPassage(passage);
    }

    protected void carveGuaranteedWidePassage(char[][] cells, int x1, int y1, int x2, int y2, List<Position> floorPositions) {
        // Maintain a single-tile passage width for most of the path
        int passageRadius = 0; // Makes corridor 1 wide (most of length)
        // Slightly reduce the endpoint radius from current 1 to make tighter junctions
        int endpointRadius = 0; // Makes end junctions smaller - most important change
        Set<Position> passageTiles = new HashSet<>();

        // First approach: horizontal then vertical
        int startX_hv = Math.min(x1, x2); int endX_hv = Math.max(x1, x2);
        int startY_hv = Math.min(y1, y2); int endY_hv = Math.max(y1, y2);
        for (int x = startX_hv; x <= endX_hv; x++) for (int r = -passageRadius; r <= passageRadius; r++) addPassageTile(passageTiles, x, y1 + r);
        for (int y = startY_hv; y <= endY_hv; y++) for (int r = -passageRadius; r <= passageRadius; r++) addPassageTile(passageTiles, x2 + r, y);

        // Second approach: vertical then horizontal
        int startY_vh = Math.min(y1, y2); int endY_vh = Math.max(y1, y2);
        int startX_vh = Math.min(x1, x2); int endX_vh = Math.max(x1, x2);
        for (int y = startY_vh; y <= endY_vh; y++) for (int r = -passageRadius; r <= passageRadius; r++) addPassageTile(passageTiles, x1 + r, y);
        for (int x = startX_vh; x <= endX_vh; x++) for (int r = -passageRadius; r <= passageRadius; r++) addPassageTile(passageTiles, x, y2 + r);

        // Direct line approach (diagonal)
        List<Position> line = getLinePositions(x1, y1, x2, y2);
        for (Position p : line) for (int dy = -passageRadius; dy <= passageRadius; dy++) for (int dx = -passageRadius; dx <= passageRadius; dx++) addPassageTile(passageTiles, p.getX() + dx, p.getY() + dy);

        // Carve the passage tiles
        for (Position p : passageTiles) {
            cells[p.getY()][p.getX()] = '.'; // Force floor
            if (!floorPositions.contains(p)) floorPositions.add(p);
        }

        // Only clear a minimal area at the exact endpoints to ensure connectivity
        ensureClearArea(cells, x1, y1, endpointRadius, floorPositions);
        ensureClearArea(cells, x2, y2, endpointRadius, floorPositions);
    }

    protected void addPassageTile(Set<Position> tiles, int x, int y) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            tiles.add(new Position(x, y));
        }
    }



    // --- Element Placement (Full Methods) ---

    protected void placeTraps(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> criticalPaths = identifyCriticalPaths(grid, cells);
        Set<Position> usedPositions = new HashSet<>();
        int trapsPlaced = 0;
        // Aggregate all currently occupied positions
        usedPositions.addAll(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        usedPositions.addAll(grid.getEntities().keySet());
        usedPositions.addAll(grid.getObstaclePositions());
        if (grid.getEntrancePosition() != null) usedPositions.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) usedPositions.add(grid.getExitPosition());

        Collections.shuffle(availablePositions, random); // Shuffle the input list directly

        List<Position> candidates = new ArrayList<>(availablePositions); // Work with a copy for iteration

        for (Position pos : candidates) {
            if (trapsPlaced >= numTraps) break;
            if (usedPositions.contains(pos) || criticalPaths.contains(pos)) continue;
            // Note: Traps generally don't break connectivity unless they are pits '#'
            // We might refine wouldBreakConnectivity if certain traps are walls.
            // For now, assume traps are placed on existing floor.

            String trapType = trapTypes[random.nextInt(trapTypes.length)];
            String trapId = "trap" + (grid.getTraps().size() + 1);
            int trapDC = 10 + random.nextInt(8); // DC 10-17
            String trapDamage = (1 + random.nextInt(3)) + "d" + (4 + random.nextInt(3) * 2); // 1d4 to 3d8
            String description = generateTrapDescription(trapType, trapDC);
            Trap trap = new Trap(trapId, trapType, description);
            trap.addProperty("dc", String.valueOf(trapDC));
            trap.addProperty("damage", trapDamage);
            trap.addProperty("perception_dc", String.valueOf(trapDC + 2));
            trap.addProperty("disable_dc", String.valueOf(trapDC + 3));
            grid.addTrap(pos, trap);
            usedPositions.add(pos); // Mark as used for subsequent placements
            trapsPlaced++;
        }
        System.out.println("Placed " + trapsPlaced + " traps.");
    }

    protected void placePuzzles(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> criticalPaths = identifyCriticalPaths(grid, cells);
        Set<Position> usedPositions = new HashSet<>();
        int puzzlesPlaced = 0;
        usedPositions.addAll(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        usedPositions.addAll(grid.getEntities().keySet());
        usedPositions.addAll(grid.getObstaclePositions());
        if (grid.getEntrancePosition() != null) usedPositions.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) usedPositions.add(grid.getExitPosition());

        Collections.shuffle(availablePositions, random);
        List<Position> candidates = new ArrayList<>(availablePositions);

        for (Position pos : candidates) {
            if (puzzlesPlaced >= numPuzzles) break;
            if (usedPositions.contains(pos) || criticalPaths.contains(pos)) continue;
            // Puzzles usually don't break connectivity

            String puzzleType = puzzleTypes[random.nextInt(puzzleTypes.length)];
            String puzzleId = "puzzle" + (grid.getPuzzles().size() + 1);
            int puzzleDC = 12 + random.nextInt(8); // DC 12-19
            String description = generatePuzzleDescription(puzzleType, puzzleDC);
            Puzzle puzzle = new Puzzle(puzzleId, puzzleType, description);
            puzzle.addProperty("dc", String.valueOf(puzzleDC));
            puzzle.addProperty("investigation_dc", String.valueOf(puzzleDC - 2));
            grid.addPuzzle(pos, puzzle);
            usedPositions.add(pos);
            puzzlesPlaced++;
        }
        System.out.println("Placed " + puzzlesPlaced + " puzzles.");
    }

    protected void placeLoot(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> criticalPaths = identifyCriticalPaths(grid, cells);
        Set<Position> usedPositions = new HashSet<>();
        int lootPlaced = 0;
        usedPositions.addAll(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        usedPositions.addAll(grid.getEntities().keySet());
        usedPositions.addAll(grid.getObstaclePositions());
        if (grid.getEntrancePosition() != null) usedPositions.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) usedPositions.add(grid.getExitPosition());

        Collections.shuffle(availablePositions, random);
        List<Position> candidates = new ArrayList<>(availablePositions);

        for (Position pos : candidates) {
            if (lootPlaced >= numLoot) break;
            if (usedPositions.contains(pos) || criticalPaths.contains(pos)) continue;

            String lootId = "loot" + (grid.getLoot().size() + 1);
            int powerTierForDesc = calculateLootPowerTier(pos, grid);
            String containerDesc = generateLootDescription(powerTierForDesc);
            LootContainer loot = new LootContainer(lootId, containerDesc);

            // Add themed items to the loot container
            int numItems = 1 + random.nextInt(3); // 1-3 items per container
            for (int i = 0; i < numItems; i++) {
                // Determine power tier based on progress through dungeon
                int powerTier = calculateLootPowerTier(pos, grid);
                ThemeGeneratorFacade.ThemedItem item = themeGenerator.generateRandomItem(themeConfig, powerTier);
                loot.addItem(item.getName());

                // Store item properties
                for (Map.Entry<String, String> prop : item.getProperties().entrySet()) {
                    loot.addProperty("item_" + i + "_" + prop.getKey(), prop.getValue());
                }
            }

            grid.addLoot(pos, loot);
            usedPositions.add(pos);
            lootPlaced++;
        }
        System.out.println("Placed " + lootPlaced + " loot containers with themed items.");
    }

    /**
     * Calculate loot power tier based on position in dungeon
     */
    protected int calculateLootPowerTier(Position pos, Grid grid) {
        if (grid.getEntrancePosition() == null) return 0;

        // Calculate distance from entrance (normalized)
        double dx = pos.getX() - grid.getEntrancePosition().getX();
        double dy = pos.getY() - grid.getEntrancePosition().getY();
        double distance = Math.sqrt(dx * dx + dy * dy);
        double maxDistance = Math.sqrt(width * width + height * height);
        double progress = distance / maxDistance;

        // Map progress to power tier (0-3)
        if (progress < 0.25) return 0; // MUNDANE
        if (progress < 0.5) return 1;  // UNCOMMON
        if (progress < 0.75) return 2; // RARE
        return 3; // LEGENDARY
    }

    /**
     * Generate a descriptive text for a trap based on its type and DC.
     */
    protected String generateTrapDescription(String trapType, int dc) {
        String severity = dc >= 16 ? "deadly" : dc >= 13 ? "dangerous" : "simple";
        switch (trapType) {
            case "spike": return "A " + severity + " spike trap, with sharpened metal spikes concealed beneath a thin stone plate";
            case "pit": return "A " + severity + " pit trap, covered by a fragile wooden platform disguised to match the floor";
            case "fire": return "A " + severity + " fire trap, connected to a hidden reservoir of alchemist's fire that ignites when triggered";
            case "poison": return "A " + severity + " poison trap, fitted with needles coated in a paralytic toxin";
            case "arrow": return "A " + severity + " arrow trap, with crossbow mechanisms built into the walls that fire when a pressure plate is stepped on";
            case "falling": return "A " + severity + " falling trap, with a heavy stone block suspended above by a fraying rope";
            default: return "A " + severity + " " + trapType.replace('_', ' ') + " trap, cunningly hidden from view";
        }
    }

    /**
     * Generate a descriptive text for a puzzle based on its type and DC.
     */
    protected String generatePuzzleDescription(String puzzleType, int dc) {
        String difficulty = dc >= 17 ? "fiendishly complex" : dc >= 14 ? "challenging" : "straightforward";
        switch (puzzleType) {
            case "riddle": return "A " + difficulty + " riddle inscribed on the wall in an ancient script, requiring keen insight to decipher";
            case "lock": return "A " + difficulty + " mechanical lock with multiple tumblers and unusual keyhole shapes";
            case "code": return "A " + difficulty + " combination mechanism featuring rotating stone cylinders with arcane symbols";
            case "magic": return "A " + difficulty + " magical ward that shimmers with protective energy, requiring dispelling or a specific counter-phrase";
            case "pattern": return "A " + difficulty + " pattern of floor tiles that must be stepped on in the correct sequence to proceed";
            case "pressure": return "A " + difficulty + " set of pressure plates connected to the door mechanism, requiring the right weight distribution";
            default: return "A " + difficulty + " " + puzzleType.replace('_', ' ') + " puzzle requiring careful examination";
        }
    }

    /**
     * Generate a descriptive text for a loot container based on power tier.
     */
    protected String generateLootDescription(int powerTier) {
        switch (powerTier) {
            case 0: return "A worn wooden crate with rusted hinges";
            case 1: return "A sturdy iron-banded chest with a simple lock";
            case 2: return "An ornate gilded chest engraved with arcane symbols";
            case 3: return "A magnificent jewel-encrusted coffer radiating faint magical energy";
            default: return "A treasure container";
        }
    }

    protected void placeEntities(Grid grid, char[][] cells, List<Position> availablePositions) {
        System.out.println("Placing entities with CR-based distribution...");

        if (availablePositions.isEmpty()) {
            System.out.println("No floor positions available for entity placement.");
            return;
        }

        // Get entrance position for depth calculation
        Position entrance = grid.getEntrancePosition();
        if (entrance == null && !grid.getRooms().isEmpty()) {
            entrance = grid.getRooms().values().iterator().next().getCenterPosition();
        }

        // Calculate total dungeon XP budget
        int totalBudget = entityBudget.calculateDungeonBudget(grid.getRooms().size());
        System.out.println("Total XP budget for dungeon: " + totalBudget);

        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        List<Position> candidates = availablePositions.stream()
                .filter(p -> !usedPositions.contains(p))
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            System.out.println("No available positions for entities after filtering.");
            return;
        }

        Collections.shuffle(candidates, random);
        int entitiesPlaced = 0;

        // Place entities in each room
        for (Room room : grid.getRooms().values()) {
            if (entitiesPlaced >= numEntities) break;

            // Calculate room depth and budget
            double depth = entrance != null ?
                    crDistribution.calculateRoomDepth(room, entrance) : 0.5;
            int roomBudget = entityBudget.calculateRoomBudget(depth, totalBudget, grid.getRooms().size());

            // Check for boss placement
            boolean isBossRoom = crDistribution.shouldPlaceBoss(room, entrance, grid.getRooms().size());

            if (isBossRoom) {
                // Place boss entity
                String bossCR = crDistribution.getBossCR(depth);
                Position bossPos = findAvailablePositionInRoom(room, candidates, usedPositions);

                if (bossPos != null) {
                    Entity bossEntity = createEntityWithCR(bossCR, "BOSS_" + entitiesPlaced, true);
                    grid.addEntity(bossPos, bossEntity);
                    usedPositions.add(bossPos);
                    candidates.remove(bossPos);
                    entitiesPlaced++;

                    System.out.println("Placed BOSS (CR " + bossCR + ") in room " + room.getId() + " at depth " + String.format("%.2f", depth));

                    // Possibly add minions
                    if (random.nextBoolean() && entitiesPlaced < numEntities) {
                        double minionCR = Math.max(1, CRStatCalculator.parseCRToDouble(bossCR) - 3);
                        String minionCRStr = String.valueOf((int)minionCR);

                        int numMinions = 1 + random.nextInt(2); // 1-2 minions
                        for (int i = 0; i < numMinions && entitiesPlaced < numEntities; i++) {
                            Position minionPos = findAvailablePositionInRoom(room, candidates, usedPositions);
                            if (minionPos != null) {
                                Entity minion = createEntityWithCR(minionCRStr, "MINION_" + entitiesPlaced, false);
                                grid.addEntity(minionPos, minion);
                                usedPositions.add(minionPos);
                                candidates.remove(minionPos);
                                entitiesPlaced++;
                            }
                        }
                    }
                }
            } else {
                // Place regular entities based on CR distribution
                String selectedCR = crDistribution.selectCRForRoom(room, entrance);
                int entityCount = crDistribution.getEntityCountForRoom(room, selectedCR);

                for (int i = 0; i < entityCount && entitiesPlaced < numEntities; i++) {
                    Position entityPos = findAvailablePositionInRoom(room, candidates, usedPositions);

                    if (entityPos != null) {
                        Entity entity = createEntityWithCR(selectedCR, "E" + entitiesPlaced, false);
                        grid.addEntity(entityPos, entity);
                        usedPositions.add(entityPos);
                        candidates.remove(entityPos);
                        entitiesPlaced++;

                        if (entitiesPlaced % 5 == 0) {
                            System.out.println("Placed " + entitiesPlaced + " entities so far...");
                        }
                    }
                }
            }
        }

        System.out.println("Entity placement complete. Total entities: " + entitiesPlaced);
        System.out.println("CR distribution: " + getCRDistributionSummary(grid));
    }

    /**
     * Creates an entity with full stat block based on CR
     */
    protected Entity createEntityWithCR(String cr, String idSuffix, boolean isBoss) {
        String entityId = "entity_" + idSuffix;
        String entityType = isBoss ? "boss" : "monster";

        // Generate complete stat block
        ParsedAntlrData.EntityStatBlock statBlock = CRStatCalculator.generateStatBlock(cr, entityId, random);

        // Create entity with CR
        Entity entity = new Entity(entityId, entityType, statBlock.getName(), cr);
        entity.setStatBlock(statBlock);

        // Add boss properties
        if (isBoss) {
            entity.addProperty("is_boss", "true");
            entity.addProperty("boss_type", "primary");
        }

        return entity;
    }

    /**
     * Finds available position within a specific room
     */
    protected Position findAvailablePositionInRoom(Room room, List<Position> availablePositions,
                                                   Set<Position> usedPositions) {
        if (room == null || room.getPositions() == null) return null;

        Set<Position> roomPositions = new HashSet<>(room.getPositions());

        for (Position pos : availablePositions) {
            if (roomPositions.contains(pos) && !usedPositions.contains(pos)) {
                return pos;
            }
        }

        return null;
    }

    /**
     * Gets CR distribution summary for logging
     */
    protected String getCRDistributionSummary(Grid grid) {
        Map<String, Integer> crCounts = new HashMap<>();

        for (Entity entity : grid.getEntities().values()) {
            if (entity.isMonster()) {
                String cr = entity.getChallengeRating();
                crCounts.put(cr, crCounts.getOrDefault(cr, 0) + 1);
            }
        }

        StringBuilder summary = new StringBuilder();
        for (Map.Entry<String, Integer> entry : crCounts.entrySet()) {
            summary.append("CR ").append(entry.getKey()).append(": ").append(entry.getValue()).append(" | ");
        }

        return summary.toString();
    }


    /**
     * Computes all floor positions reachable from a starting position via BFS.
     * Only considers '.' tiles as walkable for reachability.
     *
     * @param cells The grid cells array
     * @param start The starting position (typically the entrance)
     * @return A set of all reachable floor positions
     */
    protected Set<Position> computeReachableFloorPositions(char[][] cells, Position start) {
        Set<Position> reachable = new HashSet<>();
        if (cells == null || start == null) return reachable;

        int h = cells.length;
        if (h == 0) return reachable;
        int w = cells[0].length;
        if (w == 0) return reachable;

        int sx = start.getX();
        int sy = start.getY();
        if (sx < 0 || sx >= w || sy < 0 || sy >= h || !GridGenerator.isWalkableCell(cells[sy][sx])) {
            return reachable;
        }

        Queue<Position> queue = new LinkedList<>();
        queue.add(start);
        reachable.add(start);

        int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && GridGenerator.isWalkableCell(cells[ny][nx])) {
                    Position neighbor = new Position(nx, ny);
                    if (reachable.add(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }
        }

        return reachable;
    }

    /**
     * Collects all positions currently occupied by various grid elements.
     *
     * @param grid The Grid object
     * @return A set of all positions that are currently occupied by any entity
     */
    private Set<Position> getUsedPositions(Grid grid) {
        Set<Position> used = new HashSet<>();
        if (grid == null) return used;

        // Add positions from various element maps, checking for null maps
        if (grid.getTraps() != null) used.addAll(grid.getTraps().keySet());
        if (grid.getPuzzles() != null) used.addAll(grid.getPuzzles().keySet());
        if (grid.getLoot() != null) used.addAll(grid.getLoot().keySet());
        if (grid.getEntities() != null) used.addAll(grid.getEntities().keySet());
        if (grid.getObjects() != null) used.addAll(grid.getObjects().keySet());
        if (grid.getObstaclePositions() != null) used.addAll(grid.getObstaclePositions());
        if (grid.getPassagePositions() != null) used.addAll(grid.getPassagePositions().keySet());

        // Add entrance and exit if they exist
        if (grid.getEntrancePosition() != null) used.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) used.add(grid.getExitPosition());

        return used;
    }

    /**
     * Places magical features in the dungeon
     * @param grid The grid object
     * @param cells The cells array
     * @param availablePositions List of possible positions for placement
     */
    protected void placeMagicalFeatures(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        int featuresPlaced = 0;

        // Magical feature types with symbols and descriptions
        Map<String, Character> featureSymbols = new HashMap<>();
        featureSymbols.put("arcane_rune", '≈');
        featureSymbols.put("sacred_shrine", '†');
        featureSymbols.put("corrupted_area", '∞');
        featureSymbols.put("magic_circle", '○');
        featureSymbols.put("planar_gate", '◊');
        featureSymbols.put("ley_line", '═');
        featureSymbols.put("summoning_circle", '☆');
        featureSymbols.put("teleportation_pad", '◈');

        // Descriptions for each magical feature type
        Map<String, String> featureDescriptions = new HashMap<>();
        featureDescriptions.put("arcane_rune", "A glowing magical rune inscribed on the floor");
        featureDescriptions.put("sacred_shrine", "A small shrine dedicated to a deity");
        featureDescriptions.put("corrupted_area", "An area tainted by dark magic");
        featureDescriptions.put("magic_circle", "A perfect circle of arcane symbols");
        featureDescriptions.put("planar_gate", "A shimmering portal to another plane");
        featureDescriptions.put("ley_line", "A visible current of magical energy");
        featureDescriptions.put("summoning_circle", "A ritual circle used for summoning creatures");
        featureDescriptions.put("teleportation_pad", "A magical teleportation platform");

        Collections.shuffle(availablePositions, random);
        List<Position> candidates = new ArrayList<>(availablePositions);

        for (Position pos : candidates) {
            if (featuresPlaced >= numMagicalFeatures) break;
            if (usedPositions.contains(pos)) continue;

            // Select a random feature type
            String[] featureTypes = magicalFeatureTypes;
            String featureType = featureTypes[random.nextInt(featureTypes.length)];
            String featureId = "magical_" + (featuresPlaced + 1);
            String description = featureDescriptions.getOrDefault(featureType, "A magical feature");

            // Create feature
            InteractiveObject feature = new InteractiveObject(featureId, featureType, description);
            feature.setPosition(pos);

            // Set special symbol
            char symbol = featureSymbols.getOrDefault(featureType, 'M');
            feature.setSymbol(symbol);

            // Add category and effect properties
            feature.addProperty("category", "magical");
            feature.addProperty("visibility", "always"); // Some features might be hidden

            // Add specific effects based on type
            switch (featureType) {
                case "arcane_rune":
                    feature.addProperty("effect", "MAGIC_BOOST");
                    feature.addProperty("power", String.valueOf(5 + random.nextInt(10)));
                    break;
                case "sacred_shrine":
                    feature.addProperty("effect", "HEALING");
                    feature.addProperty("healing_amount", String.valueOf(10 + random.nextInt(20)));
                    break;
                case "corrupted_area":
                    feature.addProperty("effect", "DAMAGE");
                    feature.addProperty("damage_amount", String.valueOf(5 + random.nextInt(10)));
                    break;
                case "magic_circle":
                    feature.addProperty("effect", "PROTECTION");
                    feature.addProperty("protection_level", String.valueOf(1 + random.nextInt(3)));
                    break;
                case "planar_gate":
                    feature.addProperty("effect", "TRANSPORT");
                    feature.addProperty("destination", "Unknown Plane");
                    feature.addProperty("active", "false");
                    break;
                case "ley_line":
                    feature.addProperty("effect", "MANA_REGEN");
                    feature.addProperty("regen_rate", String.valueOf(2 + random.nextInt(5)));
                    break;
                case "summoning_circle":
                    feature.addProperty("effect", "SUMMON");
                    feature.addProperty("creature_type", "random");
                    feature.addProperty("used", "false");
                    break;
                case "teleportation_pad":
                    feature.addProperty("effect", "TELEPORT");
                    feature.addProperty("range", "local");
                    feature.addProperty("target_x", "-1");
                    feature.addProperty("target_y", "-1");
                    break;
            }

            // Add to grid
            grid.addObject(pos, feature);
            usedPositions.add(pos);
            featuresPlaced++;
        }

        System.out.println("Placed " + featuresPlaced + " magical features.");
    }

    /**
     * Places natural features in the dungeon
     * @param grid The grid object
     * @param cells The cells array
     * @param availablePositions List of possible positions for placement
     */
    protected void placeNaturalFeatures(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        int featuresPlaced = 0;

        // Natural feature types with symbols
        Map<String, Character> featureSymbols = new HashMap<>();
        featureSymbols.put("vegetation", '♣');
        featureSymbols.put("rock_formation", '▲');
        featureSymbols.put("chasm", '▼');
        featureSymbols.put("bridge", '═');
        featureSymbols.put("slope", '╱');
        featureSymbols.put("alcove", '∩');
        featureSymbols.put("pillar", '◯');
        featureSymbols.put("ledge", '▬');
        featureSymbols.put("stalactite", '↓');
        featureSymbols.put("stalagmite", '↑');

        // Descriptions for natural features
        Map<String, String> featureDescriptions = new HashMap<>();
        featureDescriptions.put("vegetation", "Moss and fungi growing on the walls");
        featureDescriptions.put("rock_formation", "Natural rock outcropping");
        featureDescriptions.put("chasm", "A deep crack in the floor");
        featureDescriptions.put("bridge", "A natural stone bridge");
        featureDescriptions.put("slope", "An inclined surface");
        featureDescriptions.put("alcove", "A small recessed area");
        featureDescriptions.put("pillar", "A natural stone pillar");
        featureDescriptions.put("ledge", "A narrow ledge along the wall");
        featureDescriptions.put("stalactite", "Rock formation hanging from ceiling");
        featureDescriptions.put("stalagmite", "Rock formation rising from floor");

        Collections.shuffle(availablePositions, random);
        List<Position> candidates = new ArrayList<>(availablePositions);

        for (Position pos : candidates) {
            if (featuresPlaced >= numNaturalFeatures) break;
            if (usedPositions.contains(pos)) continue;

            // Select a random feature type based on biome
            String featureType = selectNaturalFeatureForBiome();
            String featureId = "natural_" + (featuresPlaced + 1);
            String description = featureDescriptions.getOrDefault(featureType, "A natural feature");

            // Create feature
            InteractiveObject feature = new InteractiveObject(featureId, featureType, description);
            feature.setPosition(pos);

            // Set symbol
            char symbol = featureSymbols.getOrDefault(featureType, '■');
            feature.setSymbol(symbol);

            // Add properties
            feature.addProperty("category", "natural");
            feature.addProperty("passable", isFeaturePassable(featureType) ? "true" : "false");

            // Add specific properties based on type
            switch (featureType) {
                case "vegetation":
                    feature.addProperty("concealment", "partial");
                    feature.addProperty("flammable", "true");
                    break;
                case "chasm":
                    feature.addProperty("depth", String.valueOf(10 + random.nextInt(40)));
                    feature.addProperty("jumpable", random.nextBoolean() ? "true" : "false");
                    break;
                case "bridge":
                    feature.addProperty("stability", String.valueOf(70 + random.nextInt(30)));
                    feature.addProperty("width", "narrow");
                    break;
                case "slope":
                    feature.addProperty("angle", String.valueOf(15 + random.nextInt(45)));
                    feature.addProperty("slippery", random.nextBoolean() ? "true" : "false");
                    break;
                case "alcove":
                    feature.addProperty("hidden", random.nextBoolean() ? "true" : "false");
                    feature.addProperty("size", "small");
                    break;
                case "pillar":
                    feature.addProperty("structural", "true");
                    feature.addProperty("diameter", String.valueOf(1 + random.nextInt(3)));
                    break;
                case "stalactite":
                case "stalagmite":
                    feature.addProperty("sharp", "true");
                    feature.addProperty("mineral", random.nextBoolean() ? "limestone" : "crystal");
                    break;
            }

            // Add to grid
            grid.addObject(pos, feature);
            usedPositions.add(pos);
            featuresPlaced++;
        }

        System.out.println("Placed " + featuresPlaced + " natural features.");
    }

    /**
     * Places resource nodes in the dungeon
     * @param grid The grid object
     * @param cells The cells array
     * @param availablePositions List of possible positions for placement
     */
    protected void placeResourceNodes(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> usedPositions = new HashSet<>(getUsedPositions(grid));
        int nodesPlaced = 0;

        // Resource node types with symbols
        Map<String, Character> resourceSymbols = new HashMap<>();
        resourceSymbols.put("metal_ore", '◆');
        resourceSymbols.put("herbs", '❀');
        resourceSymbols.put("gems", '♦');
        resourceSymbols.put("woodpile", '▬');
        resourceSymbols.put("water_source", '≈');
        resourceSymbols.put("magic_crystal", '✦');
        resourceSymbols.put("fossil", '⚈');
        resourceSymbols.put("food_source", '☼');
        resourceSymbols.put("enchanted_material", '✧');

        // Resource descriptions
        Map<String, String> resourceDescriptions = new HashMap<>();
        resourceDescriptions.put("metal_ore", "A vein of valuable metal ore");
        resourceDescriptions.put("herbs", "Medicinal herbs growing here");
        resourceDescriptions.put("gems", "Precious gems embedded in the wall");
        resourceDescriptions.put("woodpile", "A pile of usable wood");
        resourceDescriptions.put("water_source", "A fresh water spring");
        resourceDescriptions.put("magic_crystal", "Crystals pulsing with magical energy");
        resourceDescriptions.put("fossil", "Ancient fossilized remains");
        resourceDescriptions.put("food_source", "Edible mushrooms or roots");
        resourceDescriptions.put("enchanted_material", "Materials infused with magic");

        Collections.shuffle(availablePositions, random);
        List<Position> candidates = new ArrayList<>(availablePositions);

        for (Position pos : candidates) {
            if (nodesPlaced >= numResourceNodes) break;
            if (usedPositions.contains(pos)) continue;

            // Select resource type based on biome
            String resourceType = selectResourceForBiome();
            String resourceId = "resource_" + (nodesPlaced + 1);
            String description = resourceDescriptions.getOrDefault(resourceType, "A resource node");

            // Create resource node
            InteractiveObject resource = new InteractiveObject(resourceId, resourceType, description);
            resource.setPosition(pos);

            // Set symbol
            char symbol = resourceSymbols.getOrDefault(resourceType, '●');
            resource.setSymbol(symbol);

            // Add properties
            resource.addProperty("category", "resource");
            resource.addProperty("harvestable", "true");
            resource.addProperty("quantity", String.valueOf(1 + random.nextInt(5)));
            resource.addProperty("quality", getRandomQuality());

            // Add specific properties based on type
            switch (resourceType) {
                case "metal_ore":
                    String metalType = getRandomMetal();
                    resource.addProperty("metal_type", metalType);
                    resource.addProperty("tool_required", "pickaxe");
                    break;
                case "herbs":
                    resource.addProperty("herb_type", getRandomHerb());
                    resource.addProperty("medicinal", "true");
                    break;
                case "gems":
                    resource.addProperty("gem_type", getRandomGem());
                    resource.addProperty("value", String.valueOf(50 + random.nextInt(450)));
                    break;
                case "water_source":
                    resource.addProperty("purity", random.nextBoolean() ? "clean" : "murky");
                    resource.addProperty("replenishing", "true");
                    break;
                case "magic_crystal":
                    resource.addProperty("magic_school", getRandomMagicSchool());
                    resource.addProperty("power_level", String.valueOf(1 + random.nextInt(10)));
                    break;
                case "food_source":
                    resource.addProperty("edible", "true");
                    resource.addProperty("nutrition", String.valueOf(5 + random.nextInt(15)));
                    break;
            }

            // Add to grid
            grid.addObject(pos, resource);
            usedPositions.add(pos);
            nodesPlaced++;
        }

        System.out.println("Placed " + nodesPlaced + " resource nodes.");
    }

    // Helper methods for feature and resource placement

    private String selectNaturalFeatureForBiome() {
        String biome = parameters.containsKey("biomeType") ?
                parameters.get("biomeType").toString() : "dungeon";

        switch (biome) {
            case "cave":
                String[] caveFeatures = {"stalactite", "stalagmite", "rock_formation",
                        "chasm", "alcove", "pillar"};
                return caveFeatures[random.nextInt(caveFeatures.length)];
            case "forest":
                String[] forestFeatures = {"vegetation", "fallen_tree", "rock_formation",
                        "slope", "alcove"};
                return forestFeatures[random.nextInt(forestFeatures.length)];
            case "mountain":
                String[] mountainFeatures = {"rock_formation", "chasm", "bridge",
                        "slope", "ledge", "pillar"};
                return mountainFeatures[random.nextInt(mountainFeatures.length)];
            default:
                return naturalFeatureTypes[random.nextInt(naturalFeatureTypes.length)];
        }
    }

    private String selectResourceForBiome() {
        String biome = parameters.containsKey("biomeType") ?
                parameters.get("biomeType").toString() : "dungeon";

        switch (biome) {
            case "cave":
                String[] caveResources = {"metal_ore", "gems", "water_source",
                        "magic_crystal", "fossil"};
                return caveResources[random.nextInt(caveResources.length)];
            case "forest":
                String[] forestResources = {"herbs", "woodpile", "water_source",
                        "food_source", "enchanted_material"};
                return forestResources[random.nextInt(forestResources.length)];
            case "desert":
                String[] desertResources = {"gems", "fossil", "magic_crystal",
                        "metal_ore"};
                return desertResources[random.nextInt(desertResources.length)];
            case "swamp":
                String[] swampResources = {"herbs", "water_source", "food_source",
                        "enchanted_material"};
                return swampResources[random.nextInt(swampResources.length)];
            default:
                return resourceTypes[random.nextInt(resourceTypes.length)];
        }
    }

    private boolean isFeaturePassable(String featureType) {
        switch (featureType) {
            case "chasm":
            case "pillar":
            case "rock_formation":
                return false;
            case "vegetation":
            case "slope":
            case "bridge":
            case "alcove":
            case "ledge":
                return true;
            case "stalactite":
            case "stalagmite":
                // Random chance of being passable
                return random.nextBoolean();
            default:
                return true;
        }
    }

    private String getRandomQuality() {
        String[] qualities = {"poor", "common", "uncommon", "rare", "exceptional"};
        // Weighted selection favoring common qualities
        int roll = random.nextInt(100);
        if (roll < 30) return qualities[0];      // 30% poor
        else if (roll < 60) return qualities[1]; // 30% common
        else if (roll < 80) return qualities[2]; // 20% uncommon
        else if (roll < 95) return qualities[3]; // 15% rare
        else return qualities[4];                 // 5% exceptional
    }

    private String getRandomMetal() {
        String[] metals = {"iron", "copper", "silver", "gold", "mithril", "adamantine"};
        // Weighted selection
        int roll = random.nextInt(100);
        if (roll < 40) return metals[0];      // 40% iron
        else if (roll < 70) return metals[1]; // 30% copper
        else if (roll < 85) return metals[2]; // 15% silver
        else if (roll < 95) return metals[3]; // 10% gold
        else if (roll < 99) return metals[4]; // 4% mithril
        else return metals[5];                 // 1% adamantine
    }

    private String getRandomHerb() {
        String[] herbs = {"healing_moss", "nightshade", "bloodroot", "silverleaf",
                "dreamflower", "thornweed", "glowcap", "ironbark"};
        return herbs[random.nextInt(herbs.length)];
    }

    private String getRandomGem() {
        String[] gems = {"quartz", "amethyst", "ruby", "emerald", "sapphire",
                "diamond", "topaz", "opal", "jade", "obsidian"};
        // Weighted selection
        int roll = random.nextInt(100);
        if (roll < 30) return gems[0];      // 30% quartz
        else if (roll < 50) return gems[1]; // 20% amethyst
        else if (roll < 65) return gems[9]; // 15% obsidian
        else if (roll < 75) return gems[6]; // 10% topaz
        else if (roll < 83) return gems[8]; // 8% jade
        else if (roll < 90) return gems[7]; // 7% opal
        else if (roll < 95) return gems[2]; // 5% ruby
        else if (roll < 98) return gems[3]; // 3% emerald
        else if (roll < 99) return gems[4]; // 1% sapphire
        else return gems[5];                 // 1% diamond
    }

    private String getRandomMagicSchool() {
        String[] schools = {"evocation", "necromancy", "transmutation", "illusion",
                "divination", "abjuration", "conjuration", "enchantment"};
        return schools[random.nextInt(schools.length)];
    }
    protected void placeObstacles(Grid grid, char[][] cells, List<Position> availablePositions) {
        Set<Position> criticalPaths = identifyCriticalPaths(grid, cells);
        Set<Position> usedPositions = new HashSet<>(); // Aggregate all currently occupied positions
        usedPositions.addAll(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        usedPositions.addAll(grid.getEntities().keySet());
        usedPositions.addAll(grid.getObstaclePositions()); // Include previously placed obstacles
        if (grid.getEntrancePosition() != null) usedPositions.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) usedPositions.add(grid.getExitPosition());

        int obstaclesPlaced = 0;
        int attempts = 0;
        int maxAttempts = availablePositions.size() * 3; // Increased max attempts

        List<Position> currentAvailable = new ArrayList<>(availablePositions); // Work on a copy
        Collections.shuffle(currentAvailable, random);

        while (obstaclesPlaced < numObstacles && attempts < maxAttempts && !currentAvailable.isEmpty()) {
            attempts++;
            Position mainPosition = currentAvailable.remove(0); // Take from the shuffled list

            int sizeType = random.nextInt(4);
            int obstacleWidth = (sizeType == 1 || sizeType == 3) ? 2 : 1;
            int obstacleHeight = (sizeType == 2 || sizeType == 3) ? 2 : 1;

            boolean canPlace = true;
            List<Position> obstaclePositions = new ArrayList<>();

            for (int dy = 0; dy < obstacleHeight; dy++) {
                for (int dx = 0; dx < obstacleWidth; dx++) {
                    int checkX = mainPosition.getX() + dx;
                    int checkY = mainPosition.getY() + dy;
                    Position checkPos = new Position(checkX, checkY);

                    if (checkX < 0 || checkX >= width || checkY < 0 || checkY >= height ||
                            cells[checkY][checkX] != '.' || // Must be floor
                            usedPositions.contains(checkPos) ||
                            criticalPaths.contains(checkPos) ||
                            wouldBreakConnectivity(grid, cells, checkPos)) { // Check connectivity break
                        canPlace = false;
                        break;
                    }
                    obstaclePositions.add(checkPos);
                }
                if (!canPlace) break;
            }

            if (canPlace) {
                String obstacleType = obstacleTypes[random.nextInt(obstacleTypes.length)];
                String obstacleId = "obstacle" + (grid.getObstacles().size() + 1);
                Obstacle obstacle = new Obstacle(obstacleId, obstacleType, obstaclePositions);
                obstacle.addProperty("width", String.valueOf(obstacleWidth));
                obstacle.addProperty("height", String.valueOf(obstacleHeight));
                obstacle.addProperty("description", "A " + obstacleType);

                grid.addObstacle(obstacleId, obstacle);

                for (Position pos : obstaclePositions) {
                    grid.setCellValue(pos, 'F'); // Mark on grid
                    usedPositions.add(pos); // Add to used list for subsequent checks
                    // No need to remove from currentAvailable again as we took mainPosition out
                }
                obstaclesPlaced++;
                attempts = 0; // Reset attempts after success
                System.out.println("Placed obstacle " + obstacleId + " of size " + obstacleWidth + "x" + obstacleHeight);
            }
            // If cannot place, mainPosition was already removed from currentAvailable, continue loop
        }
        System.out.println("Placed " + obstaclesPlaced + " obstacles.");
    }


    protected void placeAdditionalPassages(Grid grid) {
        if (numPassages <= 0 || grid.getRooms().size() < 2) return;
        System.out.println("Placing " + numPassages + " additional/secret passages.");
        int passagesPlaced = 0;
        String[] passageTypes = {"secret_door", "hidden_tunnel", "teleporter", "trap_door"};
        List<Room> rooms = new ArrayList<>(grid.getRooms().values());
        rooms.removeIf(r -> r.getCenterPosition() == null);
        int maxAttempts = numPassages * 10; int attempts = 0;
        while (passagesPlaced < numPassages && attempts < maxAttempts && rooms.size() >= 2) {
            attempts++;
            int idx1 = random.nextInt(rooms.size());
            int idx2 = random.nextInt(rooms.size());
            if (idx1 == idx2) continue;
            Room room1 = rooms.get(idx1); Room room2 = rooms.get(idx2);
            Position pos1 = room1.getCenterPosition(); Position pos2 = room2.getCenterPosition();

            // Check if already connected by ANY passage using centers
            boolean alreadyConnected = false;
            for (Passage p : grid.getPassages().values()) {
                if ((Objects.equals(p.getFromPosition(), pos1) && Objects.equals(p.getToPosition(), pos2)) ||
                        (Objects.equals(p.getFromPosition(), pos2) && Objects.equals(p.getToPosition(), pos1))) {
                    alreadyConnected = true;
                    break;
                }
            }
            if (alreadyConnected) continue;

            String passageType = passageTypes[random.nextInt(passageTypes.length)];
            String passageId = "secret" + (grid.getPassages().size() + 1); // Base ID on total passages
            Passage passage = new Passage(passageId, passageType, "A " + passageType);
            passage.setFromPosition(pos1); passage.setToPosition(pos2);
            passage.setBidirectional(random.nextBoolean());
            passage.setStatus(random.nextBoolean() ? "hidden" : "locked");
            grid.addPassage(passage);
            passagesPlaced++;
            System.out.println("Added secret passage " + passageId + " between " + room1.getId() + " and " + room2.getId());
            // NOTE: This method does NOT carve a physical path for these passages.
            // They exist only in the Grid model unless explicitly carved elsewhere.
        }
        System.out.println("Placed " + passagesPlaced + " additional passages.");
    }

    // --- Element Placement Helpers ---

    protected boolean wouldBreakConnectivity(Grid grid, char[][] cells, Position position) {
        if (grid.getRooms().size() <= 1 || position == null ||
                position.getX() < 0 || position.getX() >= width || position.getY() < 0 || position.getY() >= height) {
            return false;
        }
        // Only check if the target position is currently walkable
        if (!isWalkable(cells[position.getY()][position.getX()])) {
            return false;
        }

        char originalChar = cells[position.getY()][position.getX()];
        cells[position.getY()][position.getX()] = '#'; // Temporarily treat as wall

        // Check connectivity using the reliable BFS method
        boolean stillConnected = verifyPhysicalConnectivity(grid, cells);

        cells[position.getY()][position.getX()] = originalChar; // Restore original
        return !stillConnected; // Returns true if connectivity WAS broken
    }

    protected Set<Position> identifyCriticalPaths(Grid grid, char[][] cells) {
        Set<Position> criticalPaths = new HashSet<>(grid.getAllCorridorPositions());
        if (grid.getEntrancePosition() != null) addVicinity(criticalPaths, grid.getEntrancePosition(), 1);
        if (grid.getExitPosition() != null) addVicinity(criticalPaths, grid.getExitPosition(), 1);
        for (Room r : grid.getRooms().values()) {
            Position center = r.getCenterPosition();
            if (center != null) addVicinity(criticalPaths, center, 1);
        }
        return criticalPaths;
    }

    protected void addVicinity(Set<Position> positions, Position center, int radius) {
        if (center == null) return;
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int x = center.getX() + dx;
                int y = center.getY() + dy;
                if (x >= 0 && x < width && y >= 0 && y < height) {
                    positions.add(new Position(x, y));
                }
            }
        }
    }



    // --- General Helpers ---

    protected Position findWalkableInRoom(Room room, char[][] cells) {
        if (room == null) return null;
        Position center = room.getCenterPosition();
        if (center != null && center.getX() >= 0 && center.getX() < width && center.getY() >= 0 && center.getY() < height && isWalkable(cells[center.getY()][center.getX()])) {
            return center;
        }
        if (room.getPositions() != null) {
            for (Position pos : room.getPositions()) {
                if (pos != null && pos.getX() >= 0 && pos.getX() < width && pos.getY() >= 0 && pos.getY() < height && isWalkable(cells[pos.getY()][pos.getX()])) {
                    return pos;
                }
            }
        }
        return center; // Fallback to center even if not walkable/null
    }

    protected Position findClosestWalkable(List<Position> region, int targetX, int targetY, char[][] cells) {
        Position closest = null;
        int minDistanceSq = Integer.MAX_VALUE;
        if (region == null) return null;
        for (Position pos : region) {
            if (pos == null) continue;
            if (pos.getX() >= 0 && pos.getX() < width && pos.getY() >= 0 && pos.getY() < height && isWalkable(cells[pos.getY()][pos.getX()])) {
                int dx = pos.getX() - targetX;
                int dy = pos.getY() - targetY;
                int distSq = dx * dx + dy * dy;
                if (distSq < minDistanceSq) {
                    minDistanceSq = distSq;
                    closest = pos;
                }
            }
        }
        return closest;
    }

    protected void ensureClearArea(char[][] cells, int centerX, int centerY, int radius, List<Position> floorPositions) {
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int x = centerX + dx;
                int y = centerY + dy;
                if (x >= 0 && x < width && y >= 0 && y < height) {
                    if (cells[y][x] != '.') {
                        cells[y][x] = '.';
                        Position pos = new Position(x, y);
                        if (!floorPositions.contains(pos)) floorPositions.add(pos);
                    }
                }
            }
        }
    }

    protected List<Position> getLinePositions(int x1, int y1, int x2, int y2) {
        List<Position> positions = new ArrayList<>();
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx - dy;
        int curX = x1;
        int curY = y1;
        while (true) {
            positions.add(new Position(curX, curY));
            if (curX == x2 && curY == y2) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; curX += sx; }
            if (e2 < dx) { err += dx; curY += sy; }
        }
        return positions;
    }

    protected void addRandomAdditionalConnections(Grid grid, char[][] cells, List<Position> roomCenters, List<Position> floorPositions, List<int[]> existingPassagesIndices) {
        if (roomCenters.size() < 3) return;
        int additionalConnectionsCount = Math.min(random.nextInt(roomCenters.size() / 2) + 1, 3);
        Set<String> connectedPairs = new HashSet<>();
        if (existingPassagesIndices != null) {
            for (int[] passageIndices : existingPassagesIndices) {
                if(passageIndices != null && passageIndices.length == 2) // Basic check
                    connectedPairs.add(Math.min(passageIndices[0], passageIndices[1]) + "-" + Math.max(passageIndices[0], passageIndices[1]));
            }
        }

        int extraPassagesAdded = 0;
        int maxAttempts = roomCenters.size() * 5;
        int attempts = 0;
        while (extraPassagesAdded < additionalConnectionsCount && attempts < maxAttempts) {
            attempts++;
            int roomAIdx = random.nextInt(roomCenters.size());
            int roomBIdx = random.nextInt(roomCenters.size());
            String pairKey = Math.min(roomAIdx, roomBIdx) + "-" + Math.max(roomAIdx, roomBIdx);

            if (roomAIdx == roomBIdx || connectedPairs.contains(pairKey)) continue;

            Position fromPos = roomCenters.get(roomAIdx);
            Position toPos = roomCenters.get(roomBIdx);
            if (fromPos == null || toPos == null) continue; // Skip if center is null


            System.out.println("Adding extra connection between room " + roomAIdx + " and " + roomBIdx);
            carveGuaranteedWidePassage(cells, fromPos.getX(), fromPos.getY(), toPos.getX(), toPos.getY(), floorPositions);

            String passageId = "PS_extra" + extraPassagesAdded;
            Passage passage = new Passage(passageId, "corridor", "Additional corridor loop");
            passage.setFromPosition(fromPos); passage.setToPosition(toPos);
            passage.addProperty("width", "3"); passage.addProperty("type", "loop");
            grid.addPassage(passage);

            connectedPairs.add(pairKey);
            extraPassagesAdded++;
        }
        System.out.println("Added " + extraPassagesAdded + " extra connections.");
    }


    protected void floodFillRegion(char[][] cells, boolean[][] visited, int x, int y, Set<Position> region) {
        Queue<Position> queue = new LinkedList<>();
        Position start = new Position(x, y);
        if (x < 0 || x >= width || y < 0 || y >= height || visited[y][x] || !isWalkable(cells[y][x])) return;
        queue.add(start); visited[y][x] = true; region.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0]; int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height &&
                        isWalkable(cells[ny][nx]) && !visited[ny][nx]) {
                    Position next = new Position(nx, ny);
                    visited[ny][nx] = true; region.add(next); queue.add(next);
                }
            }
        }
    }





    // --- MST/Union-Find Methods ---
    protected int find(int[] parent, int i) {
        if (parent[i] == i) return i;
        return parent[i] = find(parent, parent[i]);
    }
    protected int findRoot(int[] parent, int i) { return find(parent, i); }
    protected void union(int[] parent, int i, int j) {
        int root_i = find(parent, i); int root_j = find(parent, j);
        if (root_i != root_j) parent[root_j] = root_i;
    }
    protected void unionSets(int[] parent, int i, int j) { union(parent, i, j); }



} // End of DefaultDungeonGenerator class