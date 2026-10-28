package ai.elthoria.grid.story;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

/**
 * Represents the narrative context for dungeon generation
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StoryContext {
    private String id;
    private String theme;
    private String setting;
    private String mainConflict;
    private Map<String, StoryElement> storyElements;
    private List<String> narrativeBeats;
    private Map<String, Object> properties;
    
    public StoryContext(String theme) {
        this.id = UUID.randomUUID().toString();
        this.theme = theme;
        this.storyElements = new HashMap<>();
        this.narrativeBeats = new ArrayList<>();
        this.properties = new HashMap<>();
    }
    
    /**
     * Add a story element to the context
     */
    public void addStoryElement(StoryElement element) {
        if (element != null && element.getId() != null) {
            storyElements.put(element.getId(), element);
        }
    }
    
    /**
     * Get story elements by type
     */
    public List<StoryElement> getElementsByType(StoryElement.ElementType type) {
        List<StoryElement> elements = new ArrayList<>();
        for (StoryElement element : storyElements.values()) {
            if (element.getType() == type) {
                elements.add(element);
            }
        }
        return elements;
    }
    
    /**
     * Get story elements by tag
     */
    public List<StoryElement> getElementsByTag(String tag) {
        List<StoryElement> elements = new ArrayList<>();
        for (StoryElement element : storyElements.values()) {
            if (element.getTags().contains(tag)) {
                elements.add(element);
            }
        }
        return elements;
    }
    
    /**
     * Add a narrative beat (story progression point)
     */
    public void addNarrativeBeat(String beat) {
        narrativeBeats.add(beat);
    }
    
    /**
     * Get entities that fit the story context
     */
    public List<String> getAvailableEntityTypes() {
        List<String> entityTypes = new ArrayList<>();
        
        // Get all ACTOR type elements
        List<StoryElement> actors = getElementsByType(StoryElement.ElementType.ACTOR);
        for (StoryElement actor : actors) {
            String entityType = actor.getProperties().get("entity_type");
            if (entityType != null) {
                entityTypes.add(entityType);
            }
        }
        
        // Add theme-specific defaults if no actors defined
        if (entityTypes.isEmpty()) {
            entityTypes.addAll(getDefaultEntitiesForTheme(theme));
        }
        
        return entityTypes;
    }
    
    /**
     * Get objects/items that fit the story context
     */
    public List<String> getAvailableObjectTypes() {
        List<String> objectTypes = new ArrayList<>();
        
        // Get all OBJECT type elements
        List<StoryElement> objects = getElementsByType(StoryElement.ElementType.OBJECT);
        for (StoryElement object : objects) {
            String objectType = object.getProperties().get("object_type");
            if (objectType != null) {
                objectTypes.add(objectType);
            }
        }
        
        return objectTypes;
    }
    
    /**
     * Check if a room should have story significance
     */
    public boolean isSignificantRoom(String roomId, Map<String, String> roomProperties) {
        // Check if room matches any location elements
        List<StoryElement> locations = getElementsByType(StoryElement.ElementType.LOCATION);
        for (StoryElement location : locations) {
            String requiredType = location.getProperties().get("room_type");
            if (requiredType != null && requiredType.equals(roomProperties.get("type"))) {
                return true;
            }
        }
        
        // Check narrative progression
        int roomIndex = Integer.parseInt(roomProperties.getOrDefault("index", "0"));
        int totalRooms = Integer.parseInt(roomProperties.getOrDefault("total", "1"));
        float progression = (float) roomIndex / totalRooms;
        
        // Significant rooms at key story points
        return progression > 0.8 || // Near end
               progression < 0.2 || // Near beginning
               Math.abs(progression - 0.5) < 0.1; // Middle
    }
    
    private List<String> getDefaultEntitiesForTheme(String theme) {
        Map<String, List<String>> themeDefaults = new HashMap<>();
        
        themeDefaults.put("undead", Arrays.asList(
            "skeleton", "zombie", "ghost", "wight", "lich"
        ));
        
        themeDefaults.put("goblinoid", Arrays.asList(
            "goblin", "hobgoblin", "bugbear"
        ));
        
        themeDefaults.put("elemental", Arrays.asList(
            "fire_elemental", "water_elemental", "earth_elemental", "air_elemental"
        ));
        
        themeDefaults.put("dragon", Arrays.asList(
            "drake", "wyvern", "dragon", "kobold"
        ));
        
        themeDefaults.put("bandit", Arrays.asList(
            "bandit", "cultist", "guard", "soldier"
        ));
        
        themeDefaults.put("nature", Arrays.asList(
            "wolf", "bear", "giant_spider", "treant"
        ));
        
        themeDefaults.put("construct", Arrays.asList(
            "golem", "animated_armor", "living_statue"
        ));
        
        themeDefaults.put("demon", Arrays.asList(
            "imp", "demon", "demon_prince"
        ));
        
        // Default mixed theme
        List<String> defaultTypes = Arrays.asList(
            "goblin", "skeleton", "bandit", "giant_spider"
        );
        
        return themeDefaults.getOrDefault(theme.toLowerCase(), defaultTypes);
    }
    
    public void addProperty(String key, Object value) { this.properties.put(key, value); }

    public String getProperty(String narrative) {
        if(this.properties.containsKey(narrative)) {
            return this.properties.get(narrative).toString();
        }
        return  null;
    }
}
