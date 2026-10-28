package ai.elthoria.grid.theme;

import java.util.*;

/**
 * Represents a dungeon theme with associated creatures, items, and environmental elements.
 */
public class DungeonTheme {
    
    private final String name;
    private final String description;
    private final Map<String, List<String>> entityTypes;
    private final Map<String, List<String>> trapTypes;
    private final Map<String, List<String>> puzzleTypes;
    private final Map<String, List<String>> treasureTypes;
    private final Map<String, List<String>> obstacleTypes;
    private final Map<String, String> environmentalEffects;
    private final Map<String, Object> properties;
    
    public DungeonTheme(String name, String description) {
        this.name = name;
        this.description = description;
        this.entityTypes = new HashMap<>();
        this.trapTypes = new HashMap<>();
        this.puzzleTypes = new HashMap<>();
        this.treasureTypes = new HashMap<>();
        this.obstacleTypes = new HashMap<>();
        this.environmentalEffects = new HashMap<>();
        this.properties = new HashMap<>();
        
        initializeDefaultTypes();
    }
    
    /**
     * Initialize with empty type lists
     */
    private void initializeDefaultTypes() {
        entityTypes.put("common", new ArrayList<>());
        entityTypes.put("uncommon", new ArrayList<>());
        entityTypes.put("rare", new ArrayList<>());
        entityTypes.put("boss", new ArrayList<>());
        
        trapTypes.put("mechanical", new ArrayList<>());
        trapTypes.put("magical", new ArrayList<>());
        trapTypes.put("environmental", new ArrayList<>());
        
        puzzleTypes.put("physical", new ArrayList<>());
        puzzleTypes.put("mental", new ArrayList<>());
        puzzleTypes.put("magical", new ArrayList<>());
        
        treasureTypes.put("common", new ArrayList<>());
        treasureTypes.put("valuable", new ArrayList<>());
        treasureTypes.put("magical", new ArrayList<>());
        treasureTypes.put("artifact", new ArrayList<>());
        
        obstacleTypes.put("furniture", new ArrayList<>());
        obstacleTypes.put("debris", new ArrayList<>());
        obstacleTypes.put("natural", new ArrayList<>());
    }
    
    /**
     * Creates standard dungeon themes
     */
    public static class StandardThemes {
        
        public static DungeonTheme createClassicDungeon() {
            DungeonTheme theme = new DungeonTheme("Classic Dungeon", 
                "A traditional stone dungeon with monsters and treasures");
            
            // Entities
            theme.addEntityTypes("common", Arrays.asList(
                "goblin", "skeleton", "giant_rat", "giant_spider"
            ));
            theme.addEntityTypes("uncommon", Arrays.asList(
                "hobgoblin", "zombie", "ghoul", "dire_wolf"
            ));
            theme.addEntityTypes("rare", Arrays.asList(
                "ogre", "wight", "minotaur", "troll"
            ));
            theme.addEntityTypes("boss", Arrays.asList(
                "dragon", "lich", "demon", "beholder"
            ));
            
            // Traps
            theme.addTrapTypes("mechanical", Arrays.asList(
                "spike_pit", "arrow_trap", "falling_block", "blade_trap"
            ));
            theme.addTrapTypes("magical", Arrays.asList(
                "fire_glyph", "frost_trap", "teleport_trap"
            ));
            
            // Environment
            theme.setEnvironmentalEffect("lighting", "torchlit");
            theme.setEnvironmentalEffect("atmosphere", "damp_musty");
            
            return theme;
        }
        
        public static DungeonTheme createUndeadCrypt() {
            DungeonTheme theme = new DungeonTheme("Undead Crypt",
                "An ancient burial ground filled with restless dead");
            
            // Entities
            theme.addEntityTypes("common", Arrays.asList(
                "skeleton", "zombie", "ghost", "skeletal_warrior"
            ));
            theme.addEntityTypes("uncommon", Arrays.asList(
                "ghoul", "wight", "wraith", "mummy"
            ));
            theme.addEntityTypes("rare", Arrays.asList(
                "vampire_spawn", "bone_golem", "death_knight"
            ));
            theme.addEntityTypes("boss", Arrays.asList(
                "lich", "vampire_lord", "dracolich", "death_tyrant"
            ));
            
            // Traps
            theme.addTrapTypes("magical", Arrays.asList(
                "necrotic_blast", "life_drain", "curse_trap"
            ));
            theme.addTrapTypes("environmental", Arrays.asList(
                "collapsing_tomb", "poison_gas", "unholy_ground"
            ));
            
            // Obstacles
            theme.addObstacleTypes("furniture", Arrays.asList(
                "sarcophagus", "coffin", "tomb_lid", "bone_pile"
            ));
            
            theme.setEnvironmentalEffect("lighting", "eerie_glow");
            theme.setEnvironmentalEffect("atmosphere", "deathly_cold");
            theme.setEnvironmentalEffect("special", "turn_resistance");
            
            return theme;
        }
        
