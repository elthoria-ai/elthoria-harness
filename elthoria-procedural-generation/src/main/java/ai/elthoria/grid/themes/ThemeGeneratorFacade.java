package ai.elthoria.grid.themes;

import java.util.*;

/**
 * Facade class that provides easy access to all theme generators.
 * Simplifies the process of generating themed content.
 */
public class ThemeGeneratorFacade {
    private ItemThemeGenerator itemGenerator;
    private NPCThemeGenerator npcGenerator;
    private QuestThemeGenerator questGenerator;
    private Random random;
    
    public ThemeGeneratorFacade(long seed) {
        this.random = new Random(seed);
        this.itemGenerator = new ItemThemeGenerator(random);
        this.npcGenerator = new NPCThemeGenerator(random);
        this.questGenerator = new QuestThemeGenerator(random);
    }
    
    public ThemeGeneratorFacade(Random random) {
        this.random = random;
        this.itemGenerator = new ItemThemeGenerator(random);
        this.npcGenerator = new NPCThemeGenerator(random);
        this.questGenerator = new QuestThemeGenerator(random);
    }
    
    /**
     * Generate a themed item
     */
    public ThemedItem generateItem(ItemArchetype archetype, ThemeConfiguration themeConfig, 
                                    ItemArchetype.PowerLevel powerLevel) {
        String name = itemGenerator.generateItemName(archetype, themeConfig, powerLevel);
        Map<String, String> properties = itemGenerator.generateItemProperties(archetype, themeConfig, powerLevel);
        
        return new ThemedItem(name, archetype, powerLevel, properties);
    }
    
    /**
     * Generate a random themed item of appropriate power level
     */
    public ThemedItem generateRandomItem(ThemeConfiguration themeConfig, int targetPowerTier) {
        // Select random archetype
        ItemArchetype[] archetypes = ItemArchetype.values();
        ItemArchetype archetype = archetypes[random.nextInt(archetypes.length)];
        
        // Determine power level
        ItemArchetype.PowerLevel powerLevel;
        if (archetype.getDefaultPower() == ItemArchetype.PowerLevel.VARIES) {
            powerLevel = ItemArchetype.PowerLevel.values()[targetPowerTier];
        } else {
            powerLevel = archetype.getDefaultPower();
        }
        
        return generateItem(archetype, themeConfig, powerLevel);
    }
    
    /**
     * Generate a themed NPC
     */
    public NPCThemeGenerator.NPCProfile generateNPC(NPCArchetype archetype, ThemeConfiguration themeConfig) {
        return npcGenerator.generateNPC(archetype, themeConfig);
    }
    
    /**
     * Generate a random themed NPC
     */
    public NPCThemeGenerator.NPCProfile generateRandomNPC(ThemeConfiguration themeConfig) {
        NPCArchetype[] archetypes = NPCArchetype.values();
        NPCArchetype archetype = archetypes[random.nextInt(archetypes.length)];
        return generateNPC(archetype, themeConfig);
    }
    
    /**
     * Generate a themed quest
     */
    public QuestThemeGenerator.QuestProfile generateQuest(QuestArchetype archetype, 
                                                           ThemeConfiguration themeConfig,
                                                           int difficultyLevel) {
        return questGenerator.generateQuest(archetype, themeConfig, difficultyLevel);
    }
    
    /**
     * Generate a random themed quest
     */
    public QuestThemeGenerator.QuestProfile generateRandomQuest(ThemeConfiguration themeConfig, 
                                                                  int difficultyLevel) {
        QuestArchetype[] archetypes = QuestArchetype.values();
        QuestArchetype archetype = archetypes[random.nextInt(archetypes.length)];
        return generateQuest(archetype, themeConfig, difficultyLevel);
    }
    
