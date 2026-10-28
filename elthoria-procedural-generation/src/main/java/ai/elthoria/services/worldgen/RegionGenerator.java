package ai.elthoria.services.worldgen;

import lombok.Data;
import java.util.*;

/**
 * Generates regions with templates and Voronoi-like boundaries
 */
public class RegionGenerator {
    
    private final TerrainGenerator terrainGen;
    private final HydrologySimulator hydrology;
    private final WorldGenerationConfig config;
    private final NameGenerator nameGen;
    private final Random random;
    
    private List<GeneratedRegion> regions;
    private Map<String, String> hexToRegion; // "x,y" -> region ID
    
    public RegionGenerator(TerrainGenerator terrainGen, HydrologySimulator hydrology,
                          WorldGenerationConfig config, NameGenerator nameGen) {
        this.terrainGen = terrainGen;
        this.hydrology = hydrology;
        this.config = config;
        this.nameGen = nameGen;
        this.random = new Random(config.getSeed() + 2);
        this.regions = new ArrayList<>();
        this.hexToRegion = new HashMap<>();
    }
    
    /**
     * Generate regions using Voronoi-like partitioning
     */
    public void generateRegions() {
        // Determine number of regions based on map size
        int numRegions = random.nextInt(config.getMaxFactions() - config.getMinFactions() + 1) +
                        config.getMinFactions();
        
        // Place region seeds (centers)
        List<RegionSeed> seeds = placeRegionSeeds(numRegions);
        
        // Assign hexes to nearest seed (Voronoi partitioning)
        assignHexesToRegions(seeds);
        
        // Create region objects with properties
        createRegionObjects(seeds);
        
        // Define region borders
        defineRegionBorders();
    }
    
    /**
     * Place region seed points
     */
    private List<RegionSeed> placeRegionSeeds(int numRegions) {
        List<RegionSeed> seeds = new ArrayList<>();
        int width = config.getWidth();
        int height = config.getHeight();
        
        // Use Poisson disk sampling for good distribution
        int minDistance = (int)Math.sqrt((width * height) / (numRegions * 2));
        
        for (int i = 0; i < numRegions; i++) {
            int attempts = 0;
            int maxAttempts = 100;
            
            while (attempts < maxAttempts) {
                int x = random.nextInt(width);
                int y = random.nextInt(height);
                
                // Avoid water hexes for region centers
                String terrain = terrainGen.getTerrainAt(x, y);
                if (terrain.equals("W")) {
                    attempts++;
                    continue;
                }
                
                // Check minimum distance from other seeds
                boolean valid = true;
                for (RegionSeed seed : seeds) {
                    double dist = Math.sqrt(Math.pow(x - seed.x, 2) + Math.pow(y - seed.y, 2));
                    if (dist < minDistance) {
                        valid = false;
                        break;
                    }
                }
                
                if (valid) {
                    RegionSeed seed = new RegionSeed(x, y, "region_" + i);
                    seed.terrain = terrain;
                    seeds.add(seed);
                    break;
                }
                
                attempts++;
            }
        }
        
        return seeds;
    }
    
