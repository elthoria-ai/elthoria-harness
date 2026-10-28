package ai.elthoria.grid.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Represents a single entry in a loot table
 */
@Data
@NoArgsConstructor
public class LootEntry {
    private String id;
    private float chance = 1.0f;  // Chance to drop (1.0 = 100%)
    private int minRolls = 1;
    private int maxRolls = 1;
    private List<Item> items = new ArrayList<>();
    private Map<String, Object> properties = new HashMap<>();
    
    /**
     * Create a loot entry with a specified chance to drop
     */
    public LootEntry(String id, float chance) {
        this.id = id;
        this.chance = chance;
    }
    
    /**
     * Create a loot entry with a specific roll range
     */
    public LootEntry(String id, float chance, int minRolls, int maxRolls) {
        this.id = id;
        this.chance = chance;
        this.minRolls = minRolls;
        this.maxRolls = maxRolls;
    }
    
    /**
     * Determine whether this entry should drop based on its chance
     */
    public boolean shouldDrop(Random random) {
        return random.nextFloat() <= chance;
    }
    
    /**
     * Generate items from this loot entry
     */
    public List<Item> generateItems(Random random) {
        List<Item> result = new ArrayList<>();
        
        // Determine how many rolls
        int rolls = minRolls;
        if (maxRolls > minRolls) {
            rolls = minRolls + random.nextInt(maxRolls - minRolls + 1);
        }
        
        // For each roll, add a copy of each item
        for (int i = 0; i < rolls; i++) {
            for (Item item : items) {
                // Create a new instance with the same properties
                Item newItem = new Item(
                    item.getId() + "_" + i,
                    item.getName(),
                    item.getType(),
                    item.getRarity()
                );
                
                // Copy properties
                for (Map.Entry<String, Object> prop : item.getProperties().entrySet()) {
                    newItem.setProperty(prop.getKey(), prop.getValue());
                }
                
                result.add(newItem);
            }
        }
        
        return result;
    }
    
    /**
     * Add an item to this loot entry
     */
    public void addItem(Item item) {
        items.add(item);
    }
    
    public void setProperty(String key, Object value) {
        this.properties.put(key, value);
    }
    
    public Object getProperty(String key) {
        return this.properties.get(key);
    }
}
