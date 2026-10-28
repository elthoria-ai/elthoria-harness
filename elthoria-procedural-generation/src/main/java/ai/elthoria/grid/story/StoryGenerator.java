package ai.elthoria.grid.story;

import ai.elthoria.grid.model.Entity;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.LootContainer;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * StoryGenerator class that generates narrative context based on grid properties,
 * biome type, and entity distribution. Includes theme selection, conflict generation,
 * and story element creation.
 */
public class StoryGenerator {
    private Random random;
    private Map<String, StoryTheme> themes;
    private Map<String, List<String>> biomeThemes;
    private Map<String, Object> currentContext;
    
    // Default values for num parameters
    private static final int DEFAULT_STORY_BEATS = 5;
    private static final int DEFAULT_STORY_ELEMENTS = 4;
    private static final int DEFAULT_STORY_NPCS = 2;
    
    // Story element types
    public enum ElementType {
        LORE, CONFLICT, MOTIVATION, BACKSTORY, TWIST, REVELATION, FORESHADOWING
    }
    
    // Story themes
    public static class StoryTheme {
        private String id;
        private String name;
        private String description;
        private List<String> conflicts;
        private List<String> motivations;
        private List<String> twists;
        private Map<String, String> narrativeElements;
        
        public StoryTheme(String id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.conflicts = new ArrayList<>();
            this.motivations = new ArrayList<>();
            this.twists = new ArrayList<>();
            this.narrativeElements = new HashMap<>();
        }
        
        // Getters and setters
        public String getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public List<String> getConflicts() { return conflicts; }
        public List<String> getMotivations() { return motivations; }
        public List<String> getTwists() { return twists; }
        public Map<String, String> getNarrativeElements() { return narrativeElements; }
    }
    
    public StoryGenerator() {
        this.random = new Random();
        this.themes = new HashMap<>();
        this.biomeThemes = new HashMap<>();
        this.currentContext = new HashMap<>();
        initializeThemes();
        initializeBiomeThemes();
    }
    
    public StoryGenerator(long seed) {
        this.random = new Random(seed);
        this.themes = new HashMap<>();
        this.biomeThemes = new HashMap<>();
        this.currentContext = new HashMap<>();
        initializeThemes();
        initializeBiomeThemes();
    }
    
    /**
     * Initialize story themes
     */
    private void initializeThemes() {
        // Ancient Curse Theme
        StoryTheme ancientCurse = new StoryTheme("ancient_curse", 
            "Ancient Curse", 
            "A terrible curse plagues this place, cast by forgotten powers");
        ancientCurse.conflicts.add("The curse spreads, corrupting all it touches");
        ancientCurse.conflicts.add("Cursed guardians protect the source of evil");
        ancientCurse.conflicts.add("Time is running out before the curse becomes permanent");
        ancientCurse.motivations.add("Break the curse to save the realm");
        ancientCurse.motivations.add("Discover the origin of the curse");
        ancientCurse.motivations.add("Prevent the curse from spreading");
        ancientCurse.twists.add("The curse was originally a blessing gone wrong");
        ancientCurse.twists.add("The one who cast the curse is also its victim");
        ancientCurse.twists.add("Breaking the curse requires a terrible sacrifice");
        themes.put("ancient_curse", ancientCurse);
        
        // Lost Civilization Theme
        StoryTheme lostCiv = new StoryTheme("lost_civilization",
            "Lost Civilization",
            "Ruins of a once-great civilization hold secrets and dangers");
        lostCiv.conflicts.add("Ancient defenses still protect long-dead secrets");
        lostCiv.conflicts.add("Rival explorers seek the same treasures");
        lostCiv.conflicts.add("The civilization fell for a reason that still threatens");
        lostCiv.motivations.add("Uncover lost knowledge and technology");
        lostCiv.motivations.add("Find the legendary treasure vault");
        lostCiv.motivations.add("Learn why the civilization fell");
        lostCiv.twists.add("The civilization's descendants still live in hiding");
        lostCiv.twists.add("Their greatest achievement was their downfall");
        lostCiv.twists.add("The ruins are actually a prison for something terrible");
        themes.put("lost_civilization", lostCiv);
        
        // Demonic Invasion Theme
        StoryTheme demonicInvasion = new StoryTheme("demonic_invasion",
            "Demonic Invasion",
            "Dark forces from another realm threaten to break through");
        demonicInvasion.conflicts.add("Demons pour through weakening barriers");
        demonicInvasion.conflicts.add("Cultists work to complete the summoning");
        demonicInvasion.conflicts.add("The invasion has already begun in secret");
        demonicInvasion.motivations.add("Seal the portal before it's too late");
        demonicInvasion.motivations.add("Stop the cult's dark ritual");
        demonicInvasion.motivations.add("Find the artifact that can banish demons");
        demonicInvasion.twists.add("The demon lord was once a hero");
        demonicInvasion.twists.add("Someone on your side opened the portal");
        demonicInvasion.twists.add("Defeating the demons requires demonic power");
        themes.put("demonic_invasion", demonicInvasion);
        
        // More themes...
        createAdditionalThemes();
    }
    
