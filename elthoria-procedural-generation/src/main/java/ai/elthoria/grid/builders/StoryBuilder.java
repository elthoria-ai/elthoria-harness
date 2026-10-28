package ai.elthoria.grid.builders;

import ai.elthoria.grid.model.Position;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Fluent API builder for building story contexts with narrative beats and story elements.
 */
public class StoryBuilder {
    private String dungeonId;
    private String theme;
    private String themeId;
    private String description;
    private String conflict;
    private String motivation;
    private String lore;
    private String narrative;
    private String plotTwist;
    private String biome = "dungeon";
    
    private List<StoryBeat> storyBeats = new ArrayList<>();
    private List<StoryElement> elements = new ArrayList<>();
    private List<StoryNPC> npcs = new ArrayList<>();
    private Map<String, Object> metadata = new HashMap<>();
    private Map<String, String> narrativeElements = new HashMap<>();
    
    // World building
    private String setting;
    private String timeperiod;
    private String atmosphere;
    private List<String> factions = new ArrayList<>();
    private Map<String, Integer> factionRelations = new HashMap<>();
    
    /**
     * Inner class for story beats
     */
    public static class StoryBeat {
        private String id;
        private String type;
        private String description;
        private int order;
        private boolean triggered = false;
        private String triggerCondition;
        private Map<String, Object> consequences = new HashMap<>();
        private List<String> dialogue = new ArrayList<>();
        
        public StoryBeat(String type, String description, int order) {
            this.id = "BEAT_" + UUID.randomUUID().toString().substring(0, 8);
            this.type = type;
            this.description = description;
            this.order = order;
        }
        
        public StoryBeat triggered() {
            this.triggered = true;
            return this;
        }
        
        public StoryBeat withTrigger(String condition) {
            this.triggerCondition = condition;
            return this;
        }
        
        public StoryBeat withConsequence(String key, Object value) {
            this.consequences.put(key, value);
            return this;
        }
        
        public StoryBeat withDialogue(String line) {
            this.dialogue.add(line);
            return this;
        }
        
        public Map<String, Object> build() {
            Map<String, Object> beat = new HashMap<>();
            beat.put("id", id);
            beat.put("type", type);
            beat.put("description", description);
            beat.put("order", order);
            beat.put("triggered", triggered);
            
            if (triggerCondition != null) {
                beat.put("triggerCondition", triggerCondition);
            }
            
            if (!consequences.isEmpty()) {
                beat.put("consequences", consequences);
            }
            
            if (!dialogue.isEmpty()) {
                beat.put("dialogue", dialogue);
            }
            
            return beat;
        }
    }
    
    /**
     * Inner class for story elements
     */
    public static class StoryElement {
        private String id;
        private String type; // LORE, CONFLICT, MOTIVATION, BACKSTORY, TWIST, REVELATION, FORESHADOWING
        private String title;
        private String content;
        private boolean discovered = false;
        private Position location;
        private String requiredQuest;
        private String requiredItem;
        private Map<String, Object> properties = new HashMap<>();
        
        public StoryElement(String type, String title, String content) {
            this.id = "ELEM_" + type + "_" + UUID.randomUUID().toString().substring(0, 8);
            this.type = type;
            this.title = title;
            this.content = content;
        }
        
        public StoryElement discovered() {
            this.discovered = true;
            return this;
        }
        
        public StoryElement atLocation(Position location) {
            this.location = location;
            return this;
        }
        
        public StoryElement atLocation(int x, int y) {
            this.location = new Position(x, y);
            return this;
        }
        
        public StoryElement requiringQuest(String questId) {
            this.requiredQuest = questId;
            return this;
        }
        
        public StoryElement requiringItem(String itemId) {
            this.requiredItem = itemId;
            return this;
        }
        
        public StoryElement withProperty(String key, Object value) {
            this.properties.put(key, value);
            return this;
        }
        
        public Map<String, Object> build() {
            Map<String, Object> element = new HashMap<>();
            element.put("id", id);
            element.put("type", type);
            element.put("title", title);
            element.put("content", content);
            element.put("discovered", discovered);
            
            if (location != null) {
                element.put("location", location);
            }
            
            if (requiredQuest != null) {
                element.put("requiredQuest", requiredQuest);
            }
            
            if (requiredItem != null) {
                element.put("requiredItem", requiredItem);
            }
            
            element.putAll(properties);
            
            return element;
        }
    }
    
