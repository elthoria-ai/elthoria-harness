package ai.elthoria.grid.model;

import java.util.Map;

/**
 * Represents a resource node in the dungeon that can be harvested or collected.
 * Examples: ore veins, herb patches, magical crystals.
 */
public class ResourceNode extends InteractiveObject {
    
    private String resourceType;
    private int quantity;
    private int maxQuantity;
    private String harvestRequirement;
    private int harvestDifficulty;
    private long lastHarvestTime;
    private long respawnTime; // in milliseconds, 0 for no respawn
    
    public ResourceNode(String id, String type, String description) {
        super(id, type, description);
        this.resourceType = type;
        this.quantity = 3;
        this.maxQuantity = 3;
        this.harvestRequirement = "none";
        this.harvestDifficulty = 10;
        this.lastHarvestTime = 0;
        this.respawnTime = 0;
    }
    
    // Resource types
    public static class ResourceTypes {
        public static final String METAL_ORE = "metal_ore";
        public static final String PRECIOUS_METAL = "precious_metal";
        public static final String GEMS = "gems";
        public static final String HERBS = "herbs";
        public static final String RARE_HERBS = "rare_herbs";
        public static final String WOOD = "wood";
        public static final String STONE = "stone";
        public static final String CRYSTAL = "crystal";
        public static final String MAGIC_CRYSTAL = "magic_crystal";
        public static final String WATER_SOURCE = "water_source";
        public static final String FOSSIL = "fossil";
        public static final String ENCHANTED_MATERIAL = "enchanted_material";
        public static final String ALCHEMICAL_REAGENT = "alchemical_reagent";
    }
    
    /**
     * Creates a resource node with predefined properties
     */
    public static ResourceNode create(String id, String resourceType) {
        ResourceNode node;
        
        switch (resourceType) {
            case ResourceTypes.METAL_ORE:
                node = new ResourceNode(id, resourceType, "A vein of metal ore");
                node.setSymbol('≡');
                node.setQuantity(5);
                node.setMaxQuantity(5);
                node.setHarvestRequirement("pickaxe");
                node.setHarvestDifficulty(12);
                node.addProperty("ore_type", "iron");
                break;
                
            case ResourceTypes.PRECIOUS_METAL:
                node = new ResourceNode(id, resourceType, "A vein of precious metal");
                node.setSymbol('≡');
                node.setQuantity(3);
                node.setMaxQuantity(3);
                node.setHarvestRequirement("pickaxe");
                node.setHarvestDifficulty(15);
                node.addProperty("ore_type", "gold");
                break;
                
            case ResourceTypes.GEMS:
                node = new ResourceNode(id, resourceType, "A cluster of gemstones");
                node.setSymbol('◆');
                node.setQuantity(2);
                node.setMaxQuantity(2);
                node.setHarvestRequirement("mining_tools");
                node.setHarvestDifficulty(18);
                node.addProperty("gem_type", "ruby");
                break;
                
            case ResourceTypes.HERBS:
                node = new ResourceNode(id, resourceType, "A patch of useful herbs");
                node.setSymbol('♣');
                node.setQuantity(4);
                node.setMaxQuantity(4);
                node.setHarvestRequirement("herbalism_kit");
                node.setHarvestDifficulty(10);
                node.setRespawnTime(24 * 60 * 60 * 1000); // 24 hours
                break;
                
            case ResourceTypes.RARE_HERBS:
                node = new ResourceNode(id, resourceType, "A rare medicinal plant");
                node.setSymbol('♣');
                node.setQuantity(1);
                node.setMaxQuantity(1);
                node.setHarvestRequirement("herbalism_kit");
                node.setHarvestDifficulty(15);
                node.addProperty("herb_type", "moonflower");
                node.setRespawnTime(7 * 24 * 60 * 60 * 1000); // 7 days
                break;
                
            case ResourceTypes.MAGIC_CRYSTAL:
                node = new ResourceNode(id, resourceType, "A pulsing magical crystal");
                node.setSymbol('♦');
                node.setQuantity(1);
                node.setMaxQuantity(1);
                node.setHarvestRequirement("arcana_proficiency");
                node.setHarvestDifficulty(20);
                node.addProperty("magic_type", "raw_mana");
                node.addProperty("power_level", "moderate");
                break;
                
            case ResourceTypes.WATER_SOURCE:
                node = new ResourceNode(id, resourceType, "A fresh water spring");
                node.setSymbol('≈');
                node.setQuantity(999);
                node.setMaxQuantity(999);
                node.setHarvestRequirement("container");
                node.setHarvestDifficulty(5);
                node.addProperty("water_quality", "pure");
                node.addProperty("infinite", "true");
                break;
                
            case ResourceTypes.ALCHEMICAL_REAGENT:
                node = new ResourceNode(id, resourceType, "Strange alchemical components");
                node.setSymbol('¿');
                node.setQuantity(3);
                node.setMaxQuantity(3);
                node.setHarvestRequirement("alchemy_supplies");
                node.setHarvestDifficulty(14);
                node.addProperty("reagent_type", "phosphorous_fungi");
                break;
                
            default:
                node = new ResourceNode(id, resourceType, "A resource node");
                node.setSymbol('?');
        }
        
        return node;
    }
    