    private void createAdditionalThemes() {
        // Treasure Hunt Theme
        StoryTheme treasureHunt = new StoryTheme("treasure_hunt",
            "Treasure Hunt",
            "Legendary treasure awaits those brave enough to claim it");
        treasureHunt.conflicts.add("Deadly traps protect the treasure");
        treasureHunt.conflicts.add("The treasure is cursed");
        treasureHunt.conflicts.add("Others seek the same prize");
        treasureHunt.motivations.add("Gain wealth beyond imagination");
        treasureHunt.motivations.add("Find a specific legendary item");
        treasureHunt.motivations.add("Prove yourself as an adventurer");
        themes.put("treasure_hunt", treasureHunt);
        
        // Rescue Mission Theme
        StoryTheme rescueMission = new StoryTheme("rescue_mission",
            "Rescue Mission",
            "Someone important has been captured and needs rescue");
        rescueMission.conflicts.add("Time is running out for the prisoner");
        rescueMission.conflicts.add("The captors have sinister plans");
        rescueMission.conflicts.add("The prison is heavily guarded");
        rescueMission.motivations.add("Save an innocent life");
        rescueMission.motivations.add("Rescue brings a great reward");
        rescueMission.motivations.add("Personal connection to the prisoner");
        themes.put("rescue_mission", rescueMission);
        
        // Natural Disaster Theme
        StoryTheme naturalDisaster = new StoryTheme("natural_disaster",
            "Natural Disaster",
            "A catastrophic event threatens everything");
        naturalDisaster.conflicts.add("The disaster grows worse by the hour");
        naturalDisaster.conflicts.add("Panic and chaos spread");
        naturalDisaster.conflicts.add("The cause is unnatural");
        naturalDisaster.motivations.add("Stop the disaster at its source");
        naturalDisaster.motivations.add("Save as many as possible");
        naturalDisaster.motivations.add("Discover who caused this");
        themes.put("natural_disaster", naturalDisaster);
    }
    
    /**
     * Initialize biome-specific theme preferences
     */
    private void initializeBiomeThemes() {
        biomeThemes.put("dungeon", Arrays.asList(
            "ancient_curse", "lost_civilization", "treasure_hunt", "rescue_mission"
        ));
        biomeThemes.put("cave", Arrays.asList(
            "lost_civilization", "natural_disaster", "treasure_hunt", "demonic_invasion"
        ));
        biomeThemes.put("crypt", Arrays.asList(
            "ancient_curse", "demonic_invasion", "lost_civilization"
        ));
        biomeThemes.put("fortress", Arrays.asList(
            "rescue_mission", "treasure_hunt", "political_intrigue"
        ));
        biomeThemes.put("temple", Arrays.asList(
            "ancient_curse", "divine_quest", "lost_civilization"
        ));
        biomeThemes.put("ruins", Arrays.asList(
            "lost_civilization", "ancient_curse", "treasure_hunt"
        ));
        biomeThemes.put("sewer", Arrays.asList(
            "criminal_hideout", "rescue_mission", "natural_disaster"
        ));
        biomeThemes.put("forest", Arrays.asList(
            "natural_disaster", "ancient_curse", "exploration"
        ));
    }
    
    /**
     * Generate story context based on grid and biome
     */
    public Map<String, Object> generateStoryContext(Map<String, Object> gridContext, String biome, String requestedTheme) {
        return generateStoryContext(gridContext, biome, requestedTheme, null);
    }
    
