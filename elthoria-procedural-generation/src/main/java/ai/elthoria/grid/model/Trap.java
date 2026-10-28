package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a trap in the grid
 */
public class Trap {
    private String id;
    private String type;
    private String description;
    private Position position;
    private Map<String, String> properties;
    
    /**
     * Create a new trap with an ID, type, and description
     */
    @JsonCreator
    public Trap(@JsonProperty("id") String id,
                @JsonProperty("type") String type,
                @JsonProperty("description") String description) {
        this.id = id;
        this.type = type;
        this.description = description;
        this.properties = new HashMap<>();
    }
    
    /**
     * Get the trap ID
     */
    public String getId() {
        return id;
    }
    
    /**
     * Set the trap ID
     */
    public void setId(String id) {
        this.id = id;
    }
    
    /**
     * Get the trap type
     */
    public String getType() {
        return type;
    }
    
    /**
     * Set the trap type
     */
    public void setType(String type) {
        this.type = type;
    }
    
    /**
     * Get the trap description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Set the trap description
     */
    public void setDescription(String description) {
        this.description = description;
    }
    
    /**
     * Get the trap position
     */
    public Position getPosition() {
        return position;
    }
    
    /**
     * Set the trap position
     */
    public void setPosition(Position position) {
        this.position = position;
    }
    
    /**
     * Get the trap properties
     */
    public Map<String, String> getProperties() {
        return properties;
    }
    
    /**
     * Set the trap properties
     */
    public void setProperties(Map<String, String> properties) {
        this.properties = properties;
    }
    
    /**
     * Add a property to the trap
     */
    public void addProperty(String key, String value) {
        properties.put(key, value);
    }
    
    /**
     * Get a property from the trap
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
}