    /**
     * Inner class for story NPCs
     */
    public static class StoryNPC {
        private String id;
        private String role; // quest_giver, informant, merchant, ally, betrayer, neutral, antagonist
        private String name;
        private String description;
        private List<String> dialogue = new ArrayList<>();
        private int currentDialogueIndex = 0;
        private Position location;
        private boolean hidden = false;
        private List<String> questsGiven = new ArrayList<>();
        private Map<String, Object> inventory = new HashMap<>();
        private int relationship = 50; // -100 to 100
        private Map<String, Object> properties = new HashMap<>();
        
        public StoryNPC(String role, String name) {
            this.id = "NPC_" + UUID.randomUUID().toString().substring(0, 8);
            this.role = role;
            this.name = name;
        }
        
        public StoryNPC withDescription(String description) {
            this.description = description;
            return this;
        }
        
        public StoryNPC atLocation(Position location) {
            this.location = location;
            return this;
        }
        
        public StoryNPC atLocation(int x, int y) {
            this.location = new Position(x, y);
            return this;
        }
        
        public StoryNPC hidden() {
            this.hidden = true;
            return this;
        }
        
        public StoryNPC withDialogue(String... lines) {
            this.dialogue.addAll(Arrays.asList(lines));
            return this;
        }
        
        public StoryNPC givingQuest(String questId) {
            this.questsGiven.add(questId);
            return this;
        }
        
        public StoryNPC withItem(String itemId, Object item) {
            this.inventory.put(itemId, item);
            return this;
        }
        
        public StoryNPC withRelationship(int relationship) {
            this.relationship = Math.max(-100, Math.min(100, relationship));
            return this;
        }
        
        public StoryNPC withProperty(String key, Object value) {
            this.properties.put(key, value);
            return this;
        }
        
        public Map<String, Object> build() {
            Map<String, Object> npc = new HashMap<>();
            npc.put("id", id);
            npc.put("role", role);
            npc.put("name", name);
            npc.put("description", description);
            npc.put("dialogue", dialogue);
            npc.put("currentDialogueIndex", currentDialogueIndex);
            npc.put("hidden", hidden);
            npc.put("relationship", relationship);
            
            if (location != null) {
                npc.put("location", location);
            }
            
            if (!questsGiven.isEmpty()) {
                npc.put("questsGiven", questsGiven);
            }
            
            if (!inventory.isEmpty()) {
                npc.put("inventory", inventory);
            }
            
            npc.putAll(properties);
            
            return npc;
        }
    }
    
    // Constructor
    public StoryBuilder(String dungeonId) {
        this.dungeonId = dungeonId;
    }
    
    // Theme and basic setup
    public StoryBuilder withTheme(String theme) {
        this.theme = theme;
        return this;
    }
    
    public StoryBuilder withThemeId(String themeId) {
        this.themeId = themeId;
        return this;
    }
    
    public StoryBuilder withDescription(String description) {
        this.description = description;
        return this;
    }
    
    public StoryBuilder withConflict(String conflict) {
        this.conflict = conflict;
        return this;
    }
    
    public StoryBuilder withMotivation(String motivation) {
        this.motivation = motivation;
        return this;
    }
    
    public StoryBuilder withLore(String lore) {
        this.lore = lore;
        return this;
    }
    
    public StoryBuilder withBiome(String biome) {
        this.biome = biome;
        return this;
    }
    
    public StoryBuilder withPlotTwist(String twist) {
        this.plotTwist = twist;
        return this;
    }
    
    // Story beats
    public StoryBuilder withStoryBeat(StoryBeat beat) {
        storyBeats.add(beat);
        return this;
    }
    
    public StoryBuilder withStoryBeat(Consumer<StoryBeat> beatBuilder) {
        int order = storyBeats.size() + 1;
        StoryBeat beat = new StoryBeat("custom", "Story beat " + order, order);
        beatBuilder.accept(beat);
        storyBeats.add(beat);
        return this;
    }
    
