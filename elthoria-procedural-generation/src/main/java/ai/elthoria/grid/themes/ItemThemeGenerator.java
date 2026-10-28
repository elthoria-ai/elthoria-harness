package ai.elthoria.grid.themes;

import java.util.*;

/**
 * Generates themed items by combining archetypes with themes
 */
public class ItemThemeGenerator {
    private Random random;
    
    // Theme-specific prefixes
    private static final Map<ThemeCategory, List<String>> THEME_PREFIXES = new HashMap<>();
    
    // Theme-specific suffixes
    private static final Map<ThemeCategory, List<String>> THEME_SUFFIXES = new HashMap<>();
    
    // Theme-specific materials
    private static final Map<ThemeCategory, List<String>> THEME_MATERIALS = new HashMap<>();
    
    // Theme-specific adjectives
    private static final Map<ThemeCategory, List<String>> THEME_ADJECTIVES = new HashMap<>();
    
    static {
        initializeThemeData();
    }
    
    public ItemThemeGenerator(Random random) {
        this.random = random;
    }
    
    /**
     * Generate a themed item name
     */
    public String generateItemName(ItemArchetype archetype, ThemeConfiguration themeConfig, 
                                    ItemArchetype.PowerLevel powerLevel) {
        // Select theme to apply based on weights
        ThemeCategory selectedTheme = selectThemeForItem(themeConfig);
        
        StringBuilder name = new StringBuilder();
        
        // For powerful items, add more descriptors
        boolean useMaterial = powerLevel.getTier() >= 1;
        boolean usePrefix = powerLevel.getTier() >= 2;
        boolean useSuffix = powerLevel.getTier() >= 1;
        boolean useAdjective = powerLevel.getTier() >= 0 && random.nextBoolean();
        
        // Add adjective
        if (useAdjective && THEME_ADJECTIVES.containsKey(selectedTheme)) {
            name.append(selectRandom(THEME_ADJECTIVES.get(selectedTheme))).append(" ");
        }
        
        // Add material
        if (useMaterial && THEME_MATERIALS.containsKey(selectedTheme)) {
            name.append(selectRandom(THEME_MATERIALS.get(selectedTheme))).append(" ");
        }
        
        // Add prefix
        if (usePrefix && THEME_PREFIXES.containsKey(selectedTheme)) {
            name.append(selectRandom(THEME_PREFIXES.get(selectedTheme)));
        }
        
        // Add base name
        name.append(archetype.getBaseName());
        
        // Add suffix
        if (useSuffix && THEME_SUFFIXES.containsKey(selectedTheme)) {
            name.append(" ").append(selectRandom(THEME_SUFFIXES.get(selectedTheme)));
        }
        
        return name.toString().trim();
    }
    
    /**
     * Generate item properties based on theme
     */
    public Map<String, String> generateItemProperties(ItemArchetype archetype, 
                                                       ThemeConfiguration themeConfig,
                                                       ItemArchetype.PowerLevel powerLevel) {
        Map<String, String> properties = new HashMap<>();
        ThemeCategory selectedTheme = selectThemeForItem(themeConfig);
        
        properties.put("archetype", archetype.name());
        properties.put("category", archetype.getCategory().name());
        properties.put("power_level", powerLevel.name());
        properties.put("theme", selectedTheme.name());
        
        // Add theme-specific properties
        switch (selectedTheme) {
            case FIRE:
                properties.put("damage_type", "fire");
                if (powerLevel.getTier() >= 2) properties.put("effect", "burning");
                break;
            case ICE:
                properties.put("damage_type", "cold");
                if (powerLevel.getTier() >= 2) properties.put("effect", "freezing");
                break;
            case LIGHTNING:
                properties.put("damage_type", "lightning");
                if (powerLevel.getTier() >= 2) properties.put("effect", "shocking");
                break;
            case POISON:
                properties.put("damage_type", "poison");
                if (powerLevel.getTier() >= 2) properties.put("effect", "poisoning");
                break;
            case DARKNESS:
                properties.put("damage_type", "shadow");
                if (powerLevel.getTier() >= 2) properties.put("effect", "blinding");
                break;
            case LIGHT:
                properties.put("damage_type", "radiant");
                if (powerLevel.getTier() >= 2) properties.put("effect", "illuminating");
                break;
            case DEATH:
                properties.put("damage_type", "necrotic");
                if (powerLevel.getTier() >= 2) properties.put("effect", "life_drain");
                break;
            case LIFE:
                properties.put("damage_type", "healing");
                if (powerLevel.getTier() >= 2) properties.put("effect", "regeneration");
                break;
            case ARCANE:
                properties.put("damage_type", "arcane");
                if (powerLevel.getTier() >= 2) properties.put("effect", "spell_storing");
                break;
            case DIVINE:
                properties.put("damage_type", "holy");
                if (powerLevel.getTier() >= 2) properties.put("effect", "blessing");
                break;
            case FORBIDDEN:
                properties.put("damage_type", "cursed");
                if (powerLevel.getTier() >= 2) properties.put("effect", "corruption");
                break;
            case CHAOS:
                properties.put("damage_type", "random");
                if (powerLevel.getTier() >= 2) properties.put("effect", "unpredictable");
                break;
        }
        
        return properties;
    }
    
