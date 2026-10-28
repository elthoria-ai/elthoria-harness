package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a loot container in the grid (chest, cache, etc.)
 */
public class LootContainer {
    private String id;
    private String description;
    private Position position;
    private String[] items;
    private Map<String, String> properties;
    
    /**
     * Create a new loot container with an ID and description
     */
    @JsonCreator
    public LootContainer(@JsonProperty("id") String id,
                         @JsonProperty("description") String description) {
        this.id = id;
        this.description = description;
        this.items = new String[0];
        this.properties = new HashMap<>();
    }
    
    /**
     * Get the loot container ID
     */
    public String getId() {
        return id;
    }
    
    /**
     * Set the loot container ID
     */
    public void setId(String id) {
        this.id = id;
    }
    
    /**
     * Get the loot container description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Set the loot container description
     */
    public void setDescription(String description) {
        this.description = description;
    }
    
    /**
     * Get the loot container position
     */
    public Position getPosition() {
        return position;
    }
    
    /**
     * Set the loot container position
     */
    public void setPosition(Position position) {
        this.position = position;
    }
    
    /**
     * Get the items in the loot container
     */
    public String[] getItems() {
        return items;
    }
    
    /**
     * Set the items in the loot container
     */
    public void setItems(String[] items) {
        this.items = items;
    }
    
    /**
     * Add an item to the loot container
     */
    public void addItem(String item) {
        String[] newItems = Arrays.copyOf(items, items.length + 1);
        newItems[items.length] = item;
        this.items = newItems;
    }
    
    /**
     * Get the loot container properties
     */
    public Map<String, String> getProperties() {
        return properties;
    }
    
    /**
     * Set the loot container properties
     */
    public void setProperties(Map<String, String> properties) {
        this.properties = properties;
    }
    
    /**
     * Add a property to the loot container
     */
    public void addProperty(String key, String value) {
        properties.put(key, value);
    }
    
    /**
     * Get a property from the loot container
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
}