    /**
     * Assign each hex to nearest region seed
     */
    private void assignHexesToRegions(List<RegionSeed> seeds) {
        int width = config.getWidth();
        int height = config.getHeight();
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                String terrain = terrainGen.getTerrainAt(x, y);
                
                // Skip water hexes (they don't belong to regions)
                if (terrain.equals("W")) {
                    continue;
                }
                
                // Find nearest seed
                RegionSeed nearest = null;
                double minDist = Double.MAX_VALUE;
                
                for (RegionSeed seed : seeds) {
                    double dist = Math.sqrt(Math.pow(x - seed.x, 2) + Math.pow(y - seed.y, 2));
                    if (dist < minDist) {
                        minDist = dist;
                        nearest = seed;
                    }
                }
                
                if (nearest != null) {
                    String coord = x + "," + y;
                    hexToRegion.put(coord, nearest.id);
                    nearest.hexes.add(coord);
                }
            }
        }
    }
    
    /**
     * Create region objects with full properties
     */
    private void createRegionObjects(List<RegionSeed> seeds) {
        for (RegionSeed seed : seeds) {
            GeneratedRegion region = new GeneratedRegion();
            region.id = seed.id;
            region.name = nameGen.generateRegionName();
            region.hexes = seed.hexes;
            region.centerX = seed.x;
            region.centerY = seed.y;
            
            // Determine dominant terrain type
            region.terrainType = determineDominantTerrain(seed.hexes);
            
            // Generate climate based on location and terrain
            region.climate = determineClimate(seed.y, region.terrainType);
            
            // Generate description
            region.description = generateRegionDescription(region);
            
            // Set danger level based on terrain and theme
            region.dangerLevel = calculateDangerLevel(region);
            
            regions.add(region);
        }
    }
    
    /**
     * Define borders between regions
     */
    private void defineRegionBorders() {
        for (GeneratedRegion region : regions) {
            Set<String> borderHexes = new HashSet<>();
            
            for (String hex : region.hexes) {
                String[] parts = hex.split(",");
                int x = Integer.parseInt(parts[0]);
                int y = Integer.parseInt(parts[1]);
                
                // Check if any neighbor belongs to a different region
                List<int[]> neighbors = getNeighbors(x, y);
                for (int[] neighbor : neighbors) {
                    int nx = neighbor[0];
                    int ny = neighbor[1];
                    String ncoord = nx + "," + ny;
                    
                    String neighborRegion = hexToRegion.get(ncoord);
                    if (neighborRegion != null && !neighborRegion.equals(region.id)) {
                        borderHexes.add(hex);
                        
                        // Record adjacent region
                        if (!region.adjacentRegions.contains(neighborRegion)) {
                            region.adjacentRegions.add(neighborRegion);
                        }
                        break;
                    }
                }
            }
            
            region.borderHexes = borderHexes;
        }
    }
    
    /**
     * Determine dominant terrain type in a set of hexes
     */
    private String determineDominantTerrain(List<String> hexes) {
        Map<String, Integer> terrainCounts = new HashMap<>();
        
        for (String hex : hexes) {
            String[] parts = hex.split(",");
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            String terrain = terrainGen.getTerrainAt(x, y);
            
            terrainCounts.put(terrain, terrainCounts.getOrDefault(terrain, 0) + 1);
        }
        
        // Find most common
        String dominant = "P";
        int maxCount = 0;
        for (Map.Entry<String, Integer> entry : terrainCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                dominant = entry.getKey();
            }
        }
        
        return dominant;
    }
    
    /**
     * Determine climate based on latitude and terrain
     */
    private String determineClimate(int y, String terrainType) {
        int height = config.getHeight();
        double latitude = Math.abs((y / (double)height) - 0.5) * 2.0;
        
        if (latitude < 0.2) {
            return terrainType.equals("D") ? "hot and arid" : "tropical";
        } else if (latitude < 0.5) {
            return "temperate";
        } else {
            return terrainType.equals("T") ? "arctic" : "cold";
        }
    }
    
    /**
     * Generate a descriptive text for the region
     */
    private String generateRegionDescription(GeneratedRegion region) {
        String terrainDesc = getTerrainDescription(region.terrainType);
        return "A " + region.climate + " region dominated by " + terrainDesc + ".";
    }
    
    private String getTerrainDescription(String terrain) {
        switch (terrain) {
            case "M": return "towering mountains";
            case "H": return "rolling hills";
            case "F": return "dense forests";
            case "P": return "open plains";
            case "D": return "barren deserts";
            case "S": return "treacherous swamps";
            case "J": return "thick jungles";
            case "T": return "frozen tundra";
            case "R": return "winding rivers";
            default: return "varied terrain";
        }
    }
    
    /**
     * Calculate danger level for a region
     */
    private int calculateDangerLevel(GeneratedRegion region) {
        int baseDanger = 3;
        
        // Terrain affects danger
        switch (region.terrainType) {
            case "M": baseDanger += 2; break;
            case "S": baseDanger += 2; break;
            case "J": baseDanger += 1; break;
            case "D": baseDanger += 1; break;
            case "P": baseDanger -= 1; break;
        }
        
        // Distance from center increases danger
        int width = config.getWidth();
        int height = config.getHeight();
        double centerX = width / 2.0;
        double centerY = height / 2.0;
        double dist = Math.sqrt(Math.pow(region.centerX - centerX, 2) + 
                               Math.pow(region.centerY - centerY, 2));
        double maxDist = Math.sqrt(centerX * centerX + centerY * centerY);
        int distModifier = (int)((dist / maxDist) * 3);
        baseDanger += distModifier;
        
        // Apply world theme modifier
        baseDanger = (int)(baseDanger * config.getDangerLevel().multiplier);
        
        return Math.max(1, Math.min(10, baseDanger));
    }
    
    /**
     * Get hex neighbors
     */
    private List<int[]> getNeighbors(int x, int y) {
        List<int[]> neighbors = new ArrayList<>();
        int width = config.getWidth();
        int height = config.getHeight();
        
        // Offset-odd-r coordinate system
        int[][] offsets;
        if (y % 2 == 1) { // Odd row
            offsets = new int[][] {
                {0, -1}, {1, -1}, {1, 0}, {0, 1}, {-1, 0}, {-1, -1}
            };
        } else { // Even row
            offsets = new int[][] {
                {-1, -1}, {0, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 0}
            };
        }
        
        for (int[] offset : offsets) {
            int nx = x + offset[0];
            int ny = y + offset[1];
            if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                neighbors.add(new int[] {nx, ny});
            }
        }
        
        return neighbors;
    }
    
    // Getters
    public List<GeneratedRegion> getRegions() { return regions; }
    public Map<String, String> getHexToRegion() { return hexToRegion; }
    
    public String getRegionAt(int x, int y) {
        return hexToRegion.get(x + "," + y);
    }
    
    public GeneratedRegion getRegionById(String id) {
        return regions.stream()
            .filter(r -> r.id.equals(id))
            .findFirst()
            .orElse(null);
    }
    
    // Inner classes
    
    @Data
    public static class GeneratedRegion {
        String id;
        String name;
        String description;
        List<String> hexes = new ArrayList<>();
        Set<String> borderHexes = new HashSet<>();
        List<String> adjacentRegions = new ArrayList<>();
        int centerX;
        int centerY;
        String terrainType;
        String climate;
        int dangerLevel;
        String ruler; // Will be set by settlement generator
        String factionControl; // Will be set by faction generator
    }
    
    private static class RegionSeed {
        int x, y;
        String id;
        String terrain;
        List<String> hexes = new ArrayList<>();
        
        RegionSeed(int x, int y, String id) {
            this.x = x;
            this.y = y;
            this.id = id;
        }
    }
}
