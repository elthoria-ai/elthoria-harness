package ai.elthoria.services.worldgen;

import lombok.Data;
import java.util.*;

/**
 * Places settlements (cities and villages) based on terrain suitability
 */
public class SettlementGenerator {
    
    private final TerrainGenerator terrainGen;
    private final HydrologySimulator hydrology;
    private final RegionGenerator regionGen;
    private final WorldGenerationConfig config;
    private final NameGenerator nameGen;
    private final Random random;
    
    private List<Settlement> cities = new ArrayList<>();
    private List<Settlement> villages = new ArrayList<>();
    private Map<String, Settlement> hexToSettlement = new HashMap<>();
    
    public SettlementGenerator(TerrainGenerator terrainGen, HydrologySimulator hydrology,
                               RegionGenerator regionGen, WorldGenerationConfig config,
                               NameGenerator nameGen) {
        this.terrainGen = terrainGen;
        this.hydrology = hydrology;
        this.regionGen = regionGen;
        this.config = config;
        this.nameGen = nameGen;
        this.random = new Random(config.getSeed() + 3);
    }
    
    /**
     * Generate all settlements
     */
    public void generateSettlements() {
        placeCities();
        placeVillages();
        generateSettlementDetails();
    }
    
    /**
     * Place major cities
     */
    private void placeCities() {
        int numCities = random.nextInt(config.getMaxCities() - config.getMinCities() + 1) +
                       config.getMinCities();
        
        // Apply civilization density
        numCities = (int)(numCities * config.getCivilizationDensity().multiplier);
        numCities = Math.max(1, numCities);
        
        List<CityCandidate> candidates = findCityCandidates();
        
        // Sort by score (best locations first)
        candidates.sort((a, b) -> Double.compare(b.score, a.score));
        
        int placed = 0;
        for (CityCandidate candidate : candidates) {
            if (placed >= numCities) break;
            
            // Check minimum distance from other cities
            if (isTooCloseToCity(candidate.x, candidate.y, 8)) {
                continue;
            }
            
            Settlement city = new Settlement();
            city.x = candidate.x;
            city.y = candidate.y;
            city.name = nameGen.generateSettlementName();
            city.type = "city";
            city.population = calculatePopulation(3000, 15000);
            city.coordinate = candidate.x + "," + candidate.y;
            
            // Assign to region
            city.regionId = regionGen.getRegionAt(candidate.x, candidate.y);
            
            cities.add(city);
            hexToSettlement.put(city.coordinate, city);
            placed++;
        }
    }
    
    /**
     * Place villages near cities and in good locations
     */
    private void placeVillages() {
        int numVillages = random.nextInt(config.getMaxVillages() - config.getMinVillages() + 1) +
                         config.getMinVillages();
        
        // Apply civilization density
        numVillages = (int)(numVillages * config.getCivilizationDensity().multiplier);
        
        List<VillageCandidate> candidates = findVillageCandidates();
        candidates.sort((a, b) -> Double.compare(b.score, a.score));
        
        int placed = 0;
        for (VillageCandidate candidate : candidates) {
            if (placed >= numVillages) break;
            
            // Check not too close to other settlements
            if (isTooCloseToSettlement(candidate.x, candidate.y, 3)) {
                continue;
            }
            
            Settlement village = new Settlement();
            village.x = candidate.x;
            village.y = candidate.y;
            village.name = nameGen.generateSettlementName();
            village.type = "village";
            village.population = calculatePopulation(100, 1000);
            village.coordinate = candidate.x + "," + candidate.y;
            
            // Assign to region
            village.regionId = regionGen.getRegionAt(candidate.x, candidate.y);
            
            villages.add(village);
            hexToSettlement.put(village.coordinate, village);
            placed++;
        }
    }
    
