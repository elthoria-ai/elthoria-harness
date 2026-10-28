package ai.elthoria.grid.model;

import ai.elthoria.grid.difficulty.CRStatCalculator;
import com.fasterxml.jackson.annotation.JsonProperty;
import ai.elthoria.models.dto.ParsedAntlrData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents an entity in the grid (NPC, monster, etc.)
 */
@Data
@NoArgsConstructor
public class Entity {
    private String id;
    private String type;
    private String name;
    private char symbol;
    private Position position;
    private Map<String, String> properties;
    private String challengeRating; // CR for monsters
    private ParsedAntlrData.EntityStatBlock statBlock; // Complete stat block
    private Integer initiative; // Initiative roll for combat tracking
    
    /**
     * Create a new entity with an ID, type, and name
     */
    public Entity(String id, String type, String name) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.properties = new HashMap<>();
        
        // Set default symbol based on type
        if (type.equalsIgnoreCase("npc")) {
            this.symbol = 'N';
        } else if (type.equalsIgnoreCase("player")) {
            this.symbol = 'P';
        } else if (type.equalsIgnoreCase("monster")) {
            this.symbol = 'M';
        } else {
            this.symbol = 'E';
        }
    }
    
    /**
     * Create entity with CR (for monsters)
     */
    public Entity(String id, String type, String name, String challengeRating) {
        this(id, type, name);
        this.challengeRating = challengeRating;
        
        // Set symbol based on CR for monsters
        if (!type.equalsIgnoreCase("npc") && challengeRating != null) {
            this.symbol = CRStatCalculator.crToSymbol(challengeRating);
        }
    }
    
    /**
     * Add a property to the entity
     */
    public void addProperty(String key, String value) {
        properties.put(key, value);
    }
    
    /**
     * Get a property from the entity
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
    
    /**
     * Set the Challenge Rating (and update symbol accordingly)
     */
    public void setChallengeRating(String challengeRating) {
        this.challengeRating = challengeRating;
        
        // Update symbol for non-NPC entities
        if (challengeRating != null && !type.equalsIgnoreCase("npc")) {
            this.symbol = CRStatCalculator.crToSymbol(challengeRating);
        }
    }
    
    /**
     * Set the complete stat block
     */
    public void setStatBlock(ParsedAntlrData.EntityStatBlock statBlock) {
        this.statBlock = statBlock;
        
        // Sync CR if stat block has it
        if (statBlock != null && statBlock.getCr() != null) {
            this.challengeRating = statBlock.getCr();
            
            // Update symbol for non-NPC entities
            if (!type.equalsIgnoreCase("npc")) {
                this.symbol = CRStatCalculator.crToSymbol(this.challengeRating);
            }
        }
    }
    
    /**
     * Check if this entity is an NPC (non-combatant)
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public boolean isNPC() {
        return type != null && type.equalsIgnoreCase("npc");
    }

    /**
     * Check if this entity is a monster/combatant
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public boolean isMonster() {
        return !isNPC() && challengeRating != null;
    }
}