        public static DungeonTheme createElementalTemple() {
            DungeonTheme theme = new DungeonTheme("Elemental Temple",
                "A sacred site where elemental forces converge");
            
            // Entities
            theme.addEntityTypes("common", Arrays.asList(
                "fire_mephit", "water_mephit", "earth_mephit", "air_mephit"
            ));
            theme.addEntityTypes("uncommon", Arrays.asList(
                "fire_elemental", "water_elemental", "earth_elemental", "air_elemental"
            ));
            theme.addEntityTypes("rare", Arrays.asList(
                "salamander", "water_weird", "xorn", "invisible_stalker"
            ));
            theme.addEntityTypes("boss", Arrays.asList(
                "elemental_lord", "phoenix", "kraken", "elder_elemental"
            ));
            
            // Puzzles
            theme.addPuzzleTypes("magical", Arrays.asList(
                "elemental_balance", "crystal_alignment", "runic_sequence"
            ));
            
            // Environmental hazards as traps
            theme.addTrapTypes("environmental", Arrays.asList(
                "lava_flow", "flash_flood", "earthquake", "wind_tunnel"
            ));
            
            theme.setEnvironmentalEffect("lighting", "elemental_glow");
            theme.setEnvironmentalEffect("special", "elemental_affinity");
            
            return theme;
        }
        
        public static DungeonTheme createDragonLair() {
            DungeonTheme theme = new DungeonTheme("Dragon's Lair",
                "The domain of a mighty dragon and its minions");
            
            // Entities
            theme.addEntityTypes("common", Arrays.asList(
                "kobold", "kobold_sorcerer", "drake", "dragon_cultist"
            ));
            theme.addEntityTypes("uncommon", Arrays.asList(
                "dragonborn_warrior", "wyvern", "dragon_wyrmling"
            ));
            theme.addEntityTypes("rare", Arrays.asList(
                "young_dragon", "dragon_priest", "half_dragon"
            ));
            theme.addEntityTypes("boss", Arrays.asList(
                "ancient_dragon", "dragon_lich", "aspect_of_tiamat"
            ));
            
            // Treasures
            theme.addTreasureTypes("common", Arrays.asList(
                "gold_coins", "silver_goblet", "jeweled_dagger"
            ));
            theme.addTreasureTypes("valuable", Arrays.asList(
                "dragon_scale", "enchanted_gem", "ancient_tome"
            ));
            theme.addTreasureTypes("artifact", Arrays.asList(
                "dragonslayer_sword", "orb_of_dragonkind", "dragon_crown"
            ));
            
            theme.setEnvironmentalEffect("atmosphere", "sulfurous_heat");
            theme.setEnvironmentalEffect("special", "dragon_fear_aura");
            
            return theme;
        }
        
        public static DungeonTheme createAbandonedMine() {
            DungeonTheme theme = new DungeonTheme("Abandoned Mine",
                "A forsaken mining complex with collapsed tunnels and strange creatures");
            
            // Entities
            theme.addEntityTypes("common", Arrays.asList(
                "giant_bat", "cave_spider", "rust_monster", "darkmantle"
            ));
            theme.addEntityTypes("uncommon", Arrays.asList(
                "umber_hulk", "hook_horror", "cave_fisher", "roper"
            ));
            theme.addEntityTypes("rare", Arrays.asList(
                "purple_worm", "behir", "bulette", "aboleth"
            ));
            
            // Environmental hazards
            theme.addTrapTypes("environmental", Arrays.asList(
                "cave_in", "gas_pocket", "unstable_floor", "flooding"
            ));
            
            // Obstacles
            theme.addObstacleTypes("debris", Arrays.asList(
                "rubble_pile", "mine_cart", "support_beam", "ore_deposit"
            ));
            
            theme.setEnvironmentalEffect("lighting", "pitch_black");
            theme.setEnvironmentalEffect("atmosphere", "dusty_stale");
            
            return theme;
        }
    }
    
