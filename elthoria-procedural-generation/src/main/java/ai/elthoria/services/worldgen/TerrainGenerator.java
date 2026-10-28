package ai.elthoria.services.worldgen;

import java.util.Random;

/**
 * Generates terrain using Perlin/Simplex noise for realistic geography
 */
public class TerrainGenerator {
    
    private final Random random;
    private final WorldGenerationConfig config;
    private final int width;
    private final int height;
    
    // Terrain data
    private double[][] elevation;
    private double[][] moisture;
    private double[][] temperature;
    private String[][] terrain;
    
    public TerrainGenerator(WorldGenerationConfig config) {
        this.config = config;
        this.random = new Random(config.getSeed());
        this.width = config.getWidth();
        this.height = config.getHeight();
        
        this.elevation = new double[height][width];
        this.moisture = new double[height][width];
        this.temperature = new double[height][width];
        this.terrain = new String[height][width];
    }
    
    /**
     * Generate all terrain data
     */
    public void generate() {
        generateElevation();
        generateMoisture();
        generateTemperature();
        classifyTerrain();
    }
    
    /**
     * Generate elevation map using multi-octave noise
     */
    private void generateElevation() {
        // Base elevation using multiple octaves of noise
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double e = 0.0;
                
                // Multiple octaves for detail at different scales
                e += 1.00 * noise(1 * x / (double)width, 1 * y / (double)height);
                e += 0.50 * noise(2 * x / (double)width, 2 * y / (double)height);
                e += 0.25 * noise(4 * x / (double)width, 4 * y / (double)height);
                e += 0.13 * noise(8 * x / (double)width, 8 * y / (double)height);
                e += 0.06 * noise(16 * x / (double)width, 16 * y / (double)height);
                
                e = e / (1.00 + 0.50 + 0.25 + 0.13 + 0.06);
                
                // Apply roughness
                e = Math.pow(e, 1.0 + config.getTerrainRoughness());
                
                elevation[y][x] = e;
            }
        }
        
        // Add island/continent shaping (optional falloff from edges)
        if (config.getTheme() == WorldGenerationConfig.WorldTheme.EXPLORATION) {
            applyIslandFalloff();
        }
    }
    
    /**
     * Generate moisture map
     */
    private void generateMoisture() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double m = 0.0;
                
                // Multiple octaves
                m += 1.00 * noise(3 * x / (double)width + 100, 3 * y / (double)height + 100);
                m += 0.50 * noise(6 * x / (double)width + 100, 6 * y / (double)height + 100);
                m += 0.25 * noise(12 * x / (double)width + 100, 12 * y / (double)height + 100);
                
                m = m / (1.00 + 0.50 + 0.25);
                
                // Apply moisture level
                m = m * config.getMoistureLevel() * 1.5;
                m = Math.min(1.0, m);
                
                // Moisture increases near water (will adjust after water placement)
                moisture[y][x] = m;
            }
        }
    }
    
    /**
     * Generate temperature map (affects biomes)
     */
    private void generateTemperature() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Base temperature decreases from equator (middle) to poles (edges)
                double latitudeFactor = Math.abs((y / (double)height) - 0.5) * 2.0;
                double baseTemp = 1.0 - latitudeFactor;
                
                // Add some noise variation
                double tempNoise = noise(5 * x / (double)width + 200, 5 * y / (double)height + 200);
                tempNoise *= config.getTemperatureVariation();
                
                double temp = baseTemp + (tempNoise - 0.5) * 0.3;
                
                // Elevation affects temperature (higher = colder)
                temp -= elevation[y][x] * 0.3;
                
                temp = Math.max(0.0, Math.min(1.0, temp));
                temperature[y][x] = temp;
            }
        }
    }
    
    /**
     * Classify terrain based on elevation, moisture, and temperature
     */
    private void classifyTerrain() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double e = elevation[y][x];
                double m = moisture[y][x];
                double t = temperature[y][x];
                
                // Water (deep water, ocean)
                if (e < 0.25) {
                    terrain[y][x] = "W";
                }
                // Beach/Coast (could be plains)
                else if (e < 0.35) {
                    terrain[y][x] = "P";
                }
                // Mountains
                else if (e > 0.75) {
                    terrain[y][x] = "M";
                }
                // Hills
                else if (e > 0.60) {
                    terrain[y][x] = "H";
                }
                // Land terrain based on moisture and temperature
                else {
                    // Cold regions
                    if (t < 0.2) {
                        terrain[y][x] = "T"; // Tundra
                    }
                    // Hot and dry
                    else if (t > 0.7 && m < 0.3) {
                        terrain[y][x] = "D"; // Desert
                    }
                    // Hot and wet
                    else if (t > 0.6 && m > 0.6) {
                        terrain[y][x] = "J"; // Jungle
                    }
                    // Wet
                    else if (m < 0.25) {
                        terrain[y][x] = "P"; // Plains/Grassland
                    }
                    // Very wet
                    else if (m > 0.7) {
                        terrain[y][x] = "S"; // Swamp
                    }
                    // Moderate moisture
                    else if (m > 0.4) {
                        terrain[y][x] = "F"; // Forest
                    }
                    // Default
                    else {
                        terrain[y][x] = "P"; // Plains
                    }
                }
            }
        }
    }
    
    /**
     * Apply island/continent falloff effect
     */
    private void applyIslandFalloff() {
        double centerX = width / 2.0;
        double centerY = height / 2.0;
        double maxDist = Math.sqrt(centerX * centerX + centerY * centerY);
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double dx = x - centerX;
                double dy = y - centerY;
                double dist = Math.sqrt(dx * dx + dy * dy);
                
                double falloff = 1.0 - (dist / maxDist);
                falloff = Math.max(0, falloff);
                falloff = Math.pow(falloff, 0.5); // Smooth falloff
                
                elevation[y][x] *= falloff;
            }
        }
    }
    
    /**
     * Simple Perlin-like noise function
     * (In production, use a proper Simplex/Perlin noise library)
     */
    private double noise(double x, double y) {
        // Simple hash-based noise for demonstration
        // In production, replace with proper SimplexNoise or PerlinNoise
        long seed = config.getSeed();
        int xi = (int)Math.floor(x);
        int yi = (int)Math.floor(y);
        
        double xf = x - xi;
        double yf = y - yi;
        
        // Get pseudo-random values at corners
        double n00 = hashNoise(xi, yi, seed);
        double n10 = hashNoise(xi + 1, yi, seed);
        double n01 = hashNoise(xi, yi + 1, seed);
        double n11 = hashNoise(xi + 1, yi + 1, seed);
        
        // Smooth interpolation
        double u = smooth(xf);
        double v = smooth(yf);
        
        double nx0 = lerp(n00, n10, u);
        double nx1 = lerp(n01, n11, u);
        
        return lerp(nx0, nx1, v);
    }
    
    private double hashNoise(int x, int y, long seed) {
        long n = seed;
        n = (n << 13) ^ n;
        n = (n * (n * n * 15731L + 789221L) + 1376312589L) & 0x7fffffffL;
        n += x * 374761393L + y * 668265263L;
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731L + 789221L) + 1376312589L) & 0x7fffffffL) / 1073741824.0;
    }
    
    private double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }
    
    private double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }
    
    // Getters
    public double[][] getElevation() { return elevation; }
    public double[][] getMoisture() { return moisture; }
    public double[][] getTemperature() { return temperature; }
    public String[][] getTerrain() { return terrain; }
    
    public double getElevationAt(int x, int y) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            return elevation[y][x];
        }
        return 0.0;
    }
    
    public String getTerrainAt(int x, int y) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            return terrain[y][x];
        }
        return "?";
    }
}
