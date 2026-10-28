package ai.elthoria.grid.themes;

/**
 * Archetypes for items that can be themed
 */
public enum ItemArchetype {
    // Weapons
    BLADE("Blade", ItemCategory.WEAPON, PowerLevel.VARIES),
    STAFF("Staff", ItemCategory.WEAPON, PowerLevel.VARIES),
    BOW("Bow", ItemCategory.WEAPON, PowerLevel.VARIES),
    HAMMER("Hammer", ItemCategory.WEAPON, PowerLevel.VARIES),
    AXE("Axe", ItemCategory.WEAPON, PowerLevel.VARIES),
    DAGGER("Dagger", ItemCategory.WEAPON, PowerLevel.VARIES),
    SPEAR("Spear", ItemCategory.WEAPON, PowerLevel.VARIES),
    
    // Armor
    PLATE("Plate Armor", ItemCategory.ARMOR, PowerLevel.VARIES),
    CHAIN("Chain Armor", ItemCategory.ARMOR, PowerLevel.VARIES),
    LEATHER("Leather Armor", ItemCategory.ARMOR, PowerLevel.VARIES),
    ROBES("Robes", ItemCategory.ARMOR, PowerLevel.VARIES),
    SHIELD("Shield", ItemCategory.ARMOR, PowerLevel.VARIES),
    
    // Accessories
    RING("Ring", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    AMULET("Amulet", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    BRACERS("Bracers", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    BELT("Belt", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    CLOAK("Cloak", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    BOOTS("Boots", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    GLOVES("Gloves", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    HELM("Helm", ItemCategory.ACCESSORY, PowerLevel.VARIES),
    
    // Consumables
    POTION("Potion", ItemCategory.CONSUMABLE, PowerLevel.VARIES),
    SCROLL("Scroll", ItemCategory.CONSUMABLE, PowerLevel.VARIES),
    ELIXIR("Elixir", ItemCategory.CONSUMABLE, PowerLevel.VARIES),
    FOOD("Food", ItemCategory.CONSUMABLE, PowerLevel.MUNDANE),
    
    // Tools
    TOOL_KIT("Tool Kit", ItemCategory.TOOL, PowerLevel.MUNDANE),
    LOCKPICKS("Lockpicks", ItemCategory.TOOL, PowerLevel.MUNDANE),
    ROPE("Rope", ItemCategory.TOOL, PowerLevel.MUNDANE),
    TORCH("Torch", ItemCategory.TOOL, PowerLevel.MUNDANE),
    LANTERN("Lantern", ItemCategory.TOOL, PowerLevel.MUNDANE),
    
    // Treasure
    GEM("Gem", ItemCategory.TREASURE, PowerLevel.VARIES),
    COIN("Coins", ItemCategory.TREASURE, PowerLevel.MUNDANE),
    JEWELRY("Jewelry", ItemCategory.TREASURE, PowerLevel.VARIES),
    ART("Art Object", ItemCategory.TREASURE, PowerLevel.VARIES),
    RELIC("Relic", ItemCategory.TREASURE, PowerLevel.RARE),
    
    // Quest Items
    KEY("Key", ItemCategory.QUEST_ITEM, PowerLevel.MUNDANE),
    MAP("Map", ItemCategory.QUEST_ITEM, PowerLevel.MUNDANE),
    TOME("Tome", ItemCategory.QUEST_ITEM, PowerLevel.VARIES),
    ARTIFACT("Artifact", ItemCategory.QUEST_ITEM, PowerLevel.LEGENDARY);
    
    private final String baseName;
    private final ItemCategory category;
    private final PowerLevel defaultPower;
    
    ItemArchetype(String baseName, ItemCategory category, PowerLevel defaultPower) {
        this.baseName = baseName;
        this.category = category;
        this.defaultPower = defaultPower;
    }
    
    public String getBaseName() {
        return baseName;
    }
    
    public ItemCategory getCategory() {
        return category;
    }
    
    public PowerLevel getDefaultPower() {
        return defaultPower;
    }
    
    public enum ItemCategory {
        WEAPON, ARMOR, ACCESSORY, CONSUMABLE, TOOL, TREASURE, QUEST_ITEM
    }
    
    public enum PowerLevel {
        MUNDANE(0),
        UNCOMMON(1),
        RARE(2),
        LEGENDARY(3),
        VARIES(-1); // Power level determined at generation time
        
        private final int tier;
        
        PowerLevel(int tier) {
            this.tier = tier;
        }
        
        public int getTier() {
            return tier;
        }
    }
}
