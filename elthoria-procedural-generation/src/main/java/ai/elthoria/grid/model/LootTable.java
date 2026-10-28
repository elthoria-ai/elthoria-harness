package ai.elthoria.grid.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Represents a loot table that can be rolled on to determine drops
 */
public class LootTable {
    private String id;
    private String name;
    private List<LootEntry> entries = new ArrayList<>();
    private Map<String, Object> properties = new HashMap<>();
    
    // Weights for random generation
    private Map<String, Float> rarityWeights = new HashMap<>();
    private Map<String, Float> typeWeights = new HashMap<>();
    
    public LootTable(String id, String name) {
        this.id = id;
        this.name = name;
        initializeDefaultWeights();
    }
    
    /**
     * Initialize default weights for item generation
     */
    private void initializeDefaultWeights() {
        // Default rarity weights
        rarityWeights.put("common", 0.6f);
        rarityWeights.put("uncommon", 0.25f);
        rarityWeights.put("rare", 0.1f);
        rarityWeights.put("very_rare", 0.04f);
        rarityWeights.put("legendary", 0.01f);
        
        // Default type weights
        typeWeights.put("weapon", 0.25f);
        typeWeights.put("armor", 0.2f);
        typeWeights.put("potion", 0.15f);
        typeWeights.put("scroll", 0.1f);
        typeWeights.put("wand", 0.05f);
        typeWeights.put("ring", 0.05f);
        typeWeights.put("treasure", 0.1f);
        typeWeights.put("misc", 0.1f);
    }
    
    /**
     * Roll on the loot table to get a list of items
     */
    public List<Item> roll(Random random) {
        List<Item> result = new ArrayList<>();
        
        for (LootEntry entry : entries) {
            if (entry.shouldDrop(random)) {
                result.addAll(entry.generateItems(random));
            }
        }
        
        return result;
    }
    
    /**
     * Generate a random item based on the weights
     */
    public Item generateRandomItem(Random random) {
        // Select a rarity based on weights
        String rarity = selectWeightedOption(rarityWeights, random);
        
        // Select a type based on weights
        String type = selectWeightedOption(typeWeights, random);
        
        // Generate a unique ID
        String itemId = "I" + (random.nextInt(9000) + 1000);
        
        // Generate a name based on type and rarity
        String name = generateItemName(type, rarity, random);
        
        return new Item(itemId, name, type, rarity);
    }
    
    /**
     * Generate a suitable name for an item
     */
    private String generateItemName(String type, String rarity, Random random) {
        String base = "";
        
        // Basic name based on type
        switch (type) {
            case "weapon":
                String[] weapons = {"Sword", "Axe", "Mace", "Dagger", "Spear", "Bow", "Hammer"};
                base = weapons[random.nextInt(weapons.length)];
                break;
            case "armor":
                String[] armors = {"Helmet", "Chestplate", "Gauntlets", "Boots", "Shield"};
                base = armors[random.nextInt(armors.length)];
                break;
            case "potion":
                String[] potions = {"Healing", "Strength", "Invisibility", "Speed", "Resistance"};
                base = potions[random.nextInt(potions.length)] + " Potion";
                break;
            case "scroll":
                String[] scrolls = {"Fireball", "Teleport", "Charm", "Protection", "Summoning"};
                base = "Scroll of " + scrolls[random.nextInt(scrolls.length)];
                break;
            default:
                String[] items = {"Amulet", "Ring", "Orb", "Wand", "Trinket", "Charm"};
                base = items[random.nextInt(items.length)];
        }
        
        // Add prefix based on rarity
        if (!rarity.equals("common")) {
            String prefix = "";
            
            switch (rarity) {
                case "uncommon":
                    String[] uncommonPrefixes = {"Fine", "Quality", "Superior", "Polished"};
                    prefix = uncommonPrefixes[random.nextInt(uncommonPrefixes.length)];
                    break;
                case "rare":
                    String[] rarePrefixes = {"Exceptional", "Impressive", "Remarkable", "Excellent"};
                    prefix = rarePrefixes[random.nextInt(rarePrefixes.length)];
                    break;
                case "very_rare":
                    String[] veryRarePrefixes = {"Magnificent", "Wondrous", "Marvelous", "Extraordinary"};
                    prefix = veryRarePrefixes[random.nextInt(veryRarePrefixes.length)];
                    break;
                case "legendary":
                    String[] legendaryPrefixes = {"Legendary", "Mythical", "Ancient", "Fabled"};
                    prefix = legendaryPrefixes[random.nextInt(legendaryPrefixes.length)];
                    break;
            }
            
            return prefix + " " + base;
        }
        
        return base;
    }
    
    /**
     * Select a random option based on weights
     */
    private String selectWeightedOption(Map<String, Float> weights, Random random) {
        float total = 0;
        for (float weight : weights.values()) {
            total += weight;
        }
        
        float value = random.nextFloat() * total;
        float runningTotal = 0;
        
        for (Map.Entry<String, Float> entry : weights.entrySet()) {
            runningTotal += entry.getValue();
            if (value <= runningTotal) {
                return entry.getKey();
            }
        }
        
        // Fallback (should never happen if weights are positive)
        return weights.keySet().iterator().next();
    }
    
    /**
     * Add a loot entry to the table
     */
    public void addEntry(LootEntry entry) {
        entries.add(entry);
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
    
    public List<LootEntry> getEntries() {
        return entries;
    }
    
    public void setEntries(List<LootEntry> entries) {
        this.entries = entries;
    }
    
    public Map<String, Object> getProperties() {
        return properties;
    }
    
    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }
    
    public Map<String, Float> getRarityWeights() {
        return rarityWeights;
    }
    
    public void setRarityWeights(Map<String, Float> rarityWeights) {
        this.rarityWeights = rarityWeights;
    }
    
    public Map<String, Float> getTypeWeights() {
        return typeWeights;
    }
    
    public void setTypeWeights(Map<String, Float> typeWeights) {
        this.typeWeights = typeWeights;
    }
    
    public void setProperty(String key, Object value) {
        this.properties.put(key, value);
    }
    
    public Object getProperty(String key) {
        return this.properties.get(key);
    }
}