    /**
     * Generate story context based on grid and biome with num parameter
     * @param gridContext the grid context
     * @param biome the biome type
     * @param requestedTheme requested theme or null for random
     * @param num controls the number of story elements generated (null uses defaults)
     */
    public Map<String, Object> generateStoryContext(Map<String, Object> gridContext, String biome, String requestedTheme, Integer num) {
        Map<String, Object> storyContext = new HashMap<>();
        this.currentContext = gridContext;
        
        // Determine counts based on num parameter
        int numStoryBeats = num != null ? Math.min(Math.max(3, num), 10) : DEFAULT_STORY_BEATS;
        int numStoryElements = num != null ? Math.min(Math.max(2, num), 8) : DEFAULT_STORY_ELEMENTS;
        int numStoryNPCs = num != null ? Math.min(Math.max(1, num / 2), 5) : DEFAULT_STORY_NPCS;
        
        // Select theme
        StoryTheme theme = selectTheme(biome, requestedTheme);
        storyContext.put("theme", theme.getName());
        storyContext.put("themeId", theme.getId());
        storyContext.put("description", theme.getDescription());
        
        // Analyze grid for story elements
        Map<String, Object> analysis = analyzeGridForStory(gridContext);
        
        // Generate main conflict
        String conflict = generateConflict(theme, analysis);
        storyContext.put("conflict", conflict);
        
        // Generate motivation
        String motivation = generateMotivation(theme, analysis);
        storyContext.put("motivation", motivation);
        
        // Generate story beats with specified count
        List<Map<String, Object>> storyBeats = generateStoryBeats(theme, analysis, numStoryBeats);
        storyContext.put("storyBeats", storyBeats);
        
        // Generate story elements with specified count
        List<Map<String, Object>> elements = generateStoryElements(theme, analysis, numStoryElements);
        storyContext.put("elements", elements);
        
        // Generate background lore
        String lore = generateLore(theme, biome, analysis);
        storyContext.put("lore", lore);
        
        // Add potential plot twist (higher chance with more story elements)
        double twistChance = Math.min(0.3 + (num != null ? num * 0.05 : 0), 0.7);
        if (random.nextDouble() < twistChance) {
            String twist = selectTwist(theme);
            storyContext.put("plotTwist", twist);
        }
        
        // Generate NPCs with story roles
        List<Map<String, Object>> storyNPCs = generateStoryNPCs(theme, analysis, numStoryNPCs);
        storyContext.put("storyNPCs", storyNPCs);
        
        // Add metadata
        storyContext.put("generatedAt", System.currentTimeMillis());
        storyContext.put("numParameter", num);
        
        return storyContext;
    }
    
    /**
     * Select appropriate theme based on biome and request
     */
    private StoryTheme selectTheme(String biome, String requestedTheme) {
        // If specific theme requested and exists, use it
        if (requestedTheme != null && themes.containsKey(requestedTheme)) {
            return themes.get(requestedTheme);
        }
        
        // Get biome-appropriate themes
        List<String> appropriateThemes = biomeThemes.getOrDefault(biome, 
            new ArrayList<>(themes.keySet()));
        
        // Filter to existing themes
        appropriateThemes = appropriateThemes.stream()
            .filter(themes::containsKey)
            .collect(Collectors.toList());
        
        if (appropriateThemes.isEmpty()) {
            // Fallback to any theme
            List<String> allThemes = new ArrayList<>(themes.keySet());
            return themes.get(allThemes.get(random.nextInt(allThemes.size())));
        }
        
        // Select random appropriate theme
        String selectedId = appropriateThemes.get(random.nextInt(appropriateThemes.size()));
        return themes.get(selectedId);
    }
    
    /**
     * Analyze grid content for story generation
     */
    private Map<String, Object> analyzeGridForStory(Map<String, Object> gridContext) {
        Map<String, Object> analysis = new HashMap<>();
        
        Grid grid = (Grid) gridContext.get("grid");
        if (grid != null) {
            // Count entity types for story relevance
            Map<String, Integer> entityTypes = new HashMap<>();
            for (Entity entity : grid.getEntities().values()) {
                String category = categorizeEntity(entity.getType());
                entityTypes.put(category, entityTypes.getOrDefault(category, 0) + 1);
            }
            analysis.put("entityTypes", entityTypes);
            
            // Identify key locations
            List<Room> keyRooms = identifyKeyRooms(grid);
            analysis.put("keyRooms", keyRooms);
            
            // Find important NPCs
            List<Entity> importantNPCs = findImportantNPCs(grid);
            analysis.put("importantNPCs", importantNPCs);
            
            // Assess danger level
            int dangerLevel = assessDangerLevel(grid);
            analysis.put("dangerLevel", dangerLevel);
            
            // Find artifacts/important items
            List<LootContainer> importantItems = findImportantItems(grid);
            analysis.put("importantItems", importantItems);
        }
        
        return analysis;
    }
    