    /**
     * Create a preset theme configuration for common dungeon types
     */
    public static ThemeConfiguration createPresetTheme(String presetName) {
        switch (presetName.toLowerCase()) {
            case "tomb":
            case "crypt":
                return new ThemeConfiguration(ThemeCategory.DEATH)
                    .addSecondaryTheme(ThemeCategory.TIME)
                    .addSecondaryTheme(ThemeCategory.BONE)
                    .setIntensity(8);
                    
            case "volcano":
            case "forge":
                return new ThemeConfiguration(ThemeCategory.FIRE)
                    .addSecondaryTheme(ThemeCategory.STONE)
                    .setIntensity(9);
                    
            case "tower":
            case "spire":
                return new ThemeConfiguration(ThemeCategory.ARCANE)
                    .addSecondaryTheme(ThemeCategory.SCHOLARLY)
                    .setIntensity(7);
                    
            case "temple":
            case "dark_temple":
                return new ThemeConfiguration(ThemeCategory.FORBIDDEN)
                    .addSecondaryTheme(ThemeCategory.RITUAL)
                    .setIntensity(9);
                    
            case "sanctuary":
            case "shrine":
                return new ThemeConfiguration(ThemeCategory.DIVINE)
                    .addSecondaryTheme(ThemeCategory.SERENITY)
                    .setIntensity(8);
                    
            case "ruins":
            case "ancient_ruins":
                return new ThemeConfiguration(ThemeCategory.RUINED)
                    .addSecondaryTheme(ThemeCategory.TIME)
                    .addSecondaryTheme(ThemeCategory.OVERGROWN)
                    .setIntensity(6);
                    
            case "mine":
            case "quarry":
                return new ThemeConfiguration(ThemeCategory.EARTH)
                    .addSecondaryTheme(ThemeCategory.METAL)
                    .setIntensity(7);
                    
            case "hideout":
            case "lair":
                return new ThemeConfiguration(ThemeCategory.CRIMINAL)
                    .addSecondaryTheme(ThemeCategory.DARKNESS)
                    .setIntensity(5);
                    
            case "warren":
            case "burrow":
                return new ThemeConfiguration(ThemeCategory.EARTH)
                    .addSecondaryTheme(ThemeCategory.CHAOS)
                    .setIntensity(6);
                    
            case "fortress":
            case "stronghold":
                return new ThemeConfiguration(ThemeCategory.MARTIAL)
                    .addSecondaryTheme(ThemeCategory.STONE)
                    .setIntensity(7);
                    
            case "caves":
            case "cavern":
                return new ThemeConfiguration(ThemeCategory.DARKNESS)
                    .addSecondaryTheme(ThemeCategory.STONE)
                    .setIntensity(6);
                    
            case "laboratory":
            case "workshop":
                return new ThemeConfiguration(ThemeCategory.SCHOLARLY)
                    .addSecondaryTheme(ThemeCategory.TECHNOLOGICAL)
                    .setIntensity(6);
                    
            case "frozen_vault":
            case "ice_cave":
                return new ThemeConfiguration(ThemeCategory.ICE)
                    .addSecondaryTheme(ThemeCategory.PRESERVED)
                    .setIntensity(7);
                    
            case "jungle_temple":
            case "overgrown_ruins":
                return new ThemeConfiguration(ThemeCategory.OVERGROWN)
                    .addSecondaryTheme(ThemeCategory.LIFE)
                    .addSecondaryTheme(ThemeCategory.TIME)
                    .setIntensity(6);
                    
            case "chaos_realm":
            case "twisted_halls":
                return new ThemeConfiguration(ThemeCategory.CHAOS)
                    .addSecondaryTheme(ThemeCategory.MADNESS)
                    .setIntensity(9);
                    
            case "perfect_sanctuary":
            case "ordered_halls":
                return new ThemeConfiguration(ThemeCategory.ORDER)
                    .addSecondaryTheme(ThemeCategory.PRISTINE)
                    .setIntensity(7);
                    
            case "shadow_realm":
            case "void":
                return new ThemeConfiguration(ThemeCategory.DARKNESS)
                    .addSecondaryTheme(ThemeCategory.DREAD)
                    .setIntensity(8);
                    
            case "radiant_citadel":
            case "light_temple":
                return new ThemeConfiguration(ThemeCategory.LIGHT)
                    .addSecondaryTheme(ThemeCategory.DIVINE)
                    .setIntensity(8);
                    
            case "cursed_halls":
            case "forbidden_zone":
                return new ThemeConfiguration(ThemeCategory.FORBIDDEN)
                    .addSecondaryTheme(ThemeCategory.DREAD)
                    .setIntensity(8);
                    
            case "market":
            case "bazaar":
                return new ThemeConfiguration(ThemeCategory.MERCANTILE)
                    .addSecondaryTheme(ThemeCategory.CRIMINAL)
                    .setIntensity(4);
                    
            case "barracks":
            case "military_camp":
                return new ThemeConfiguration(ThemeCategory.MARTIAL)
                    .addSecondaryTheme(ThemeCategory.ORDER)
                    .setIntensity(6);
                    
            case "crystal_cave":
            case "geode":
                return new ThemeConfiguration(ThemeCategory.CRYSTAL)
                    .addSecondaryTheme(ThemeCategory.LIGHT)
                    .setIntensity(7);
                    
            case "charnel_house":
            case "ossuary":
                return new ThemeConfiguration(ThemeCategory.BONE)
                    .addSecondaryTheme(ThemeCategory.DEATH)
                    .setIntensity(8);
                    
            case "living_dungeon":
            case "flesh_halls":
                return new ThemeConfiguration(ThemeCategory.FLESH)
                    .addSecondaryTheme(ThemeCategory.LIFE)
                    .addSecondaryTheme(ThemeCategory.DREAD)
                    .setIntensity(9);
                    
            case "generic_dungeon":
            default:
                // Generic dungeon - mixed themes
                return new ThemeConfiguration(ThemeCategory.STONE)
                    .addSecondaryTheme(ThemeCategory.TIME)
                    .setIntensity(5);
        }
    }
    
