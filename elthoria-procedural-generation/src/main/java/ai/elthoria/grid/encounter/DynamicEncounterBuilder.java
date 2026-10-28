package ai.elthoria.grid.encounter;

import ai.elthoria.grid.model.Entity;
import ai.elthoria.grid.theme.DungeonTheme;

import java.util.*;

/**
 * Builds dynamic encounters based on challenge rating, party composition, and dungeon theme.
 */
public class DynamicEncounterBuilder {
    
    private final Map<String, MonsterTemplate> monsterDatabase;
    private final Map<String, EncounterTemplate> encounterTemplates;
    private Random random;
    
    public DynamicEncounterBuilder() {
        this.monsterDatabase = new HashMap<>();
        this.encounterTemplates = new HashMap<>();
        this.random = new Random();
        initializeMonsterDatabase();
        initializeEncounterTemplates();
    }
    
    /**
     * Builds an encounter for the specified challenge rating
     */
    public Encounter buildEncounter(double targetCR, int partySize, DungeonTheme theme) {
        // Calculate XP budget
        int xpBudget = ChallengeRatingCalculator.calculateXPBudget(targetCR, partySize);
        
        // Get available monsters for theme
        List<MonsterTemplate> availableMonsters = getThemeMonsters(theme, targetCR);
        
        // Select encounter template
        EncounterTemplate template = selectEncounterTemplate(targetCR, theme);
        
        // Build encounter based on template
        return buildFromTemplate(template, xpBudget, availableMonsters, targetCR);
    }
    
    /**
     * Builds an encounter with specific constraints
     */
    public Encounter buildEncounter(EncounterConstraints constraints) {
        double targetCR = constraints.getTargetCR();
        int xpBudget = ChallengeRatingCalculator.calculateXPBudget(targetCR, constraints.getPartySize());
        
        // Filter monsters based on constraints
        List<MonsterTemplate> availableMonsters = filterMonsters(constraints);
        
        if (availableMonsters.isEmpty()) {
            throw new IllegalArgumentException("No monsters match the given constraints");
        }
        
        // Build encounter
        Encounter encounter = new Encounter();
        encounter.setTargetCR(targetCR);
        
        // Try different combinations to meet XP budget
        List<Entity> entities = selectMonstersForBudget(availableMonsters, xpBudget, constraints);
        encounter.setEntities(entities);
        
        // Calculate actual CR
        double actualCR = ChallengeRatingCalculator.calculateEncounterCR(entities, constraints.getPartySize());
        encounter.setActualCR(actualCR);
        encounter.setTotalXP(calculateTotalXP(entities));
        
        // Add environmental factors if specified
        if (constraints.getEnvironment() != null) {
            addEnvironmentalFactors(encounter, constraints.getEnvironment());
        }
        
        return encounter;
    }
    
    /**
     * Initialize monster database with templates
     */
    private void initializeMonsterDatabase() {
        // Low CR monsters (CR 0.125 - 1)
        addMonster("goblin", 0.25, 50, "small", "humanoid", Arrays.asList("pack_tactics", "nimble"));
        addMonster("skeleton", 0.25, 50, "medium", "undead", Arrays.asList("immune_poison", "vulnerable_bludgeoning"));
        addMonster("zombie", 0.25, 50, "medium", "undead", Arrays.asList("undead_fortitude", "slow"));
        addMonster("giant_rat", 0.125, 25, "small", "beast", Arrays.asList("pack_tactics", "keen_smell"));
        addMonster("kobold", 0.125, 25, "small", "humanoid", Arrays.asList("pack_tactics", "sunlight_sensitivity"));
        
        // Medium CR monsters (CR 2-5)
        addMonster("ogre", 2, 450, "large", "giant", Arrays.asList("brute", "powerful_build"));
        addMonster("owlbear", 3, 700, "large", "monstrosity", Arrays.asList("keen_sight_smell", "aggressive"));
        addMonster("wight", 3, 700, "medium", "undead", Arrays.asList("life_drain", "create_spawn"));
        addMonster("elemental", 5, 1800, "large", "elemental", Arrays.asList("elemental_nature", "damage_resistance"));
        
        // High CR monsters (CR 6-10)
        addMonster("troll", 5, 1800, "large", "giant", Arrays.asList("regeneration", "keen_smell"));
        addMonster("chimera", 6, 2300, "large", "monstrosity", Arrays.asList("three_heads", "breath_weapon"));
        addMonster("stone_golem", 10, 5900, "large", "construct", Arrays.asList("immutable_form", "magic_resistance"));
        
        // Boss monsters (CR 10+)
        addMonster("young_dragon", 8, 3900, "large", "dragon", Arrays.asList("breath_weapon", "flight", "frightful_presence"));
        addMonster("vampire", 13, 10000, "medium", "undead", Arrays.asList("shapechanger", "regeneration", "legendary_resistance"));
        addMonster("lich", 21, 33000, "medium", "undead", Arrays.asList("legendary_resistance", "turn_resistance", "spellcasting"));
    }
    
