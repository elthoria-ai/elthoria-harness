package ai.elthoria.services.worldgen;

import java.util.*;

/**
 * Simulates water flow to create realistic rivers
 */
public class HydrologySimulator {
    
    private final TerrainGenerator terrainGen;
    private final WorldGenerationConfig config;
    private final Random random;
    private final int width;
    private final int height;
    
    private Set<String> riverHexes;
    private Map<String, List<String>> riverSystems; // river ID -> list of hexes
    
    public HydrologySimulator(TerrainGenerator terrainGen, WorldGenerationConfig config) {
        this.terrainGen = terrainGen;
        this.config = config;
        this.random = new Random(config.getSeed() + 1);
        this.width = config.getWidth();
        this.height = config.getHeight();
        this.riverHexes = new HashSet<>();
        this.riverSystems = new HashMap<>();
    }
    
    /**
     * Generate rivers flowing from high to low elevation
     */
    public void generateRivers() {
        // Find potential river sources (high elevation areas with moisture)
        List<RiverSource> sources = findRiverSources();
        
        // Sort by elevation (highest first)
        sources.sort((a, b) -> Double.compare(b.elevation, a.elevation));
        
        // Generate rivers from sources
        int riverCount = 0;
        int maxRivers = (int)(width * height * 0.05 * config.getMoistureLevel());
        
        for (RiverSource source : sources) {
            if (riverCount >= maxRivers) break;
            
            // Random chance to start a river
            if (random.nextDouble() < 0.4) {
                List<String> riverPath = traceRiverPath(source.x, source.y);
                if (riverPath.size() >= 3) { // Minimum river length
                    String riverId = "river_" + riverCount;
                    riverSystems.put(riverId, riverPath);
                    riverHexes.addAll(riverPath);
                    riverCount++;
                }
            }
        }
        
        // Update terrain to show rivers
        applyRiversToTerrain();
    }
    
    /**
     * Find potential river source locations
     */
    private List<RiverSource> findRiverSources() {
        List<RiverSource> sources = new ArrayList<>();
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double elevation = terrainGen.getElevationAt(x, y);
                String terrain = terrainGen.getTerrainAt(x, y);
                
                // Rivers start in hills or mountains with some moisture
                if ((terrain.equals("H") || terrain.equals("M")) && elevation > 0.5) {
                    // Check if there's moisture nearby
                    double localMoisture = getAverageMoisture(x, y, 2);
                    if (localMoisture > 0.3) {
                        sources.add(new RiverSource(x, y, elevation));
                    }
                }
            }
        }
        
        return sources;
    }
    
    /**
     * Trace a river path from source to lowest point (water or edge)
     */
    private List<String> traceRiverPath(int startX, int startY) {
        List<String> path = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        
        int x = startX;
        int y = startY;
        double currentElevation = terrainGen.getElevationAt(x, y);
        
        int maxLength = Math.max(width, height) * 2;
        
        for (int step = 0; step < maxLength; step++) {
            String coord = x + "," + y;
            
            // Stop if we've been here
            if (visited.contains(coord)) break;
            visited.add(coord);
            
            // Stop if we reach water
            String terrain = terrainGen.getTerrainAt(x, y);
            if (terrain.equals("W")) {
                path.add(coord);
                break;
            }
            
            path.add(coord);
            
            // Find lowest neighbor
            int[] nextPos = findLowestNeighbor(x, y, currentElevation);
            if (nextPos == null) break; // No lower neighbor
            
            x = nextPos[0];
            y = nextPos[1];
            currentElevation = terrainGen.getElevationAt(x, y);
        }
        
        return path;
    }
    
    /**
     * Find the lowest neighbor hex
     */
    private int[] findLowestNeighbor(int x, int y, double currentElevation) {
        int[] bestPos = null;
        double lowestElevation = currentElevation;
        
        // Hex neighbors (offset-odd-r coordinate system)
        int[][] neighbors;
        if (y % 2 == 1) { // Odd row
            neighbors = new int[][] {
                {x, y-1}, {x+1, y-1}, {x+1, y}, {x, y+1}, {x-1, y}, {x-1, y-1}
            };
        } else { // Even row
            neighbors = new int[][] {
                {x-1, y-1}, {x, y-1}, {x+1, y}, {x+1, y+1}, {x, y+1}, {x-1, y}
            };
        }
        
        for (int[] neighbor : neighbors) {
            int nx = neighbor[0];
            int ny = neighbor[1];
            
            if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                double elevation = terrainGen.getElevationAt(nx, ny);
                
                // Prefer going downhill
                if (elevation < lowestElevation) {
                    lowestElevation = elevation;
                    bestPos = new int[] {nx, ny};
                }
            }
        }
        
        return bestPos;
    }
    
    /**
     * Apply rivers to the terrain grid
     */
    private void applyRiversToTerrain() {
        String[][] terrain = terrainGen.getTerrain();
        
        for (String coord : riverHexes) {
            String[] parts = coord.split(",");
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            
            // Only mark as river if not already water or mountain
            String currentTerrain = terrain[y][x];
            if (!currentTerrain.equals("W") && !currentTerrain.equals("M")) {
                terrain[y][x] = "R";
            }
        }
        
        // Increase moisture near rivers
        increaseMoistureNearRivers();
    }
    
    /**
     * Increase moisture in hexes near rivers
     */
    private void increaseMoistureNearRivers() {
        double[][] moisture = terrainGen.getMoisture();
        
        for (String coord : riverHexes) {
            String[] parts = coord.split(",");
            int rx = Integer.parseInt(parts[0]);
            int ry = Integer.parseInt(parts[1]);
            
            // Increase moisture in radius
            for (int y = Math.max(0, ry - 2); y < Math.min(height, ry + 3); y++) {
                for (int x = Math.max(0, rx - 2); x < Math.min(width, rx + 3); x++) {
                    double dist = Math.sqrt(Math.pow(x - rx, 2) + Math.pow(y - ry, 2));
                    if (dist <= 2) {
                        double increase = (1.0 - dist / 2.0) * 0.3;
                        moisture[y][x] = Math.min(1.0, moisture[y][x] + increase);
                    }
                }
            }
        }
    }
    
    /**
     * Get average moisture in a radius
     */
    private double getAverageMoisture(int cx, int cy, int radius) {
        double total = 0;
        int count = 0;
        
        for (int y = Math.max(0, cy - radius); y < Math.min(height, cy + radius + 1); y++) {
            for (int x = Math.max(0, cx - radius); x < Math.min(width, cx + radius + 1); x++) {
                double dist = Math.sqrt(Math.pow(x - cx, 2) + Math.pow(y - cy, 2));
                if (dist <= radius) {
                    total += terrainGen.getMoisture()[y][x];
                    count++;
                }
            }
        }
        
        return count > 0 ? total / count : 0;
    }
    
    // Getters
    public Set<String> getRiverHexes() { return riverHexes; }
    public Map<String, List<String>> getRiverSystems() { return riverSystems; }
    
    public boolean isRiver(int x, int y) {
        return riverHexes.contains(x + "," + y);
    }
    
    private static class RiverSource {
        int x, y;
        double elevation;
        
        RiverSource(int x, int y, double elevation) {
            this.x = x;
            this.y = y;
            this.elevation = elevation;
        }
    }
}