    /**
     * Categorize entity for story purposes
     */
    private String categorizeEntity(String entityType) {
        if (entityType.contains("undead") || entityType.contains("skeleton") || 
            entityType.contains("zombie") || entityType.contains("ghost")) {
            return "undead";
        } else if (entityType.contains("demon") || entityType.contains("devil") || 
                   entityType.contains("fiend")) {
            return "demonic";
        } else if (entityType.contains("dragon") || entityType.contains("drake")) {
            return "draconic";
        } else if (entityType.contains("elemental")) {
            return "elemental";
        } else if (entityType.contains("construct") || entityType.contains("golem")) {
            return "construct";
        } else if (entityType.contains("beast") || entityType.contains("animal")) {
            return "beast";
        } else if (entityType.contains("humanoid") || entityType.contains("bandit") || 
                   entityType.contains("cultist")) {
            return "humanoid";
        }
        return "other";
    }
    
    /**
     * Identify key rooms for story
     */
    private List<Room> identifyKeyRooms(Grid grid) {
        List<Room> keyRooms = new ArrayList<>();
        
        for (Room room : grid.getRooms().values()) {
            // Check for boss presence
            boolean hasBoss = grid.getEntities().entrySet().stream()
                .anyMatch(e -> room.getPositions().contains(e.getKey()) && 
                         e.getValue().getType().contains("boss"));
            
            // Check for significant loot
            long treasureCount = grid.getLoot().entrySet().stream()
                .filter(e -> room.getPositions().contains(e.getKey()))
                .count();
            
            // Check for puzzles (story-relevant)
            boolean hasPuzzle = grid.getPuzzles().keySet().stream()
                .anyMatch(room.getPositions()::contains);
            
            if (hasBoss || treasureCount >= 2 || hasPuzzle) {
                keyRooms.add(room);
            }
        }
        
        return keyRooms;
    }
    
    /**
     * Find important NPCs for story
     */
    private List<Entity> findImportantNPCs(Grid grid) {
        return grid.getEntities().values().stream()
            .filter(e -> e.getType().contains("npc") || 
                        e.getType().contains("prisoner") ||
                        e.getType().contains("merchant") ||
                        e.getType().contains("guide") ||
                        e.getType().contains("noble"))
            .collect(Collectors.toList());
    }
    
    /**
     * Assess overall danger level
     */
    private int assessDangerLevel(Grid grid) {
        int dangerScore = 0;
        
        // Count enemies
        dangerScore += grid.getEntities().size() * 2;
        
        // Count traps
        dangerScore += grid.getTraps().size() * 3;
        
        // Check for bosses
        boolean hasBoss = grid.getEntities().values().stream()
            .anyMatch(e -> e.getType().contains("boss"));
        if (hasBoss) dangerScore += 10;
        
        // Scale to 1-10
        return Math.min(10, Math.max(1, dangerScore / 5));
    }
    
    /**
     * Find important items for story
     */
    private List<LootContainer> findImportantItems(Grid grid) {
        // In a real implementation, would filter for specific important items
        return new ArrayList<>(grid.getLoot().values());
    }
    
    /**
     * Generate main conflict
     */
    private String generateConflict(StoryTheme theme, Map<String, Object> analysis) {
        List<String> conflicts = theme.getConflicts();
        if (conflicts.isEmpty()) {
            return "An unknown threat lurks in the depths";
        }
        
        // Select conflict based on analysis
        Map<String, Integer> entityTypes = (Map<String, Integer>) analysis.get("entityTypes");
        
        // Prefer conflicts that match entity types
        if (entityTypes != null) {
            if (entityTypes.getOrDefault("undead", 0) > 3) {
                return conflicts.stream()
                    .filter(c -> c.toLowerCase().contains("curse") || 
                               c.toLowerCase().contains("dead"))
                    .findFirst()
                    .orElse(conflicts.get(random.nextInt(conflicts.size())));
            }
            if (entityTypes.getOrDefault("demonic", 0) > 2) {
                return conflicts.stream()
                    .filter(c -> c.toLowerCase().contains("demon") || 
                               c.toLowerCase().contains("evil"))
                    .findFirst()
                    .orElse(conflicts.get(random.nextInt(conflicts.size())));
            }
        }
        
        return conflicts.get(random.nextInt(conflicts.size()));
    }
    
