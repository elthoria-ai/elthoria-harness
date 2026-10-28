package ai.elthoria.grid.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a template for creating rooms with specific properties and terrain features.
 * These templates can be applied to rooms during dungeon generation.
 */
public class RoomTemplate {
    private String id;
    private String name;
    private String description;
    private String defaultFloorTerrain;
    private Map<String, String> elementDistributions;
    private Map<String, Object> properties;

    /**
     * Create a new room template.
     * 
     * @param id Unique identifier for this template
     * @param name Display name of the template
     */
    public RoomTemplate(String id, String name) {
        this.id = id;
        this.name = name;
        this.description = "";
        this.defaultFloorTerrain = null;
        this.elementDistributions = new HashMap<>();
        this.properties = new HashMap<>();
    }

    /**
     * Add a property to this template.
     * 
     * @param key Property name
     * @param value Property value
     */
    public void addProperty(String key, String value) {
        if (properties == null) {
            properties = new HashMap<>();
        }
        properties.put(key, value);
    }

    /**
     * Add an element distribution to this template.
     * This controls how elements (furniture, decorations, etc.) are distributed in rooms.
     * 
     * @param elementType The type of element
     * @param distribution Distribution pattern or frequency
     */
    public void addElementDistribution(String elementType, String distribution) {
        if (elementDistributions == null) {
            elementDistributions = new HashMap<>();
        }
        elementDistributions.put(elementType, distribution);
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDefaultFloorTerrain() {
        return defaultFloorTerrain;
    }

    public void setDefaultFloorTerrain(String defaultFloorTerrain) {
        this.defaultFloorTerrain = defaultFloorTerrain;
    }

    public Map<String, String> getElementDistributions() {
        return elementDistributions;
    }

    public void setElementDistributions(Map<String, String> elementDistributions) {
        this.elementDistributions = elementDistributions;
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    /**
     * Get a property value by key.
     * 
     * @param key Property key
     * @return The property value, or null if not found
     */
    public Object getProperty(String key) {
        return properties != null ? properties.get(key) : null;
    }

    /**
     * Get a property value by key, with a default if not found.
     * 
     * @param key Property key
     * @param defaultValue Default value to return if property not found
     * @return The property value, or defaultValue if not found
     */
    public Object getPropertyOrDefault(String key, Object defaultValue) {
        return properties != null ? properties.getOrDefault(key, defaultValue) : defaultValue;
    }

    @Override
    public String toString() {
        return "RoomTemplate[id=" + id + ", name=" + name + "]";
    }
}
