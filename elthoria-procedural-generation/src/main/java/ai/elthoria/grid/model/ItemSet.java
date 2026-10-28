package ai.elthoria.grid.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a set of related items that provide bonuses when collected
 */
public class ItemSet {
    private String id;
    private String name;
    private List<Item> items = new ArrayList<>();
    private Map<Integer, String> setBonuses = new HashMap<>();
    private Map<String, Object> properties = new HashMap<>();
    
    public ItemSet(String id, String name) {
        this.id = id;
        this.name = name;
    }
    
    /**
     * Add an item to the set
     */
    public void addItem(Item item) {
        items.add(item);
        // Set the item's set reference
        item.setProperty("set_id", id);
        item.setProperty("set_name", name);
    }
    
    /**
     * Add a set bonus for having a specific number of items from the set
     */
    public void addSetBonus(int itemCount, String bonus) {
        setBonuses.put(itemCount, bonus);
    }
    
    /**
     * Get the bonus for having a specific number of items from the set
     */
    public String getSetBonus(int itemCount) {
        // Find the highest applicable bonus
        int highestApplicable = 0;
        
        for (int count : setBonuses.keySet()) {
            if (count <= itemCount && count > highestApplicable) {
                highestApplicable = count;
            }
        }
        
        return setBonuses.get(highestApplicable);
    }
    
    /**
     * Get all bonuses that apply with a specific number of items from the set
     */
    public List<String> getAllApplicableBonuses(int itemCount) {
        List<String> bonuses = new ArrayList<>();
        
        for (Map.Entry<Integer, String> entry : setBonuses.entrySet()) {
            if (entry.getKey() <= itemCount) {
                bonuses.add(entry.getValue());
            }
        }
        
        return bonuses;
    }
    
    // Getters and setters
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public List<Item> getItems() {
        return items;
    }
    
    public void setItems(List<Item> items) {
        this.items = items;
    }
    
    public Map<Integer, String> getSetBonuses() {
        return setBonuses;
    }
    
    public void setSetBonuses(Map<Integer, String> setBonuses) {
        this.setBonuses = setBonuses;
    }
    
    public Map<String, Object> getProperties() {
        return properties;
    }
    
    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }
    
    public void setProperty(String key, Object value) {
        this.properties.put(key, value);
    }
    
    public Object getProperty(String key) {
        return this.properties.get(key);
    }
}