    /**
     * Generate motivation
     */
    private String generateMotivation(StoryTheme theme, Map<String, Object> analysis) {
        List<String> motivations = theme.getMotivations();
        if (motivations.isEmpty()) {
            return "Survive and escape this dangerous place";
        }
        
        // Consider important NPCs
        List<Entity> npcs = (List<Entity>) analysis.get("importantNPCs");
        if (npcs != null && !npcs.isEmpty()) {
            return motivations.stream()
                .filter(m -> m.toLowerCase().contains("save") || 
                           m.toLowerCase().contains("rescue"))
                .findFirst()
                .orElse(motivations.get(random.nextInt(motivations.size())));
        }
        
        return motivations.get(random.nextInt(motivations.size()));
    }
    
    /**
     * Generate story beats (key narrative moments) with specified count
     */
    private List<Map<String, Object>> generateStoryBeats(StoryTheme theme, Map<String, Object> analysis, int numBeats) {
        List<Map<String, Object>> beats = new ArrayList<>();
        
        // Always include introduction
        Map<String, Object> intro = new HashMap<>();
        intro.put("type", "introduction");
        intro.put("description", "The adventurers enter " + getLocationDescription(analysis));
        intro.put("order", 1);
        beats.add(intro);
        
        // Generate middle beats based on numBeats
        if (numBeats >= 2) {
            Map<String, Object> discovery = new HashMap<>();
            discovery.put("type", "discovery");
            discovery.put("description", "Signs of " + theme.getDescription().toLowerCase() + " become apparent");
            discovery.put("order", 2);
            beats.add(discovery);
        }
        
        if (numBeats >= 3) {
            Map<String, Object> complication = new HashMap<>();
            complication.put("type", "complication");
            complication.put("description", generateComplication(theme, analysis));
            complication.put("order", 3);
            beats.add(complication);
        }
        
        // Add custom beats for higher counts
        for (int i = beats.size() + 1; i <= numBeats - 2 && i <= numBeats; i++) {
            Map<String, Object> customBeat = new HashMap<>();
            customBeat.put("type", "custom");
            customBeat.put("description", generateCustomBeat(theme, analysis, i));
            customBeat.put("order", i);
            beats.add(customBeat);
        }
        
        // Always include climax and resolution if we have room
        if (numBeats >= 4) {
            Map<String, Object> climax = new HashMap<>();
            climax.put("type", "climax");
            climax.put("description", "The final confrontation with " + getFinalThreat(analysis));
            climax.put("order", numBeats - 1);
            beats.add(climax);
        }
        
        if (numBeats >= 5) {
            Map<String, Object> resolution = new HashMap<>();
            resolution.put("type", "resolution");
            resolution.put("description", "The aftermath of the adventure");
            resolution.put("order", numBeats);
            beats.add(resolution);
        }
        
        return beats;
    }
    
    /**
     * Generate custom story beat
     */
    private String generateCustomBeat(StoryTheme theme, Map<String, Object> analysis, int beatNumber) {
        List<String> customBeats = Arrays.asList(
            "A mysterious ally appears with crucial information",
            "The true nature of the threat is revealed",
            "An ancient mechanism activates, changing everything",
            "Betrayal strikes from an unexpected source",
            "A powerful artifact is discovered",
            "The enemy's weakness becomes apparent",
            "Old allies arrive just in time",
            "A moral choice must be made"
        );
        
        return customBeats.get(beatNumber % customBeats.size());
    }
    
