package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;
import java.util.HashMap;

/**
 * Represents a passage connecting two areas in the TTRPG system
 */
@Data
public class Passage {
    private String id;
    private String type;
    private String description;
    private Position fromPosition;
    private Position toPosition;
    private Map<String, String> properties;
    private char symbol;
    private boolean bidirectional;
    private String status;
    private int width;

    /**
     * Create a new passage
     * 
     * @param id Passage identifier
     * @param type Type of passage (corridor, door, etc.)
     * @param description Description of the passage
     */
    @JsonCreator
    public Passage(@JsonProperty("id") String id,
                   @JsonProperty("type") String type,
                   @JsonProperty("description") String description) {
        this.id = id;
        this.type = type;
        this.description = description;
        this.properties = new HashMap<>();
        this.bidirectional = true; // Default to bidirectional
        this.status = "open"; // Default to open
        
        // Set a default symbol based on type
        switch (type) {
            case "door":
                this.symbol = '+';
                break;
            case "secret_door":
                this.symbol = 'S';
                break;
            case "stairway":
                this.symbol = '>';
                break;
            case "trapdoor":
            case "hatch":
                this.symbol = '^';
                break;
            case "portal":
                this.symbol = 'O';
                break;
            default:
                this.symbol = 'P';
                break;
        }
    }

    /**
     * Add a property to the passage
     */
    public void addProperty(String key, String value) {
        this.properties.put(key, value);
    }
}
