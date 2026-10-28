package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents an interactive object in the grid (furniture, mechanism, etc.)
 */
public class InteractiveObject {
    private String id;
    private String type;
    private String description;
    private char symbol;
    private Position position;
    private Map<String, String> properties;
    
    /**
     * Create a new interactive object with an ID, type, and description
     */
    @JsonCreator
    public InteractiveObject(@JsonProperty("id") String id,
                             @JsonProperty("type") String type,
                             @JsonProperty("description") String description) {
        this.id = id;
        this.type = type;
        this.description = description;
        this.properties = new HashMap<>();
        this.symbol = 'O'; // Default symbol for objects
    }
    
    /**
     * Get the object ID
     */
    public String getId() {
        return id;
    }
    
    /**
     * Set the object ID
     */
    public void setId(String id) {
        this.id = id;
    }
    
    /**
     * Get the object type
     */
    public String getType() {
        return type;
    }
    
    /**
     * Set the object type
     */
    public void setType(String type) {
        this.type = type;
    }
    
    /**
     * Get the object description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Set the object description
     */
    public void setDescription(String description) {
        this.description = description;
    }
    
    /**
     * Get the object symbol (character representation on grid)
     */
    public char getSymbol() {
        return symbol;
    }
    
    /**
     * Set the object symbol
     */
    public void setSymbol(char symbol) {
        this.symbol = symbol;
    }
    
    /**
     * Get the object position
     */
    public Position getPosition() {
        return position;
    }
    
    /**
     * Set the object position
     */
    public void setPosition(Position position) {
        this.position = position;
    }
    
    /**
     * Get the object properties
     */
    public Map<String, String> getProperties() {
        return properties;
    }
    
    /**
     * Set the object properties
     */
    public void setProperties(Map<String, String> properties) {
        this.properties = properties;
    }
    
    /**
     * Add a property to the object
     */
    public void addProperty(String key, String value) {
        properties.put(key, value);
    }
    
    /**
     * Get a property from the object
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
    
    /**
     * Get string representation of the object
     */
    @Override
    public String toString() {
        return "InteractiveObject{" +
                "id='" + id + '\'' +
                ", type='" + type + '\'' +
                ", description='" + description + '\'' +
                ", position=" + position +
                '}';
    }
}