    /**
     * Generate story elements with specified count
     */
    private List<Map<String, Object>> generateStoryElements(StoryTheme theme, Map<String, Object> analysis, int numElements) {
        List<Map<String, Object>> elements = new ArrayList<>();
        List<ElementType> availableTypes = new ArrayList<>(Arrays.asList(ElementType.values()));
        
        // Always add at least one lore element
        Map<String, Object> loreElement = new HashMap<>();
        loreElement.put("id", "ELEM_LORE_" + UUID.randomUUID().toString().substring(0, 8));
        loreElement.put("type", ElementType.LORE.name());
        loreElement.put("title", "Ancient History");
        loreElement.put("content", generateLoreContent(theme));
        elements.add(loreElement);
        availableTypes.remove(ElementType.LORE);
        
        // Always add conflict element if we have room
        if (numElements >= 2) {
            Map<String, Object> conflictElement = new HashMap<>();
            conflictElement.put("id", "ELEM_CONFLICT_" + UUID.randomUUID().toString().substring(0, 8));
            conflictElement.put("type", ElementType.CONFLICT.name());
            conflictElement.put("title", "Current Threat");
            conflictElement.put("content", generateConflict(theme, analysis));
            elements.add(conflictElement);
            availableTypes.remove(ElementType.CONFLICT);
        }
        
        // Add remaining elements based on numElements
        while (elements.size() < numElements && !availableTypes.isEmpty()) {
            ElementType type = availableTypes.remove(random.nextInt(availableTypes.size()));
            
            Map<String, Object> element = new HashMap<>();
            element.put("id", "ELEM_" + type.name() + "_" + UUID.randomUUID().toString().substring(0, 8));
            element.put("type", type.name());
            
            switch (type) {
                case MOTIVATION:
                    element.put("title", "Driving Force");
                    element.put("content", generateMotivation(theme, analysis));
                    break;
                case BACKSTORY:
                    element.put("title", "How It Began");
                    element.put("content", generateBackstory(theme, analysis));
                    break;
                case TWIST:
                    element.put("title", "Unexpected Truth");
                    element.put("content", selectTwist(theme));
                    break;
                case REVELATION:
                    element.put("title", "Hidden Knowledge");
                    element.put("content", generateRevelation(theme));
                    break;
                case FORESHADOWING:
                    element.put("title", "Strange Clues");
                    element.put("content", "Something doesn't seem quite right about this place...");
                    break;
            }
            
            elements.add(element);
        }
        
        return elements;
    }
    
    /**
     * Generate revelation content
     */
    private String generateRevelation(StoryTheme theme) {
        List<String> revelations = Arrays.asList(
            "The true enemy has been hiding in plain sight",
            "An ancient prophecy is coming to pass",
            "The dungeon itself is alive and aware",
            "This place exists outside normal space and time",
            "The heroes' arrival was orchestrated from the beginning"
        );
        
        return revelations.get(random.nextInt(revelations.size()));
    }
    
    /**
     * Generate lore content
     */
    private String generateLoreContent(StoryTheme theme) {
        List<String> loreTemplates = Arrays.asList(
            "Long ago, this place was %s, but %s changed everything.",
            "Ancient texts speak of %s that once %s here.",
            "The old legends tell of %s, though few believe them now.",
            "Before the %s, this was a place of %s."
        );
        
        String template = loreTemplates.get(random.nextInt(loreTemplates.size()));
        
        // Fill in template based on theme
        switch (theme.getId()) {
            case "ancient_curse":
                return String.format(template, "blessed and prosperous", "a terrible curse");
            case "lost_civilization":
                return String.format(template, "home to a great civilization", "their mysterious disappearance");
            case "demonic_invasion":
                return String.format(template, "a sacred sanctuary", "the breach between worlds");
            default:
                return String.format(template, "different", "time");
        }
    }
    
    /**
     * Generate backstory
     */
    private String generateBackstory(StoryTheme theme, Map<String, Object> analysis) {
        Integer dangerLevel = (Integer) analysis.get("dangerLevel");
        if (dangerLevel == null) dangerLevel = 5;
        
        if (dangerLevel > 7) {
            return "The corruption here runs deep, born from " + theme.getDescription().toLowerCase();
        } else if (dangerLevel > 4) {
            return "What started as " + getOriginEvent(theme) + " has grown into something far worse";
        } else {
            return "Recent events have disturbed the ancient peace of this place";
        }
    }
    