    /**
     * Get available preset theme names
     */
    public static List<String> getAvailablePresets() {
        return Arrays.asList(
            "tomb", "crypt",
            "volcano", "forge",
            "tower", "spire",
            "temple", "dark_temple",
            "sanctuary", "shrine",
            "ruins", "ancient_ruins",
            "mine", "quarry",
            "hideout", "lair",
            "warren", "burrow",
            "fortress", "stronghold",
            "caves", "cavern",
            "laboratory", "workshop",
            "frozen_vault", "ice_cave",
            "jungle_temple", "overgrown_ruins",
            "chaos_realm", "twisted_halls",
            "perfect_sanctuary", "ordered_halls",
            "shadow_realm", "void",
            "radiant_citadel", "light_temple",
            "cursed_halls", "forbidden_zone",
            "market", "bazaar",
            "barracks", "military_camp",
            "crystal_cave", "geode",
            "charnel_house", "ossuary",
            "living_dungeon", "flesh_halls",
            "generic_dungeon"
        );
    }
    
    // Getters for individual generators if needed
    public ItemThemeGenerator getItemGenerator() {
        return itemGenerator;
    }
    
    public NPCThemeGenerator getNPCGenerator() {
        return npcGenerator;
    }
    
    public QuestThemeGenerator getQuestGenerator() {
        return questGenerator;
    }
    
    /**
     * Simple data class for themed items
     */
    public static class ThemedItem {
        private final String name;
        private final ItemArchetype archetype;
        private final ItemArchetype.PowerLevel powerLevel;
        private final Map<String, String> properties;
        
        public ThemedItem(String name, ItemArchetype archetype, 
                         ItemArchetype.PowerLevel powerLevel, 
                         Map<String, String> properties) {
            this.name = name;
            this.archetype = archetype;
            this.powerLevel = powerLevel;
            this.properties = properties;
        }
        
        public String getName() { return name; }
        public ItemArchetype getArchetype() { return archetype; }
        public ItemArchetype.PowerLevel getPowerLevel() { return powerLevel; }
        public Map<String, String> getProperties() { return properties; }
        
        @Override
        public String toString() {
            return name + " (" + archetype.getCategory() + ", " + powerLevel + ")";
        }
    }
}
