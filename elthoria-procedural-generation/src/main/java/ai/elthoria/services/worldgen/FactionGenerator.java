package ai.elthoria.services.worldgen;

import lombok.Data;
import java.util.*;

/**
 * Generates factions with territories and relationships
 */
public class FactionGenerator {
    
    private final RegionGenerator regionGen;
    private final SettlementGenerator settlementGen;
    private final WorldGenerationConfig config;
    private final NameGenerator nameGen;
    private final Random random;
    
    private List<GeneratedFaction> factions = new ArrayList<>();
    
    public FactionGenerator(RegionGenerator regionGen, SettlementGenerator settlementGen,
                           WorldGenerationConfig config, NameGenerator nameGen) {
        this.regionGen = regionGen;
        this.settlementGen = settlementGen;
        this.config = config;
        this.nameGen = nameGen;
        this.random = new Random(config.getSeed() + 4);
    }
    
    /**
     * Generate factions and assign territories
     */
    public void generateFactions() {
        int numFactions = config.getMinFactions() +
                         random.nextInt(config.getMaxFactions() - config.getMinFactions() + 1);
        
        // Create factions
        for (int i = 0; i < numFactions; i++) {
            GeneratedFaction faction = new GeneratedFaction();
            faction.id = "faction_" + i;
            faction.name = nameGen.generateFactionName();
            faction.alignment = generateAlignment();
            faction.description = generateFactionDescription(faction);
            faction.influence = 3 + random.nextInt(5); // 3-7
            faction.goals = generateGoals();
            
            factions.add(faction);
        }
        
        // Assign territories (regions and settlements)
        assignTerritories();
        
        // Generate faction relationships
        generateRelationships();
        
        // Update settlements and regions with faction control
        applyFactionControl();
    }
    
    /**
     * Assign regions and settlements to factions
     */
    private void assignTerritories() {
        List<RegionGenerator.GeneratedRegion> regions = new ArrayList<>(regionGen.getRegions());
        
        // Shuffle regions
        Collections.shuffle(regions, random);
        
        // Distribute regions among factions
        int regionsPerFaction = Math.max(1, regions.size() / factions.size());
        
        int regionIndex = 0;
        for (GeneratedFaction faction : factions) {
            // Assign regions
            int regionsToAssign = regionsPerFaction;
            if (regionIndex + regionsToAssign > regions.size()) {
                regionsToAssign = regions.size() - regionIndex;
            }
            
            for (int i = 0; i < regionsToAssign && regionIndex < regions.size(); i++) {
                RegionGenerator.GeneratedRegion region = regions.get(regionIndex++);
                
                // Add all hexes from this region to faction territory
                faction.territory.addAll(region.getHexes());
                
                // Set faction control for region
                region.setFactionControl(faction.id);
                
                // Assign a ruler
                if (region.getRuler() == null) {
                    region.setRuler(nameGen.generateRulerName());
                }
            }
        }
        
        // Assign settlements to factions based on location
        for (SettlementGenerator.Settlement settlement : settlementGen.getAllSettlements()) {
            String regionId = settlement.getRegionId();
            if (regionId != null) {
                RegionGenerator.GeneratedRegion region = regionGen.getRegionById(regionId);
                if (region != null && region.getFactionControl() != null) {
                    settlement.setFactionControl(region.getFactionControl());
                }
            }
        }
    }
    
    /**
     * Generate relationships between factions
     */
    private void generateRelationships() {
        for (int i = 0; i < factions.size(); i++) {
            GeneratedFaction faction1 = factions.get(i);
            
            for (int j = i + 1; j < factions.size(); j++) {
                GeneratedFaction faction2 = factions.get(j);
                
                // Determine relationship
                String relationship = determineRelationship(faction1, faction2);
                
                // Set reciprocal relationships
                faction1.relationships.put(faction2.id, relationship);
                faction2.relationships.put(faction1.id, relationship);
            }
        }
    }
    
    /**
     * Determine relationship between two factions
     */
    private String determineRelationship(GeneratedFaction faction1, GeneratedFaction faction2) {
        double roll = random.nextDouble();
        
        // Consider world theme
        if (config.getTheme() == WorldGenerationConfig.WorldTheme.WAR_TORN) {
            // More hostile relationships
            if (roll < 0.5) return "hostile";
            if (roll < 0.7) return "unfriendly";
            if (roll < 0.9) return "neutral";
            return "friendly";
        } else if (config.getTheme() == WorldGenerationConfig.WorldTheme.PEACEFUL) {
            // More friendly relationships
            if (roll < 0.1) return "hostile";
            if (roll < 0.2) return "unfriendly";
            if (roll < 0.5) return "neutral";
            if (roll < 0.8) return "friendly";
            return "allied";
        } else {
            // Balanced
            if (roll < 0.15) return "hostile";
            if (roll < 0.3) return "unfriendly";
            if (roll < 0.6) return "neutral";
            if (roll < 0.85) return "friendly";
            return "allied";
        }
    }
    
    /**
     * Apply faction control to settlements and regions
     */
    private void applyFactionControl() {
        // Already done in assignTerritories, but double-check
        for (GeneratedFaction faction : factions) {
            for (SettlementGenerator.Settlement settlement : settlementGen.getAllSettlements()) {
                if (faction.territory.contains(settlement.getCoordinate())) {
                    settlement.setFactionControl(faction.id);
                }
            }
        }
    }
    
    /**
     * Generate faction alignment
     */
    private String generateAlignment() {
        String[] alignments = {
            "lawful-good", "neutral-good", "chaotic-good",
            "lawful-neutral", "true-neutral", "chaotic-neutral",
            "lawful-evil", "neutral-evil", "chaotic-evil"
        };
        return alignments[random.nextInt(alignments.length)];
    }
    
    /**
     * Generate faction description
     */
    private String generateFactionDescription(GeneratedFaction faction) {
        String[] types = {
            "a powerful kingdom", "a merchant guild", "a religious order",
            "a military alliance", "an arcane society", "a thieves' guild",
            "a noble house", "a druidic circle", "a mercenary company"
        };
        
        String type = types[random.nextInt(types.length)];
        return faction.name + " is " + type + " with " + faction.alignment + " tendencies.";
    }
    
    /**
     * Generate faction goals
     */
    private List<String> generateGoals() {
        List<String> allGoals = Arrays.asList(
            "Expand territorial control",
            "Accumulate wealth and resources",
            "Maintain peace and stability",
            "Spread religious beliefs",
            "Advance magical knowledge",
            "Control trade routes",
            "Protect the innocent",
            "Defeat rival factions",
            "Uncover ancient secrets",
            "Establish a new world order"
        );
        
        Collections.shuffle(allGoals, random);
        
        int numGoals = 2 + random.nextInt(2); // 2-3 goals
        return new ArrayList<>(allGoals.subList(0, numGoals));
    }
    
    // Getters
    public List<GeneratedFaction> getFactions() { return factions; }
    
    public GeneratedFaction getFactionById(String id) {
        return factions.stream()
            .filter(f -> f.id.equals(id))
            .findFirst()
            .orElse(null);
    }
    
    @Data
    public static class GeneratedFaction {
        String id;
        String name;
        String description;
        List<String> territory = new ArrayList<>();
        String alignment;
        Map<String, String> relationships = new HashMap<>();
        List<String> goals = new ArrayList<>();
        int influence;
    }
}