    /**
     * Generate narrative text
     */
    public String generateNarrative(Map<String, Object> storyContext) {
        StringBuilder narrative = new StringBuilder();
        
        String theme = (String) storyContext.get("theme");
        String conflict = (String) storyContext.get("conflict");
        String motivation = (String) storyContext.get("motivation");
        String lore = (String) storyContext.get("lore");
        
        // Opening
        narrative.append("## ").append(theme).append("\n\n");
        
        // Lore paragraph
        if (lore != null) {
            narrative.append(lore).append(" ");
        }
        
        // Conflict paragraph
        narrative.append("\n\nNow, ").append(conflict.toLowerCase()).append(". ");
        
        // Motivation paragraph
        narrative.append("The adventurers must ").append(motivation.toLowerCase()).append(". ");
        
        // Add story beats
        List<Map<String, Object>> beats = (List<Map<String, Object>>) storyContext.get("storyBeats");
        if (beats != null && !beats.isEmpty()) {
            narrative.append("\n\n### The Journey\n\n");
            for (Map<String, Object> beat : beats) {
                narrative.append("- ").append(beat.get("description")).append("\n");
            }
        }
        
        // Add twist if present
        String twist = (String) storyContext.get("plotTwist");
        if (twist != null) {
            narrative.append("\n\n*But all is not as it seems... ").append(twist).append("*\n");
        }
        
        return narrative.toString();
    }
    
    /**
     * Generate story-relevant NPCs with specified count
     */
    private List<Map<String, Object>> generateStoryNPCs(StoryTheme theme, Map<String, Object> analysis, int numNPCs) {
        List<Map<String, Object>> storyNPCs = new ArrayList<>();
        List<String> availableRoles = new ArrayList<>(Arrays.asList(
            "quest_giver", "informant", "merchant", "ally", "betrayer", "neutral", "antagonist"
        ));
        
        // Always include quest giver if we have at least one NPC
        if (numNPCs >= 1) {
            Map<String, Object> questGiver = new HashMap<>();
            questGiver.put("id", "NPC_QUEST_" + UUID.randomUUID().toString().substring(0, 8));
            questGiver.put("role", "quest_giver");
            questGiver.put("name", generateNPCName("quest_giver"));
            questGiver.put("description", "The one who sent you on this quest");
            questGiver.put("dialogue", generateQuestGiverDialogue(theme));
            storyNPCs.add(questGiver);
            availableRoles.remove("quest_giver");
        }
        
        // Add additional NPCs based on numNPCs
        while (storyNPCs.size() < numNPCs && !availableRoles.isEmpty()) {
            String role = availableRoles.remove(random.nextInt(availableRoles.size()));
            
            Map<String, Object> npc = new HashMap<>();
            npc.put("id", "NPC_" + role.toUpperCase() + "_" + UUID.randomUUID().toString().substring(0, 8));
            npc.put("role", role);
            npc.put("name", generateNPCName(role));
            npc.put("description", generateNPCDescription(role));
            npc.put("dialogue", generateNPCDialogue(role, theme));
            
            if (role.equals("betrayer")) {
                npc.put("hidden", true);
            }
            
            storyNPCs.add(npc);
        }
        
        return storyNPCs;
    }
    
    /**
     * Generate NPC description based on role
     */
    private String generateNPCDescription(String role) {
        Map<String, String> descriptions = new HashMap<>();
        descriptions.put("informant", "Someone who knows secrets about this place");
        descriptions.put("merchant", "A trader of rare and useful items");
        descriptions.put("ally", "A fellow adventurer willing to help");
        descriptions.put("betrayer", "Not who they appear to be");
        descriptions.put("neutral", "Their allegiance is unclear");
        descriptions.put("antagonist", "An enemy of your quest");
        
        return descriptions.getOrDefault(role, "A mysterious figure");
    }
    