    /**
     * Select which theme to apply to this item
     */
    private ThemeCategory selectThemeForItem(ThemeConfiguration themeConfig) {
        double roll = random.nextDouble();
        double cumulative = 0.0;
        
        // Check primary theme first
        cumulative += themeConfig.getThemeWeight(themeConfig.getPrimaryTheme());
        if (roll < cumulative) {
            return themeConfig.getPrimaryTheme();
        }
        
        // Check secondary themes
        for (ThemeCategory theme : themeConfig.getSecondaryThemes()) {
            cumulative += themeConfig.getThemeWeight(theme);
            if (roll < cumulative) {
                return theme;
            }
        }
        
        // Fallback to primary
        return themeConfig.getPrimaryTheme();
    }
    
    private String selectRandom(List<String> list) {
        if (list.isEmpty()) return "";
        return list.get(random.nextInt(list.size()));
    }
    
    private static void initializeThemeData() {
        // FIRE theme
        THEME_PREFIXES.put(ThemeCategory.FIRE, Arrays.asList(
            "Flame", "Inferno", "Ember", "Pyre", "Blaze"
        ));
        THEME_SUFFIXES.put(ThemeCategory.FIRE, Arrays.asList(
            "of Fire", "of Flames", "of Burning", "of Heat", "of Ashes"
        ));
        THEME_MATERIALS.put(ThemeCategory.FIRE, Arrays.asList(
            "Molten", "Burning", "Charred", "Smoldering"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.FIRE, Arrays.asList(
            "Scorching", "Blazing", "Searing", "Hot", "Incandescent"
        ));
        
        // WATER theme
        THEME_PREFIXES.put(ThemeCategory.WATER, Arrays.asList(
            "Tide", "Wave", "Flow", "Aqua", "Deluge"
        ));
        THEME_SUFFIXES.put(ThemeCategory.WATER, Arrays.asList(
            "of Water", "of Waves", "of the Depths", "of Flow", "of Tides"
        ));
        THEME_MATERIALS.put(ThemeCategory.WATER, Arrays.asList(
            "Flowing", "Liquid", "Wet", "Fluid"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.WATER, Arrays.asList(
            "Flowing", "Rippling", "Deep", "Drowning", "Aquatic"
        ));
        
        // ICE theme
        THEME_PREFIXES.put(ThemeCategory.ICE, Arrays.asList(
            "Frost", "Ice", "Glacier", "Freeze", "Chill"
        ));
        THEME_SUFFIXES.put(ThemeCategory.ICE, Arrays.asList(
            "of Ice", "of Frost", "of Cold", "of Winter", "of Freezing"
        ));
        THEME_MATERIALS.put(ThemeCategory.ICE, Arrays.asList(
            "Frozen", "Icy", "Glacial", "Crystalline"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.ICE, Arrays.asList(
            "Chilling", "Freezing", "Cold", "Bitter", "Frigid"
        ));
        
        // LIGHTNING theme
        THEME_PREFIXES.put(ThemeCategory.LIGHTNING, Arrays.asList(
            "Thunder", "Storm", "Bolt", "Shock", "Spark"
        ));
        THEME_SUFFIXES.put(ThemeCategory.LIGHTNING, Arrays.asList(
            "of Lightning", "of Thunder", "of Storms", "of Shocks", "of Sparks"
        ));
        THEME_MATERIALS.put(ThemeCategory.LIGHTNING, Arrays.asList(
            "Charged", "Electric", "Crackling", "Stormy"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.LIGHTNING, Arrays.asList(
            "Shocking", "Crackling", "Electric", "Stormy", "Charged"
        ));
        
        // DARKNESS theme
        THEME_PREFIXES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Shadow", "Dark", "Night", "Void", "Eclipse"
        ));
        THEME_SUFFIXES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "of Shadows", "of Darkness", "of Night", "of the Void", "of Obscurity"
        ));
        THEME_MATERIALS.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Shadowy", "Dark", "Black", "Obsidian"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.DARKNESS, Arrays.asList(
            "Silent", "Hidden", "Veiled", "Dim", "Obscured"
        ));
        
        // LIGHT theme
        THEME_PREFIXES.put(ThemeCategory.LIGHT, Arrays.asList(
            "Bright", "Radiant", "Shining", "Luminous", "Gleaming"
        ));
        THEME_SUFFIXES.put(ThemeCategory.LIGHT, Arrays.asList(
            "of Light", "of Radiance", "of Brilliance", "of Dawn", "of Clarity"
        ));
        THEME_MATERIALS.put(ThemeCategory.LIGHT, Arrays.asList(
            "Radiant", "Luminous", "Brilliant", "Golden"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.LIGHT, Arrays.asList(
            "Shining", "Glowing", "Bright", "Clear", "Illuminated"
        ));
        
        // DEATH theme
        THEME_PREFIXES.put(ThemeCategory.DEATH, Arrays.asList(
            "Death", "Grave", "Tomb", "Mortal", "Final"
        ));
        THEME_SUFFIXES.put(ThemeCategory.DEATH, Arrays.asList(
            "of Death", "of Endings", "of Mortality", "of the Grave", "of Finality"
        ));
        THEME_MATERIALS.put(ThemeCategory.DEATH, Arrays.asList(
            "Bone", "Skeletal", "Pale", "Lifeless"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.DEATH, Arrays.asList(
            "Withered", "Hollow", "Pale", "Cold", "Silent"
        ));
        
        // LIFE theme
        THEME_PREFIXES.put(ThemeCategory.LIFE, Arrays.asList(
            "Living", "Vital", "Growth", "Bloom", "Verdant"
        ));
        THEME_SUFFIXES.put(ThemeCategory.LIFE, Arrays.asList(
            "of Life", "of Growth", "of Vitality", "of Nature", "of Renewal"
        ));
        THEME_MATERIALS.put(ThemeCategory.LIFE, Arrays.asList(
            "Living", "Organic", "Verdant", "Growing"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.LIFE, Arrays.asList(
            "Vibrant", "Growing", "Lush", "Fertile", "Thriving"
        ));
        
        // STONE theme
        THEME_PREFIXES.put(ThemeCategory.STONE, Arrays.asList(
            "Stone", "Rock", "Granite", "Boulder", "Mountain"
        ));
        THEME_SUFFIXES.put(ThemeCategory.STONE, Arrays.asList(
            "of Stone", "of Rock", "of Earth", "of Mountains", "of Foundation"
        ));
        THEME_MATERIALS.put(ThemeCategory.STONE, Arrays.asList(
            "Stone", "Rocky", "Granite", "Marble"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.STONE, Arrays.asList(
            "Solid", "Heavy", "Carved", "Rough", "Hewn"
        ));
        
        // METAL theme
        THEME_PREFIXES.put(ThemeCategory.METAL, Arrays.asList(
            "Iron", "Steel", "Bronze", "Forge", "Alloy"
        ));
        THEME_SUFFIXES.put(ThemeCategory.METAL, Arrays.asList(
            "of Metal", "of Iron", "of Steel", "of the Forge", "of Craft"
        ));
        THEME_MATERIALS.put(ThemeCategory.METAL, Arrays.asList(
            "Iron", "Steel", "Bronze", "Forged"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.METAL, Arrays.asList(
            "Forged", "Tempered", "Strong", "Metallic", "Reinforced"
        ));
        
        // CRYSTAL theme
        THEME_PREFIXES.put(ThemeCategory.CRYSTAL, Arrays.asList(
            "Crystal", "Prism", "Facet", "Shard", "Gem"
        ));
        THEME_SUFFIXES.put(ThemeCategory.CRYSTAL, Arrays.asList(
            "of Crystal", "of Facets", "of Refraction", "of Gems", "of Clarity"
        ));
        THEME_MATERIALS.put(ThemeCategory.CRYSTAL, Arrays.asList(
            "Crystalline", "Prismatic", "Faceted", "Clear"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.CRYSTAL, Arrays.asList(
            "Refractive", "Sharp", "Clear", "Geometric", "Brilliant"
        ));
        
        // ARCANE theme
        THEME_PREFIXES.put(ThemeCategory.ARCANE, Arrays.asList(
            "Arcane", "Mystic", "Enchanted", "Spell", "Magic"
        ));
        THEME_SUFFIXES.put(ThemeCategory.ARCANE, Arrays.asList(
            "of Magic", "of Mystery", "of Power", "of Energy", "of Wonder"
        ));
        THEME_MATERIALS.put(ThemeCategory.ARCANE, Arrays.asList(
            "Enchanted", "Mystical", "Magical", "Ethereal"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.ARCANE, Arrays.asList(
            "Glowing", "Humming", "Pulsing", "Shimmering", "Energized"
        ));
        
        // DIVINE theme
        THEME_PREFIXES.put(ThemeCategory.DIVINE, Arrays.asList(
            "Holy", "Sacred", "Blessed", "Divine", "Consecrated"
        ));
        THEME_SUFFIXES.put(ThemeCategory.DIVINE, Arrays.asList(
            "of Divinity", "of the Sacred", "of Blessing", "of Faith", "of Purity"
        ));
        THEME_MATERIALS.put(ThemeCategory.DIVINE, Arrays.asList(
            "Blessed", "Holy", "Sacred", "Consecrated"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.DIVINE, Arrays.asList(
            "Holy", "Sacred", "Blessed", "Pure", "Sanctified"
        ));
        
        // TIME theme
        THEME_PREFIXES.put(ThemeCategory.TIME, Arrays.asList(
            "Ancient", "Timeless", "Eternal", "Aged", "Temporal"
        ));
        THEME_SUFFIXES.put(ThemeCategory.TIME, Arrays.asList(
            "of Ages", "of Time", "of Eternity", "of History", "of Eons"
        ));
        THEME_MATERIALS.put(ThemeCategory.TIME, Arrays.asList(
            "Ancient", "Weathered", "Aged", "Timeworn"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.TIME, Arrays.asList(
            "Old", "Aged", "Weathered", "Eternal", "Venerable"
        ));
        
        // ORDER theme
        THEME_PREFIXES.put(ThemeCategory.ORDER, Arrays.asList(
            "Ordered", "Perfect", "Precise", "Balanced", "Lawful"
        ));
        THEME_SUFFIXES.put(ThemeCategory.ORDER, Arrays.asList(
            "of Order", "of Law", "of Balance", "of Structure", "of Perfection"
        ));
        THEME_MATERIALS.put(ThemeCategory.ORDER, Arrays.asList(
            "Precise", "Perfect", "Symmetrical", "Aligned"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.ORDER, Arrays.asList(
            "Precise", "Perfect", "Balanced", "Orderly", "Measured"
        ));
        
        // CHAOS theme
        THEME_PREFIXES.put(ThemeCategory.CHAOS, Arrays.asList(
            "Chaos", "Wild", "Random", "Twisted", "Warped"
        ));
        THEME_SUFFIXES.put(ThemeCategory.CHAOS, Arrays.asList(
            "of Chaos", "of Madness", "of Disorder", "of Entropy", "of Change"
        ));
        THEME_MATERIALS.put(ThemeCategory.CHAOS, Arrays.asList(
            "Chaotic", "Twisted", "Warped", "Unstable"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.CHAOS, Arrays.asList(
            "Wild", "Unpredictable", "Twisted", "Erratic", "Volatile"
        ));
        
        // DREAD theme
        THEME_PREFIXES.put(ThemeCategory.DREAD, Arrays.asList(
            "Dread", "Ominous", "Dire", "Grim", "Foreboding"
        ));
        THEME_SUFFIXES.put(ThemeCategory.DREAD, Arrays.asList(
            "of Dread", "of Fear", "of Terror", "of Doom", "of Menace"
        ));
        THEME_MATERIALS.put(ThemeCategory.DREAD, Arrays.asList(
            "Ominous", "Dark", "Threatening", "Foreboding"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.DREAD, Arrays.asList(
            "Fearsome", "Ominous", "Grim", "Dire", "Menacing"
        ));
        
        // RUINED theme
        THEME_PREFIXES.put(ThemeCategory.RUINED, Arrays.asList(
            "Broken", "Shattered", "Crumbled", "Ruined", "Destroyed"
        ));
        THEME_SUFFIXES.put(ThemeCategory.RUINED, Arrays.asList(
            "of Ruin", "of Decay", "of Destruction", "of the Fallen", "of Collapse"
        ));
        THEME_MATERIALS.put(ThemeCategory.RUINED, Arrays.asList(
            "Broken", "Cracked", "Damaged", "Deteriorated"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.RUINED, Arrays.asList(
            "Broken", "Crumbling", "Decayed", "Damaged", "Ruined"
        ));
        
        // PRISTINE theme
        THEME_PREFIXES.put(ThemeCategory.PRISTINE, Arrays.asList(
            "Perfect", "Flawless", "Pure", "Immaculate", "Pristine"
        ));
        THEME_SUFFIXES.put(ThemeCategory.PRISTINE, Arrays.asList(
            "of Perfection", "of Purity", "of Flawlessness", "of Clarity", "of Beauty"
        ));
        THEME_MATERIALS.put(ThemeCategory.PRISTINE, Arrays.asList(
            "Flawless", "Perfect", "Pure", "Polished"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.PRISTINE, Arrays.asList(
            "Perfect", "Flawless", "Pure", "Clean", "Immaculate"
        ));
        
        // FORBIDDEN theme
        THEME_PREFIXES.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "Forbidden", "Cursed", "Profane", "Taboo", "Damned"
        ));
        THEME_SUFFIXES.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "of the Forbidden", "of Curses", "of Taboo", "of Damnation", "of Corruption"
        ));
        THEME_MATERIALS.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "Cursed", "Profane", "Corrupted", "Tainted"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.FORBIDDEN, Arrays.asList(
            "Cursed", "Forbidden", "Profane", "Corrupted", "Dangerous"
        ));
        
        // MARTIAL theme
        THEME_PREFIXES.put(ThemeCategory.MARTIAL, Arrays.asList(
            "War", "Battle", "Combat", "Soldier", "Warrior"
        ));
        THEME_SUFFIXES.put(ThemeCategory.MARTIAL, Arrays.asList(
            "of War", "of Battle", "of Combat", "of Warriors", "of Strategy"
        ));
        THEME_MATERIALS.put(ThemeCategory.MARTIAL, Arrays.asList(
            "Military", "Battle-worn", "Tactical", "Strategic"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.MARTIAL, Arrays.asList(
            "Military", "Tactical", "Strategic", "Disciplined", "Armed"
        ));
        
        // SCHOLARLY theme
        THEME_PREFIXES.put(ThemeCategory.SCHOLARLY, Arrays.asList(
            "Scholar", "Tome", "Study", "Knowledge", "Wisdom"
        ));
        THEME_SUFFIXES.put(ThemeCategory.SCHOLARLY, Arrays.asList(
            "of Knowledge", "of Wisdom", "of Study", "of Learning", "of Insight"
        ));
        THEME_MATERIALS.put(ThemeCategory.SCHOLARLY, Arrays.asList(
            "Written", "Inscribed", "Studied", "Learned"
        ));
        THEME_ADJECTIVES.put(ThemeCategory.SCHOLARLY, Arrays.asList(
            "Learned", "Wise", "Studious", "Intellectual", "Inscribed"
        ));
    }
}