    /**
     * Initialize encounter templates
     */
    private void initializeEncounterTemplates() {
        // Single enemy templates
        encounterTemplates.put("solo_brute", new EncounterTemplate(
            "Solo Brute",
            EncounterType.SOLO,
            1.5, // CR multiplier
            Arrays.asList("brute", "powerful_build")
        ));
        
        // Pair templates
        encounterTemplates.put("deadly_duo", new EncounterTemplate(
            "Deadly Duo",
            EncounterType.PAIR,
            1.2,
            Arrays.asList("synergy", "tactical")
        ));
        
        // Group templates
        encounterTemplates.put("pack_hunters", new EncounterTemplate(
            "Pack Hunters",
            EncounterType.GROUP,
            0.8,
            Arrays.asList("pack_tactics", "swarm")
        ));
        
        encounterTemplates.put("mixed_forces", new EncounterTemplate(
            "Mixed Forces",
            EncounterType.MIXED,
            1.0,
            Arrays.asList("varied", "combined_arms")
        ));
        
        // Horde templates
        encounterTemplates.put("overwhelming_numbers", new EncounterTemplate(
            "Overwhelming Numbers",
            EncounterType.HORDE,
            0.6,
            Arrays.asList("numerous", "weak_individually")
        ));
    }
    
    /**
     * Add a monster to the database
     */
    private void addMonster(String name, double cr, int xp, String size, String type, List<String> traits) {
        MonsterTemplate monster = new MonsterTemplate(name, cr, xp);
        monster.setSize(size);
        monster.setType(type);
        monster.setTraits(new ArrayList<>(traits));
        monsterDatabase.put(name, monster);
    }
    
    /**
     * Get monsters appropriate for theme and CR
     */
    private List<MonsterTemplate> getThemeMonsters(DungeonTheme theme, double targetCR) {
        List<MonsterTemplate> appropriate = new ArrayList<>();
        
        // Get entity types from theme
        List<String> themeEntities = theme.getEntityTypesForDifficulty(targetCR);
        
        for (String entityName : themeEntities) {
            MonsterTemplate template = monsterDatabase.get(entityName);
            if (template != null && isAppropriateForCR(template, targetCR)) {
                appropriate.add(template);
            }
        }
        
        // If no theme-specific monsters, use generic ones
        if (appropriate.isEmpty()) {
            for (MonsterTemplate monster : monsterDatabase.values()) {
                if (isAppropriateForCR(monster, targetCR)) {
                    appropriate.add(monster);
                }
            }
        }
        
        return appropriate;
    }
    
    /**
     * Check if monster is appropriate for target CR
     */
    private boolean isAppropriateForCR(MonsterTemplate monster, double targetCR) {
        double monsterCR = monster.getChallengeRating();
        
        // Allow monsters within reasonable range
        if (targetCR < 1) {
            return monsterCR <= 1;
        } else if (targetCR < 5) {
            return monsterCR >= targetCR * 0.25 && monsterCR <= targetCR * 2;
        } else {
            return monsterCR >= targetCR * 0.5 && monsterCR <= targetCR * 1.5;
        }
    }
    
    /**
     * Select encounter template based on CR and theme
     */
    private EncounterTemplate selectEncounterTemplate(double targetCR, DungeonTheme theme) {
        List<EncounterTemplate> templates = new ArrayList<>(encounterTemplates.values());
        
        // Filter based on CR
        if (targetCR >= 10) {
            // High CR favors solo or pair
            templates.removeIf(t -> t.getType() == EncounterType.HORDE);
        } else if (targetCR <= 2) {
            // Low CR favors groups
            templates.removeIf(t -> t.getType() == EncounterType.SOLO);
        }
        
        // Random selection
        return templates.get(random.nextInt(templates.size()));
    }
    