    /**
     * Generate NPC dialogue based on role
     */
    private List<String> generateNPCDialogue(String role, StoryTheme theme) {
        switch (role) {
            case "informant":
                return generateInformantDialogue(theme);
            case "merchant":
                return Arrays.asList(
                    "Looking for something special?",
                    "I have items that might help your quest.",
                    "These prices are quite reasonable, considering the danger.",
                    "Be careful out there. Even my wares can't protect from everything."
                );
            case "ally":
                return Arrays.asList(
                    "We should work together. Safety in numbers.",
                    "I've been exploring these depths too.",
                    "Let me share what I've learned so far.",
                    "Together we stand a better chance."
                );
            case "betrayer":
                return Arrays.asList(
                    "Of course I'm here to help you!",
                    "Trust me, I know a shortcut.",
                    "We're in this together, friend.",
                    "I would never deceive fellow adventurers..."
                );
            case "antagonist":
                return Arrays.asList(
                    "You should not have come here.",
                    "Your quest is doomed to fail.",
                    "Turn back now, while you still can.",
                    "You have no idea what you're dealing with."
                );
            default:
                return Arrays.asList(
                    "These are dangerous times.",
                    "I mind my own business here.",
                    "Good luck with your quest.",
                    "Be careful who you trust."
                );
        }
    }
    
    // Helper methods
    
    private String getLocationDescription(Map<String, Object> analysis) {
        return "the dark depths of the dungeon";
    }
    
    private String generateComplication(StoryTheme theme, Map<String, Object> analysis) {
        return "An unexpected obstacle blocks the path forward";
    }
    
    private String getFinalThreat(Map<String, Object> analysis) {
        return "the source of all evil in this place";
    }
    
    private String selectTwist(StoryTheme theme) {
        List<String> twists = theme.getTwists();
        if (twists.isEmpty()) {
            return "The true enemy was hidden all along";
        }
        return twists.get(random.nextInt(twists.size()));
    }
    
    private String getOriginEvent(StoryTheme theme) {
        return "a minor incident";
    }
    
    private String generateNPCName(String role) {
        Map<String, List<String>> namesByRole = new HashMap<>();
        namesByRole.put("quest_giver", Arrays.asList("Lord Aldric", "Lady Morwen", "Elder Thrain"));
        namesByRole.put("informant", Arrays.asList("Whisper", "The Scribe", "Old Tom"));
        namesByRole.put("betrayer", Arrays.asList("Trusted Companion", "Helpful Guide", "Friendly Merchant"));
        namesByRole.put("merchant", Arrays.asList("Gareth the Trader", "Mysterious Vendor", "Old Bazrak"));
        namesByRole.put("ally", Arrays.asList("Sir Roland", "Elena the Brave", "Thorin Ironfoot"));
        namesByRole.put("antagonist", Arrays.asList("The Dark One", "Lord Malachar", "Shadow Master"));
        
        List<String> names = namesByRole.getOrDefault(role, Arrays.asList("Mysterious Figure"));
        return names.get(random.nextInt(names.size()));
    }
    
    private List<String> generateQuestGiverDialogue(StoryTheme theme) {
        return Arrays.asList(
            "Please, you must help us. " + theme.getDescription(),
            "I've heard of your reputation. Only you can handle this.",
            "The reward will be substantial, if you succeed.",
            "Time is of the essence. Every moment counts."
        );
    }
    
    private List<String> generateInformantDialogue(StoryTheme theme) {
        return Arrays.asList(
            "I've seen things... terrible things in the depths.",
            "Not everything is as it appears. Be careful who you trust.",
            "There's a secret passage, but it comes with a price.",
            "The old stories were true. " + theme.getDescription()
        );
    }
    
    /**
     * Generate lore based on theme and biome
     */
    private String generateLore(StoryTheme theme, String biome, Map<String, Object> analysis) {
        StringBuilder lore = new StringBuilder();
        
        // Biome-specific opening
        switch (biome) {
            case "dungeon":
                lore.append("These ancient halls were carved from living rock centuries ago. ");
                break;
            case "cave":
                lore.append("Natural caverns that run deep beneath the earth. ");
                break;
            case "crypt":
                lore.append("A place of rest for the dead, now disturbed. ");
                break;
            case "temple":
                lore.append("Once a sacred place of worship and contemplation. ");
                break;
            default:
                lore.append("This place has a long and troubled history. ");
        }
        
        // Theme-specific middle
        lore.append(generateLoreContent(theme)).append(" ");
        
        // Danger-based ending
        Integer dangerLevel = (Integer) analysis.get("dangerLevel");
        if (dangerLevel != null && dangerLevel > 7) {
            lore.append("Now it has become a place of death and darkness.");
        } else if (dangerLevel != null && dangerLevel > 4) {
            lore.append("Danger lurks in every shadow.");
        } else {
            lore.append("Yet hope remains for those brave enough to enter.");
        }
        
        return lore.toString();
    }
}