    /**
     * Find candidate locations for cities
     */
    private List<CityCandidate> findCityCandidates() {
        List<CityCandidate> candidates = new ArrayList<>();
        int width = config.getWidth();
        int height = config.getHeight();
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double score = scoreCityLocation(x, y);
                if (score > 0) {
                    candidates.add(new CityCandidate(x, y, score));
                }
            }
        }
        
        return candidates;
    }
    
    /**
     * Find candidate locations for villages
     */
    private List<VillageCandidate> findVillageCandidates() {
        List<VillageCandidate> candidates = new ArrayList<>();
        int width = config.getWidth();
        int height = config.getHeight();
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double score = scoreVillageLocation(x, y);
                if (score > 0) {
                    candidates.add(new VillageCandidate(x, y, score));
                }
            }
        }
        
        return candidates;
    }
    
    /**
     * Score a location for city placement
     */
    private double scoreCityLocation(int x, int y) {
        String terrain = terrainGen.getTerrainAt(x, y);
        
        // Cities can't be in water, mountains, swamps, or deserts
        if (terrain.equals("W") || terrain.equals("M") || terrain.equals("S") || terrain.equals("D")) {
            return 0;
        }
        
        double score = 10.0;
        
        // Prefer plains and grasslands
        if (terrain.equals("P")) score += 5;
        
        // Near water is good (rivers or coast)
        if (hydrology.isRiver(x, y)) {
            score += 8;
        } else {
            int waterDistance = distanceToWater(x, y);
            if (waterDistance == 1) score += 6;
            else if (waterDistance == 2) score += 3;
        }
        
        // Not too close to mountains (but some nearby is okay)
        int mountainDistance = distanceToTerrain(x, y, "M");
        if (mountainDistance >= 2 && mountainDistance <= 4) score += 2;
        
        // Prefer central locations over edges
        int width = config.getWidth();
        int height = config.getHeight();
        double centerX = width / 2.0;
        double centerY = height / 2.0;
        double dist = Math.sqrt(Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2));
        double maxDist = Math.sqrt(centerX * centerX + centerY * centerY);
        double centralityBonus = (1.0 - dist / maxDist) * 3;
        score += centralityBonus;
        
        return score;
    }
    
    /**
     * Score a location for village placement
     */
    private double scoreVillageLocation(int x, int y) {
        String terrain = terrainGen.getTerrainAt(x, y);
        
        // Villages can't be in water or mountains
        if (terrain.equals("W") || terrain.equals("M")) {
            return 0;
        }
        
        double score = 5.0;
        
        // Prefer plains, forests, hills
        if (terrain.equals("P")) score += 4;
        if (terrain.equals("F")) score += 3;
        if (terrain.equals("H")) score += 2;
        
        // Near water
        if (hydrology.isRiver(x, y)) {
            score += 5;
        } else {
            int waterDistance = distanceToWater(x, y);
            if (waterDistance == 1) score += 4;
            else if (waterDistance == 2) score += 2;
        }
        
        // Prefer to be near cities
        double nearestCityDist = Double.MAX_VALUE;
        for (Settlement city : cities) {
            double dist = Math.sqrt(Math.pow(x - city.x, 2) + Math.pow(y - city.y, 2));
            nearestCityDist = Math.min(nearestCityDist, dist);
        }
        
        if (nearestCityDist >= 3 && nearestCityDist <= 8) {
            score += (8 - nearestCityDist); // Closer to ideal range = higher score
        }
        
        return score;
    }
    
    /**
     * Check if location is too close to existing city
     */
    private boolean isTooCloseToCity(int x, int y, int minDistance) {
        for (Settlement city : cities) {
            double dist = Math.sqrt(Math.pow(x - city.x, 2) + Math.pow(y - city.y, 2));
            if (dist < minDistance) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Check if location is too close to any settlement
     */
    private boolean isTooCloseToSettlement(int x, int y, int minDistance) {
        for (Settlement settlement : hexToSettlement.values()) {
            double dist = Math.sqrt(Math.pow(x - settlement.x, 2) + Math.pow(y - settlement.y, 2));
            if (dist < minDistance) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Calculate distance to nearest water
     */
    private int distanceToWater(int x, int y) {
        int maxSearch = 5;
        
        for (int radius = 1; radius <= maxSearch; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int nx = x + dx;
                    int ny = y + dy;
                    
                    if (nx >= 0 && nx < config.getWidth() && ny >= 0 && ny < config.getHeight()) {
                        String terrain = terrainGen.getTerrainAt(nx, ny);
                        if (terrain.equals("W") || terrain.equals("R")) {
                            return radius;
                        }
                    }
                }
            }
        }
        
        return maxSearch + 1;
    }
    
    /**
     * Calculate distance to nearest terrain type
     */
    private int distanceToTerrain(int x, int y, String targetTerrain) {
        int maxSearch = 5;
        
        for (int radius = 1; radius <= maxSearch; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int nx = x + dx;
                    int ny = y + dy;
                    
                    if (nx >= 0 && nx < config.getWidth() && ny >= 0 && ny < config.getHeight()) {
                        String terrain = terrainGen.getTerrainAt(nx, ny);
                        if (terrain.equals(targetTerrain)) {
                            return radius;
                        }
                    }
                }
            }
        }
        
        return maxSearch + 1;
    }
    
    /**
     * Generate detailed information for settlements
     */
    private void generateSettlementDetails() {
        // Cities
        for (Settlement city : cities) {
            city.description = generateSettlementDescription(city);
            city.services = generateServices(city);
            city.notableNpcs = generateNotableNpcs(city);
            city.dangerLevel = calculateSettlementDanger(city);
            city.accessibility = "major roads";
        }
        
        // Villages
        for (Settlement village : villages) {
            village.description = generateSettlementDescription(village);
            village.services = generateServices(village);
            village.notableNpcs = generateNotableNpcs(village);
            village.dangerLevel = calculateSettlementDanger(village);
            village.accessibility = "minor roads";
        }
    }
    
    /**
     * Generate settlement description
     */
    private String generateSettlementDescription(Settlement settlement) {
        String terrain = terrainGen.getTerrainAt(settlement.x, settlement.y);
        String terrainDesc = getTerrainDescriptionForSettlement(terrain);
        
        String sizeDesc = settlement.type.equals("city") ? "bustling city" : "quiet village";
        
        if (hydrology.isRiver(settlement.x, settlement.y)) {
            return "A " + sizeDesc + " built along a river in " + terrainDesc + ".";
        } else if (distanceToWater(settlement.x, settlement.y) == 1) {
            return "A " + sizeDesc + " near water in " + terrainDesc + ".";
        } else {
            return "A " + sizeDesc + " in " + terrainDesc + ".";
        }
    }
    
    private String getTerrainDescriptionForSettlement(String terrain) {
        switch (terrain) {
            case "P": return "open plains";
            case "F": return "a forest clearing";
            case "H": return "rolling hills";
            case "T": return "the tundra";
            case "J": return "jungle terrain";
            default: return "the region";
        }
    }
    
    /**
     * Generate services available in settlement
     */
    private List<String> generateServices(Settlement settlement) {
        List<String> services = new ArrayList<>();
        
        if (settlement.type.equals("city")) {
            services.add("Inn");
            services.add("Tavern");
            services.add("Market");
            services.add("Temple");
            services.add("Blacksmith");
            services.add("General Store");
            services.add("Alchemist");
            
            if (random.nextDouble() < 0.5) services.add("Magic Shop");
            if (random.nextDouble() < 0.7) services.add("Library");
            if (random.nextDouble() < 0.6) services.add("Guild Hall");
        } else {
            // Villages have fewer services
            services.add("Inn");
            services.add("General Store");
            
            if (random.nextDouble() < 0.6) services.add("Blacksmith");
            if (random.nextDouble() < 0.5) services.add("Temple");
            if (random.nextDouble() < 0.3) services.add("Tavern");
        }
        
        return services;
    }
    
    /**
     * Generate notable NPCs for settlement
     */
    private List<String> generateNotableNpcs(Settlement settlement) {
        List<String> npcs = new ArrayList<>();
        int count = settlement.type.equals("city") ? 3 + random.nextInt(3) : 1 + random.nextInt(2);
        
        for (int i = 0; i < count; i++) {
            npcs.add(nameGen.generateNpcName());
        }
        
        return npcs;
    }
    
    /**
     * Calculate danger level for settlement
     */
    private int calculateSettlementDanger(Settlement settlement) {
        // Settlements are generally safer
        int baseDanger = 1;
        
        // Get region danger
        RegionGenerator.GeneratedRegion region = regionGen.getRegionById(settlement.regionId);
        if (region != null) {
            baseDanger = Math.max(1, region.dangerLevel - 3);
        }
        
        // Cities are safer than villages
        if (settlement.type.equals("city")) {
            baseDanger = Math.max(1, baseDanger - 1);
        }
        
        return baseDanger;
    }
    
    /**
     * Calculate population with some randomness
     */
    private int calculatePopulation(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }
    
    // Getters
    public List<Settlement> getCities() { return cities; }
    public List<Settlement> getVillages() { return villages; }
    public Map<String, Settlement> getHexToSettlement() { return hexToSettlement; }
    
    public List<Settlement> getAllSettlements() {
        List<Settlement> all = new ArrayList<>();
        all.addAll(cities);
        all.addAll(villages);
        return all;
    }
    
    // Inner classes
    
    @Data
    public static class Settlement {
        String name;
        String type; // "city" or "village"
        int x, y;
        String coordinate;
        int population;
        String description;
        List<String> services = new ArrayList<>();
        List<String> notableNpcs = new ArrayList<>();
        int dangerLevel;
        String accessibility;
        String regionId;
        String factionControl; // Will be set by faction generator
    }
    
    private static class CityCandidate {
        int x, y;
        double score;
        
        CityCandidate(int x, int y, double score) {
            this.x = x;
            this.y = y;
            this.score = score;
        }
    }
    
    private static class VillageCandidate {
        int x, y;
        double score;
        
        VillageCandidate(int x, int y, double score) {
            this.x = x;
            this.y = y;
            this.score = score;
        }
    }
}
