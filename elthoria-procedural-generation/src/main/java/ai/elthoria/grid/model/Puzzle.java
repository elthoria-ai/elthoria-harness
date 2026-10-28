package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a puzzle in the grid
 */
public class Puzzle {
    private String id;
    private String type;
    private String description;
    private Position position;
    private Map<String, String> properties;
    
    /**
     * Create a new puzzle with an ID, type, and description
     */
    @JsonCreator
    public Puzzle(@JsonProperty("id") String id,
                  @JsonProperty("type") String type,
                  @JsonProperty("description") String description) {
        this.id = id;
        this.type = type;
        this.description = description;
        this.properties = new HashMap<>();
    }
    
    /**
     * Get the puzzle ID
     */
    public String getId() {
        return id;
    }
    
    /**
     * Set the puzzle ID
     */
    public void setId(String id) {
        this.id = id;
    }
    
    /**
     * Get the puzzle type
     */
    public String getType() {
        return type;
    }
    
    /**
     * Set the puzzle type
     */
    public void setType(String type) {
        this.type = type;
    }
    
    /**
     * Get the puzzle description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Set the puzzle description
     */
    public void setDescription(String description) {
        this.description = description;
    }
    
    /**
     * Get the puzzle position
     */
    public Position getPosition() {
        return position;
    }
    
    /**
     * Set the puzzle position
     */
    public void setPosition(Position position) {
        this.position = position;
    }
    
    /**
     * Get the puzzle properties
     */
    public Map<String, String> getProperties() {
        return properties;
    }
    
    /**
     * Set the puzzle properties
     */
    public void setProperties(Map<String, String> properties) {
        this.properties = properties;
    }
    
    /**
     * Add a property to the puzzle
     */
    public void addProperty(String key, String value) {
        properties.put(key, value);
    }
    
    /**
     * Get a property from the puzzle
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
}