    // Convenience beat methods
    public StoryBuilder withIntroduction(String description) {
        storyBeats.add(new StoryBeat("introduction", description, 1).triggered());
        return this;
    }
    
    public StoryBuilder withDiscovery(String description) {
        storyBeats.add(new StoryBeat("discovery", description, 2));
        return this;
    }
    
    public StoryBuilder withComplication(String description) {
        storyBeats.add(new StoryBeat("complication", description, 3));
        return this;
    }
    
    public StoryBuilder withClimax(String description) {
        storyBeats.add(new StoryBeat("climax", description, 4));
        return this;
    }
    
    public StoryBuilder withResolution(String description) {
        storyBeats.add(new StoryBeat("resolution", description, 5));
        return this;
    }
    
    // Story elements
    public StoryBuilder withElement(StoryElement element) {
        elements.add(element);
        return this;
    }
    
    public StoryBuilder withElement(Consumer<StoryElement> elementBuilder) {
        StoryElement element = new StoryElement("CUSTOM", "Element", "Content");
        elementBuilder.accept(element);
        elements.add(element);
        return this;
    }
    
    // Convenience element methods
    public StoryBuilder withLoreElement(String title, String content) {
        elements.add(new StoryElement("LORE", title, content));
        return this;
    }
    
    public StoryBuilder withBackstory(String title, String content) {
        elements.add(new StoryElement("BACKSTORY", title, content));
        return this;
    }
    
    public StoryBuilder withRevelation(String title, String content, Position location) {
        elements.add(new StoryElement("REVELATION", title, content).atLocation(location));
        return this;
    }
    
    public StoryBuilder withForeshadowing(String title, String content) {
        elements.add(new StoryElement("FORESHADOWING", title, content));
        return this;
    }
    
    // NPCs
    public StoryBuilder withNPC(StoryNPC npc) {
        npcs.add(npc);
        return this;
    }
    
    public StoryBuilder withNPC(Consumer<StoryNPC> npcBuilder) {
        StoryNPC npc = new StoryNPC("neutral", "Unnamed NPC");
        npcBuilder.accept(npc);
        npcs.add(npc);
        return this;
    }
    
    // Convenience NPC methods
    public StoryBuilder withQuestGiver(String name, String description, String... dialogue) {
        StoryNPC npc = new StoryNPC("quest_giver", name)
                .withDescription(description)
                .withDialogue(dialogue);
        npcs.add(npc);
        return this;
    }
    
    public StoryBuilder withInformant(String name, Position location, String... secrets) {
        StoryNPC npc = new StoryNPC("informant", name)
                .withDescription("Someone who knows secrets")
                .atLocation(location)
                .withDialogue(secrets);
        npcs.add(npc);
        return this;
    }
    
    public StoryBuilder withMerchant(String name, Map<String, Object> inventory) {
        StoryNPC npc = new StoryNPC("merchant", name)
                .withDescription("A traveling merchant");
        inventory.forEach(npc::withItem);
        npcs.add(npc);
        return this;
    }
    
    public StoryBuilder withBetrayer(String name, String disguise) {
        StoryNPC npc = new StoryNPC("betrayer", name)
                .withDescription(disguise)
                .hidden()
                .withRelationship(70); // Starts friendly
        npcs.add(npc);
        return this;
    }
    
    public StoryBuilder withAntagonist(String name, String description, Position location) {
        StoryNPC npc = new StoryNPC("antagonist", name)
                .withDescription(description)
                .atLocation(location)
                .withRelationship(-100);
        npcs.add(npc);
        return this;
    }
    
    // World building
    public StoryBuilder withSetting(String setting) {
        this.setting = setting;
        return this;
    }
    
    public StoryBuilder withTimeperiod(String timeperiod) {
        this.timeperiod = timeperiod;
        return this;
    }
    
    public StoryBuilder withAtmosphere(String atmosphere) {
        this.atmosphere = atmosphere;
        return this;
    }
    
    public StoryBuilder withFaction(String faction) {
        factions.add(faction);
        return this;
    }
    