    /**
     * Build encounter from template
     */
    private Encounter buildFromTemplate(EncounterTemplate template, int xpBudget, 
                                        List<MonsterTemplate> availableMonsters, double targetCR) {
        Encounter encounter = new Encounter();
        encounter.setTargetCR(targetCR);
        encounter.setTemplate(template.getName());
        
        List<Entity> entities = new ArrayList<>();
        int remainingBudget = xpBudget;
        
        switch (template.getType()) {
            case SOLO:
                // Single powerful enemy
                MonsterTemplate solo = selectStrongestWithinBudget(availableMonsters, remainingBudget);
                if (solo != null) {
                    entities.add(createEntity(solo, "boss"));
                }
                break;
                
            case PAIR:
                // Two complementary enemies
                for (int i = 0; i < 2 && remainingBudget > 0; i++) {
                    MonsterTemplate monster = selectMonsterForBudget(availableMonsters, remainingBudget / 2);
                    if (monster != null) {
                        entities.add(createEntity(monster, "elite"));
                        remainingBudget -= monster.getXpValue();
                    }
                }
                break;
                
            case GROUP:
                // 3-6 enemies
                int groupSize = 3 + random.nextInt(4);
                int budgetPerMonster = remainingBudget / groupSize;
                
                for (int i = 0; i < groupSize && remainingBudget > 0; i++) {
                    MonsterTemplate monster = selectMonsterForBudget(availableMonsters, budgetPerMonster);
                    if (monster != null) {
                        entities.add(createEntity(monster, "standard"));
                        remainingBudget -= monster.getXpValue();
                    }
                }
                break;
                
            case HORDE:
                // Many weak enemies
                MonsterTemplate weakest = selectWeakestMonster(availableMonsters);
                if (weakest != null) {
                    int count = Math.min(remainingBudget / weakest.getXpValue(), 20);
                    for (int i = 0; i < count; i++) {
                        entities.add(createEntity(weakest, "minion"));
                    }
                }
                break;
                
            case MIXED:
                // Leader + minions
                MonsterTemplate leader = selectMonsterForBudget(availableMonsters, remainingBudget / 2);
                if (leader != null) {
                    entities.add(createEntity(leader, "leader"));
                    remainingBudget -= leader.getXpValue();
                    
                    // Add minions
                    MonsterTemplate minion = selectWeakestMonster(availableMonsters);
                    if (minion != null) {
                        int minionCount = Math.min(remainingBudget / minion.getXpValue(), 6);
                        for (int i = 0; i < minionCount; i++) {
                            entities.add(createEntity(minion, "minion"));
                        }
                    }
                }
                break;
        }
        
        encounter.setEntities(entities);
        encounter.setTotalXP(calculateTotalXP(entities));
        encounter.setActualCR(ChallengeRatingCalculator.calculateEncounterCR(entities, 4)); // Assume 4-person party
        
        return encounter;
    }
    
    /**
     * Select monsters to fit XP budget
     */
    private List<Entity> selectMonstersForBudget(List<MonsterTemplate> available, int xpBudget, 
                                                  EncounterConstraints constraints) {
        List<Entity> selected = new ArrayList<>();
        int remainingBudget = xpBudget;
        
        // Sort by XP value descending
        List<MonsterTemplate> sorted = new ArrayList<>(available);
        sorted.sort((a, b) -> Integer.compare(b.getXpValue(), a.getXpValue()));
        
        // Greedy selection
        for (MonsterTemplate monster : sorted) {
            if (monster.getXpValue() <= remainingBudget) {
                // Check constraints
                if (constraints.getMaxCreatures() > 0 && selected.size() >= constraints.getMaxCreatures()) {
                    break;
                }
                
                Entity entity = createEntity(monster, "standard");
                selected.add(entity);
                remainingBudget -= monster.getXpValue();
                
                // Add more of the same if it fits
                while (monster.getXpValue() <= remainingBudget && 
                       (constraints.getMaxCreatures() == 0 || selected.size() < constraints.getMaxCreatures())) {
                    selected.add(createEntity(monster, "standard"));
                    remainingBudget -= monster.getXpValue();
                }
            }
        }
        
        return selected;
    }
    
    /**
     * Create entity from monster template
     */
    private Entity createEntity(MonsterTemplate template, String role) {
        String id = template.getName() + "_" + UUID.randomUUID().toString().substring(0, 8);
        Entity entity = new Entity(id, template.getName(), template.getName());
        
        // Set properties
        entity.addProperty("challenge_rating", String.valueOf(template.getChallengeRating()));
        entity.addProperty("xp_value", String.valueOf(template.getXpValue()));
        entity.addProperty("size", template.getSize());
        entity.addProperty("type", template.getType());
        entity.addProperty("role", role);
        
        // Add traits
        for (String trait : template.getTraits()) {
            entity.addProperty("trait_" + trait, "true");
        }
        
        return entity;
    }
    