    /**
     * Attempts to harvest resources from this node
     * @param amount The amount to harvest
     * @return The actual amount harvested
     */
    public int harvest(int amount) {
        if (quantity <= 0) {
            return 0;
        }
        
        int harvested = Math.min(amount, quantity);
        quantity -= harvested;
        lastHarvestTime = System.currentTimeMillis();
        
        // Mark as depleted if empty
        if (quantity <= 0) {
            addProperty("depleted", "true");
            if (respawnTime <= 0) {
                setSymbol('x'); // Permanent depletion marker
            }
        }
        
        return harvested;
    }
    
    /**
     * Checks if the node can be harvested
     */
    public boolean canHarvest() {
        return quantity > 0;
    }
    
    /**
     * Checks if the node should respawn
     */
    public boolean shouldRespawn() {
        if (respawnTime <= 0 || quantity >= maxQuantity) {
            return false;
        }
        
        long currentTime = System.currentTimeMillis();
        return (currentTime - lastHarvestTime) >= respawnTime;
    }
    
    /**
     * Respawns the resource node
     */
    public void respawn() {
        quantity = maxQuantity;
        // Remove depleted marker
        Map<String, String> props = getProperties();
        props.remove("depleted");
        setProperties(props);
    }
    
    /**
     * Gets a description of the harvest requirement
     */
    public String getHarvestRequirementDescription() {
        switch (harvestRequirement) {
            case "pickaxe":
                return "Requires a pickaxe to harvest";
            case "mining_tools":
                return "Requires mining tools";
            case "herbalism_kit":
                return "Requires an herbalism kit";
            case "arcana_proficiency":
                return "Requires knowledge of arcana";
            case "alchemy_supplies":
                return "Requires alchemist's supplies";
            case "container":
                return "Requires a container";
            case "none":
                return "Can be gathered by hand";
            default:
                return "Requires " + harvestRequirement;
        }
    }
    
    // Getters and setters
    
    public String getResourceType() {
        return resourceType;
    }
    
    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }
    
    public int getQuantity() {
        return quantity;
    }
    
    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, quantity);
    }
    
    public int getMaxQuantity() {
        return maxQuantity;
    }
    
    public void setMaxQuantity(int maxQuantity) {
        this.maxQuantity = Math.max(1, maxQuantity);
    }
    
    public String getHarvestRequirement() {
        return harvestRequirement;
    }
    
    public void setHarvestRequirement(String harvestRequirement) {
        this.harvestRequirement = harvestRequirement;
    }
    
    public int getHarvestDifficulty() {
        return harvestDifficulty;
    }
    
    public void setHarvestDifficulty(int harvestDifficulty) {
        this.harvestDifficulty = harvestDifficulty;
    }
    
    public long getLastHarvestTime() {
        return lastHarvestTime;
    }
    
    public void setLastHarvestTime(long lastHarvestTime) {
        this.lastHarvestTime = lastHarvestTime;
    }
    
    public long getRespawnTime() {
        return respawnTime;
    }
    
    public void setRespawnTime(long respawnTime) {
        this.respawnTime = respawnTime;
    }
    
    @Override
    public String toString() {
        return "ResourceNode{" +
               "id='" + getId() + '\'' +
               ", resourceType='" + resourceType + '\'' +
               ", quantity=" + quantity + "/" + maxQuantity +
               ", harvestRequirement='" + harvestRequirement + '\'' +
               ", difficulty=" + harvestDifficulty +
               ", position=" + getPosition() +
               '}';
    }
}