    public StoryBuilder withFactionRelation(String faction1, String faction2, int relation) {
        factionRelations.put(faction1 + "_" + faction2, relation);
        return this;
    }
    
    // Narrative elements
    public StoryBuilder withNarrativeElement(String key, String text) {
        narrativeElements.put(key, text);
        return this;
    }
    
    public StoryBuilder withOpeningNarrative(String text) {
        narrativeElements.put("opening", text);
        return this;
    }
    
    public StoryBuilder withClosingNarrative(String text) {
        narrativeElements.put("closing", text);
        return this;
    }
    
    // Metadata
    public StoryBuilder withMetadata(String key, Object value) {
        metadata.put(key, value);
        return this;
    }
    
    // Complex story patterns
    public StoryBuilder asAncientCurseStory() {
        this.theme = "Ancient Curse";
        this.themeId = "ancient_curse";
        this.description = "A terrible curse plagues this place, cast by forgotten powers";
        this.conflict = "The curse spreads, corrupting all it touches";
        this.motivation = "Break the curse to save the realm";
        
        withIntroduction("Dark energies permeate these ancient halls");
        withDiscovery("The source of the curse begins to reveal itself");
        withComplication("The curse fights back against those who would break it");
        withClimax("The ritual to break the curse must be completed");
        withResolution("The curse is broken, but at what cost?");
        
        withLoreElement("The Cursed King", 
            "Long ago, the king of this realm was cursed for his greed and cruelty");
        withForeshadowing("Strange Whispers", 
            "You hear whispers of a sacrifice that must be made");
        
        return this;
    }
    
    public StoryBuilder asLostCivilizationStory() {
        this.theme = "Lost Civilization";
        this.themeId = "lost_civilization";
        this.description = "Ruins of a once-great civilization hold secrets and dangers";
        this.conflict = "Ancient defenses still protect long-dead secrets";
        this.motivation = "Uncover lost knowledge and technology";
        
        withIntroduction("These ruins speak of a glorious past");
        withDiscovery("Advanced technology lies dormant in the depths");
        withComplication("The civilization's fall was not accidental");
        withClimax("The heart of their power is revealed");
        withResolution("Knowledge gained, but wisdom questioned");
        
        withLoreElement("The Great Collapse", 
            "Their greatest achievement became their downfall");
        withBackstory("The Last Days", 
            "Records show they knew the end was coming");
        
        return this;
    }
    
    public StoryBuilder asRescueMissionStory(String prisonerName) {
        this.theme = "Rescue Mission";
        this.themeId = "rescue_mission";
        this.description = prisonerName + " has been captured and needs rescue";
        this.conflict = "Time is running out for the prisoner";
        this.motivation = "Save " + prisonerName + " before it's too late";
        
        withIntroduction("A desperate plea for help arrives");
        withDiscovery("The prisoner's location is discovered");
        withComplication("The captors have sinister plans");
        withClimax("The rescue attempt begins");
        withResolution("Freedom achieved, but the danger remains");
        
        withQuestGiver("Concerned Relative", 
            "A family member of the prisoner",
            "Please, you must save them!",
            "They've been gone for days",
            "I'll give you everything I have");
        
        return this;
    }
    
    // Narrative generation
    public StoryBuilder generateNarrative() {
        StringBuilder narrativeBuilder = new StringBuilder();
        
        if (theme != null) {
            narrativeBuilder.append("# ").append(theme).append("\n\n");
        }
        
        if (lore != null) {
            narrativeBuilder.append(lore).append("\n\n");
        }
        
        if (conflict != null) {
            narrativeBuilder.append("## The Conflict\n");
            narrativeBuilder.append(conflict).append(" ");
        }
        
        if (motivation != null) {
            narrativeBuilder.append("The adventurers must ").append(motivation.toLowerCase()).append(".\n\n");
        }
        
        if (!storyBeats.isEmpty()) {
            narrativeBuilder.append("## The Journey\n\n");
            for (StoryBeat beat : storyBeats) {
                narrativeBuilder.append("- **").append(capitalize(beat.type)).append("**: ");
                narrativeBuilder.append(beat.description).append("\n");
            }
        }
        
        if (plotTwist != null) {
            narrativeBuilder.append("\n## The Twist\n");
            narrativeBuilder.append("*").append(plotTwist).append("*\n");
        }
        
        this.narrative = narrativeBuilder.toString();
        return this;
    }
    
