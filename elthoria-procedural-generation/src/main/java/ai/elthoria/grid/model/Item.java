package ai.elthoria.grid.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents an item that can be found in the game
 */
@Data
@NoArgsConstructor
public class Item {
    private String id;
    private String name;
    private String type;
    private String rarity;
    private Map<String, Object> properties;
    
    public Item(String id, String name) {
        this.id = id;
        this.name = name;
        this.properties = new HashMap<>();
    }
    
    public Item(String id, String name, String type, String rarity) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.rarity = rarity;
        this.properties = new HashMap<>();
    }
    
    public void setProperty(String key, Object value) {
        this.properties.put(key, value);
    }
    
    public Object getProperty(String key) {
        return this.properties.get(key);
    }
}