    // Accessor methods
    
    public String getName() {
        return name;
    }
    
    public String getDescription() {
        return description;
    }
    
    public List<String> getEntityTypes(String rarity) {
        return new ArrayList<>(entityTypes.getOrDefault(rarity, Collections.emptyList()));
    }
    
    public void addEntityTypes(String rarity, List<String> types) {
        entityTypes.computeIfAbsent(rarity, k -> new ArrayList<>()).addAll(types);
    }
    
    public List<String> getTrapTypes(String category) {
        return new ArrayList<>(trapTypes.getOrDefault(category, Collections.emptyList()));
    }
    
    public void addTrapTypes(String category, List<String> types) {
        trapTypes.computeIfAbsent(category, k -> new ArrayList<>()).addAll(types);
    }
    
    public List<String> getPuzzleTypes(String category) {
        return new ArrayList<>(puzzleTypes.getOrDefault(category, Collections.emptyList()));
    }
    
    public void addPuzzleTypes(String category, List<String> types) {
        puzzleTypes.computeIfAbsent(category, k -> new ArrayList<>()).addAll(types);
    }
    
    public List<String> getTreasureTypes(String rarity) {
        return new ArrayList<>(treasureTypes.getOrDefault(rarity, Collections.emptyList()));
    }
    
    public void addTreasureTypes(String rarity, List<String> types) {
        treasureTypes.computeIfAbsent(rarity, k -> new ArrayList<>()).addAll(types);
    }
    
    public List<String> getObstacleTypes(String category) {
        return new ArrayList<>(obstacleTypes.getOrDefault(category, Collections.emptyList()));
    }
    
    public void addObstacleTypes(String category, List<String> types) {
        obstacleTypes.computeIfAbsent(category, k -> new ArrayList<>()).addAll(types);
    }
    
    public String getEnvironmentalEffect(String effect) {
        return environmentalEffects.get(effect);
    }
    
    public void setEnvironmentalEffect(String effect, String value) {
        environmentalEffects.put(effect, value);
    }
    
    public Map<String, String> getAllEnvironmentalEffects() {
        return new HashMap<>(environmentalEffects);
    }
    
    public Object getProperty(String key) {
        return properties.get(key);
    }
    
    public void setProperty(String key, Object value) {
        properties.put(key, value);
    }
    
    /**
     * Gets a random entity type based on rarity weights
     */
    public String getRandomEntityType(Random random) {
        // Weight: 50% common, 30% uncommon, 15% rare, 5% boss
        double roll = random.nextDouble();
        String rarity;
        if (roll < 0.5) {
            rarity = "common";
        } else if (roll < 0.8) {
            rarity = "uncommon";
        } else if (roll < 0.95) {
            rarity = "rare";
        } else {
            rarity = "boss";
        }
        
        List<String> types = getEntityTypes(rarity);
        if (types.isEmpty()) {
            // Fallback to common if rarity not available
            types = getEntityTypes("common");
        }
        
        return types.isEmpty() ? "generic_monster" : types.get(random.nextInt(types.size()));
    }
    
    /**
     * Gets appropriate entity types for a given difficulty
     */
    public List<String> getEntityTypesForDifficulty(double challengeRating) {
        List<String> appropriate = new ArrayList<>();
        
        if (challengeRating < 3) {
            appropriate.addAll(getEntityTypes("common"));
        } else if (challengeRating < 8) {
            appropriate.addAll(getEntityTypes("common"));
            appropriate.addAll(getEntityTypes("uncommon"));
        } else if (challengeRating < 15) {
            appropriate.addAll(getEntityTypes("uncommon"));
            appropriate.addAll(getEntityTypes("rare"));
        } else {
            appropriate.addAll(getEntityTypes("rare"));
            appropriate.addAll(getEntityTypes("boss"));
        }
        
        return appropriate;
    }
}