    // Build methods
    public Map<String, Object> build() {
        Map<String, Object> story = new HashMap<>();
        
        story.put("dungeonId", dungeonId);
        story.put("theme", theme);
        story.put("themeId", themeId);
        story.put("description", description);
        story.put("conflict", conflict);
        story.put("motivation", motivation);
        story.put("lore", lore);
        story.put("biome", biome);
        
        // Build story beats
        List<Map<String, Object>> builtBeats = storyBeats.stream()
                .sorted(Comparator.comparingInt(b -> b.order))
                .map(StoryBeat::build)
                .collect(Collectors.toList());
        story.put("storyBeats", builtBeats);
        
        // Build elements
        List<Map<String, Object>> builtElements = elements.stream()
                .map(StoryElement::build)
                .collect(Collectors.toList());
        story.put("elements", builtElements);
        
        // Build NPCs
        List<Map<String, Object>> builtNPCs = npcs.stream()
                .map(StoryNPC::build)
                .collect(Collectors.toList());
        story.put("storyNPCs", builtNPCs);
        
        // Add optional fields
        if (plotTwist != null) {
            story.put("plotTwist", plotTwist);
        }
        
        if (narrative != null) {
            story.put("narrative", narrative);
        }
        
        // World building
        if (setting != null) {
            story.put("setting", setting);
        }
        
        if (timeperiod != null) {
            story.put("timeperiod", timeperiod);
        }
        
        if (atmosphere != null) {
            story.put("atmosphere", atmosphere);
        }
        
        if (!factions.isEmpty()) {
            story.put("factions", factions);
        }
        
        if (!factionRelations.isEmpty()) {
            story.put("factionRelations", factionRelations);
        }
        
        if (!narrativeElements.isEmpty()) {
            story.put("narrativeElements", narrativeElements);
        }
        
        story.put("generatedAt", System.currentTimeMillis());
        
        // Add metadata
        story.putAll(metadata);
        
        return story;
    }
    
    // Static factory methods
    public static StoryBuilder ancientCurse(String dungeonId) {
        return new StoryBuilder(dungeonId).asAncientCurseStory();
    }
    
    public static StoryBuilder lostCivilization(String dungeonId) {
        return new StoryBuilder(dungeonId).asLostCivilizationStory();
    }
    
    public static StoryBuilder rescueMission(String dungeonId, String prisonerName) {
        return new StoryBuilder(dungeonId).asRescueMissionStory(prisonerName);
    }
    
    // Validation
    public boolean isValid() {
        return dungeonId != null && 
               theme != null &&
               !storyBeats.isEmpty();
    }
    
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        
        if (dungeonId == null || dungeonId.isEmpty()) {
            errors.add("Dungeon ID is required");
        }
        
        if (theme == null || theme.isEmpty()) {
            errors.add("Story theme is required");
        }
        
        if (storyBeats.isEmpty()) {
            errors.add("Story must have at least one story beat");
        }
        
        // Validate story beats order
        Set<Integer> orders = new HashSet<>();
        for (StoryBeat beat : storyBeats) {
            if (!orders.add(beat.order)) {
                errors.add("Duplicate story beat order: " + beat.order);
            }
        }
        
        // Validate NPCs
        Set<String> npcNames = new HashSet<>();
        for (StoryNPC npc : npcs) {
            if (!npcNames.add(npc.name)) {
                errors.add("Duplicate NPC name: " + npc.name);
            }
        }
        
        return errors;
    }
    
    // Helper methods
    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1).toLowerCase();
    }
    
    // Getters for testing/debugging
    public String getDungeonId() { return dungeonId; }
    public String getTheme() { return theme; }
    public String getConflict() { return conflict; }
    public List<StoryBeat> getStoryBeats() { return new ArrayList<>(storyBeats); }
    public List<StoryElement> getElements() { return new ArrayList<>(elements); }
    public List<StoryNPC> getNpcs() { return new ArrayList<>(npcs); }
}