    /**
     * Filter monsters based on constraints
     */
    private List<MonsterTemplate> filterMonsters(EncounterConstraints constraints) {
        List<MonsterTemplate> filtered = new ArrayList<>();
        
        for (MonsterTemplate monster : monsterDatabase.values()) {
            boolean matches = true;
            
            // Check CR range
            if (constraints.getMinCR() > 0 && monster.getChallengeRating() < constraints.getMinCR()) {
                matches = false;
            }
            if (constraints.getMaxCR() > 0 && monster.getChallengeRating() > constraints.getMaxCR()) {
                matches = false;
            }
            
            // Check allowed types
            if (!constraints.getAllowedTypes().isEmpty() && 
                !constraints.getAllowedTypes().contains(monster.getType())) {
                matches = false;
            }
            
            // Check excluded types
            if (constraints.getExcludedTypes().contains(monster.getType())) {
                matches = false;
            }
            
            // Check tags
            if (!constraints.getRequiredTags().isEmpty()) {
                boolean hasAllTags = constraints.getRequiredTags().stream()
                    .allMatch(tag -> monster.getTraits().contains(tag));
                if (!hasAllTags) {
                    matches = false;
                }
            }
            
            if (matches) {
                filtered.add(monster);
            }
        }
        
        return filtered;
    }
    
    /**
     * Select strongest monster within budget
     */
    private MonsterTemplate selectStrongestWithinBudget(List<MonsterTemplate> monsters, int xpBudget) {
        return monsters.stream()
            .filter(m -> m.getXpValue() <= xpBudget)
            .max(Comparator.comparing(MonsterTemplate::getXpValue))
            .orElse(null);
    }
    
    /**
     * Select monster for specific budget
     */
    private MonsterTemplate selectMonsterForBudget(List<MonsterTemplate> monsters, int targetXP) {
        // Find closest match
        MonsterTemplate closest = null;
        int closestDiff = Integer.MAX_VALUE;
        
        for (MonsterTemplate monster : monsters) {
            if (monster.getXpValue() <= targetXP) {
                int diff = targetXP - monster.getXpValue();
                if (diff < closestDiff) {
                    closestDiff = diff;
                    closest = monster;
                }
            }
        }
        
        return closest;
    }
    
    /**
     * Select weakest monster
     */
    private MonsterTemplate selectWeakestMonster(List<MonsterTemplate> monsters) {
        return monsters.stream()
            .min(Comparator.comparing(MonsterTemplate::getXpValue))
            .orElse(null);
    }
    
    /**
     * Calculate total XP for entities
     */
    private int calculateTotalXP(List<Entity> entities) {
        return entities.stream()
            .mapToInt(e -> {
                Object xp = e.getProperty("xp_value");
                if (xp instanceof String) {
                    return Integer.parseInt((String) xp);
                }
                return 0;
            })
            .sum();
    }
    
    /**
     * Add environmental factors to encounter
     */
    private void addEnvironmentalFactors(Encounter encounter, String environment) {
        switch (environment.toLowerCase()) {
            case "darkness":
                encounter.addEnvironmentalFactor("visibility", "heavily_obscured");
                encounter.addEnvironmentalFactor("advantage", "creatures_with_darkvision");
                break;
                
            case "water":
                encounter.addEnvironmentalFactor("movement", "difficult_terrain");
                encounter.addEnvironmentalFactor("combat", "underwater_rules");
                break;
                
            case "lava":
                encounter.addEnvironmentalFactor("hazard", "lava_damage");
                encounter.addEnvironmentalFactor("heat", "extreme_heat");
                break;
                
            case "ice":
                encounter.addEnvironmentalFactor("movement", "slippery");
                encounter.addEnvironmentalFactor("cold", "extreme_cold");
                break;
        }
    }
    
    // Inner classes
    
    /**
     * Monster template for building encounters
     */
    private static class MonsterTemplate {
        private final String name;
        private final double challengeRating;
        private final int xpValue;
        private String size;
        private String type;
        private List<String> traits;
        
        public MonsterTemplate(String name, double cr, int xp) {
            this.name = name;
            this.challengeRating = cr;
            this.xpValue = xp;
            this.traits = new ArrayList<>();
        }
        
        // Getters and setters
        public String getName() { return name; }
        public double getChallengeRating() { return challengeRating; }
        public int getXpValue() { return xpValue; }
        public String getSize() { return size; }
        public void setSize(String size) { this.size = size; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public List<String> getTraits() { return traits; }
        public void setTraits(List<String> traits) { this.traits = traits; }
    }
    
    /**
     * Encounter template
     */
    private static class EncounterTemplate {
        private final String name;
        private final EncounterType type;
        private final double crMultiplier;
        private final List<String> tags;
        
        public EncounterTemplate(String name, EncounterType type, double crMultiplier, List<String> tags) {
            this.name = name;
            this.type = type;
            this.crMultiplier = crMultiplier;
            this.tags = new ArrayList<>(tags);
        }
        
        public String getName() { return name; }
        public EncounterType getType() { return type; }
        public double getCrMultiplier() { return crMultiplier; }
        public List<String> getTags() { return tags; }
    }
    
    /**
     * Encounter types
     */
    private enum EncounterType {
        SOLO,
        PAIR,
        GROUP,
        HORDE,
        MIXED
    }
}
