package ai.elthoria.services.worldgen;

import ai.elthoria.models.dto.ParsedHexMapData.Connection;
import java.util.*;

/**
 * Generates road connections between settlements using pathfinding
 */
public class ConnectionGenerator {
    
    private final TerrainGenerator terrainGen;
    private final SettlementGenerator settlementGen;
    private final WorldGenerationConfig config;
    private final NameGenerator nameGen;
    private final Random random;
    
    private Map<String, Connection> connections = new HashMap<>();
    
    public ConnectionGenerator(TerrainGenerator terrainGen, SettlementGenerator settlementGen,
                               WorldGenerationConfig config, NameGenerator nameGen) {
        this.terrainGen = terrainGen;
        this.settlementGen = settlementGen;
        this.config = config;
        this.nameGen = nameGen;
        this.random = new Random(config.getSeed() + 5);
    }
    
    /**
     * Generate road connections between settlements
     */
    public void generateConnections() {
        List<SettlementGenerator.Settlement> settlements = settlementGen.getAllSettlements();
        
        // Connect each city to nearby cities
        connectCities();
        
        // Connect villages to nearest city
        connectVillagesToCities();
        
        // Some additional connections for network redundancy
        addRedundantConnections();
    }
    
    /**
     * Connect cities to each other
     */
    private void connectCities() {
        List<SettlementGenerator.Settlement> cities = settlementGen.getCities();
        
        for (int i = 0; i < cities.size(); i++) {
            SettlementGenerator.Settlement city1 = cities.get(i);
            
            // Find nearest 2-3 cities
            List<SettlementDistance> distances = new ArrayList<>();
            for (int j = 0; j < cities.size(); j++) {
                if (i != j) {
                    SettlementGenerator.Settlement city2 = cities.get(j);
                    double dist = calculateDistance(city1, city2);
                    distances.add(new SettlementDistance(city2, dist));
                }
            }
            
            distances.sort(Comparator.comparingDouble(d -> d.distance));
            
            // Connect to 2-3 nearest cities
            int connectionsToMake = Math.min(3, distances.size());
            for (int k = 0; k < connectionsToMake; k++) {
                SettlementGenerator.Settlement city2 = distances.get(k).settlement;
                
                // Check if connection already exists
                if (!connectionExists(city1, city2)) {
                    createConnection(city1, city2, "highway");
                }
            }
        }
    }
    
    /**
     * Connect villages to nearest city
     */
    private void connectVillagesToCities() {
        List<SettlementGenerator.Settlement> cities = settlementGen.getCities();
        List<SettlementGenerator.Settlement> villages = settlementGen.getVillages();
        
        for (SettlementGenerator.Settlement village : villages) {
            // Find nearest city
            SettlementGenerator.Settlement nearestCity = null;
            double minDist = Double.MAX_VALUE;
            
            for (SettlementGenerator.Settlement city : cities) {
                double dist = calculateDistance(village, city);
                if (dist < minDist) {
                    minDist = dist;
                    nearestCity = city;
                }
            }
            
            if (nearestCity != null) {
                createConnection(village, nearestCity, "road");
            }
        }
    }
    
    /**
     * Add some redundant connections for a more realistic network
     */
    private void addRedundantConnections() {
        List<SettlementGenerator.Settlement> allSettlements = settlementGen.getAllSettlements();
        
        int extraConnections = allSettlements.size() / 4; // Add ~25% extra connections
        
        for (int i = 0; i < extraConnections; i++) {
            SettlementGenerator.Settlement s1 = allSettlements.get(random.nextInt(allSettlements.size()));
            SettlementGenerator.Settlement s2 = allSettlements.get(random.nextInt(allSettlements.size()));
            
            if (s1 != s2 && !connectionExists(s1, s2)) {
                double dist = calculateDistance(s1, s2);
                // Only connect if reasonably close
                if (dist < config.getWidth() / 3.0) {
                    createConnection(s1, s2, "road");
                }
            }
        }
    }
    
    /**
     * Create a connection between two settlements
     */
    private void createConnection(SettlementGenerator.Settlement from,
                                  SettlementGenerator.Settlement to,
                                  String type) {
        String id = "conn_" + connections.size();
        
        Connection connection = new Connection();
        connection.setId(id);
        connection.setFrom(from.getCoordinate());
        connection.setTo(to.getCoordinate());
        connection.setType(type);
        
        // Calculate travel time based on distance and terrain
        double distance = calculateDistance(from, to);
        int travelTime = calculateTravelTime(from, to, distance);
        connection.setTravelTime(travelTime + " hours");
        
        // Determine difficulty based on terrain
        String difficulty = calculateDifficulty(from, to);
        connection.setDifficulty(difficulty);
        
        // Condition
        connection.setCondition(random.nextDouble() < 0.8 ? "good" : "poor");
        
        // Encounter rate
        int dangerLevel = Math.max(from.getDangerLevel(), to.getDangerLevel());
        String encounterRate = calculateEncounterRate(dangerLevel);
        connection.setEncounterRate(encounterRate);
        
        connections.put(id, connection);
    }
    
    /**
     * Check if connection already exists between two settlements
     */
    private boolean connectionExists(SettlementGenerator.Settlement s1,
                                     SettlementGenerator.Settlement s2) {
        for (Connection conn : connections.values()) {
            if ((conn.getFrom().equals(s1.getCoordinate()) && conn.getTo().equals(s2.getCoordinate())) ||
                (conn.getFrom().equals(s2.getCoordinate()) && conn.getTo().equals(s1.getCoordinate()))) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Calculate straight-line distance between settlements
     */
    private double calculateDistance(SettlementGenerator.Settlement s1,
                                     SettlementGenerator.Settlement s2) {
        return Math.sqrt(Math.pow(s1.getX() - s2.getX(), 2) + Math.pow(s1.getY() - s2.getY(), 2));
    }
    
    /**
     * Calculate travel time based on distance and terrain
     */
    private int calculateTravelTime(SettlementGenerator.Settlement from,
                                    SettlementGenerator.Settlement to,
                                    double distance) {
        // Base time: 1 hour per hex at normal speed
        double baseTime = distance;
        
        // Sample terrain along the path
        double terrainModifier = 1.0;
        int samples = (int)distance + 1;
        
        for (int i = 0; i <= samples; i++) {
            double t = i / (double)samples;
            int x = (int)(from.getX() + t * (to.getX() - from.getX()));
            int y = (int)(from.getY() + t * (to.getY() - from.getY()));
            
            String terrain = terrainGen.getTerrainAt(x, y);
            terrainModifier += getTerrainTimeModifier(terrain);
        }
        
        terrainModifier /= (samples + 1);
        
        int travelTime = (int)(baseTime * terrainModifier * config.getHexScale());
        return Math.max(1, travelTime);
    }
    
    /**
     * Get terrain time modifier for travel
     */
    private double getTerrainTimeModifier(String terrain) {
        switch (terrain) {
            case "P": return 1.0;  // Plains - normal
            case "F": return 1.3;  // Forest - slower
            case "H": return 1.4;  // Hills - slower
            case "M": return 2.0;  // Mountains - much slower
            case "S": return 1.8;  // Swamp - very slow
            case "D": return 1.5;  // Desert - slower
            case "J": return 1.6;  // Jungle - slower
            case "T": return 1.4;  // Tundra - slower
            case "R": return 1.1;  // River - slightly slower
            case "W": return 3.0;  // Water - very slow (ferry?)
            default: return 1.0;
        }
    }
    
    /**
     * Calculate difficulty of the route
     */
    private String calculateDifficulty(SettlementGenerator.Settlement from,
                                       SettlementGenerator.Settlement to) {
        // Sample terrain along the path
        double distance = calculateDistance(from, to);
        int samples = (int)distance + 1;
        int difficultTerrainCount = 0;
        
        for (int i = 0; i <= samples; i++) {
            double t = i / (double)samples;
            int x = (int)(from.getX() + t * (to.getX() - from.getX()));
            int y = (int)(from.getY() + t * (to.getY() - from.getY()));
            
            String terrain = terrainGen.getTerrainAt(x, y);
            if (terrain.equals("M") || terrain.equals("S") || terrain.equals("J") || terrain.equals("W")) {
                difficultTerrainCount++;
            }
        }
        
        double difficultRatio = difficultTerrainCount / (double)(samples + 1);
        
        if (difficultRatio > 0.5) return "extreme";
        if (difficultRatio > 0.3) return "hard";
        if (difficultRatio > 0.15) return "moderate";
        return "easy";
    }
    
    /**
     * Calculate encounter rate based on danger level
     */
    private String calculateEncounterRate(int dangerLevel) {
        if (dangerLevel <= 2) return "1d6 per day (1-2)";
        if (dangerLevel <= 4) return "1d6 per day (1-3)";
        if (dangerLevel <= 6) return "1d6 per day (1-4)";
        if (dangerLevel <= 8) return "1d6 per day (1-5)";
        return "1d6 per day (1-6)";
    }
    
    // Getters
    public Map<String, Connection> getConnections() { return connections; }
    
    private static class SettlementDistance {
        SettlementGenerator.Settlement settlement;
        double distance;
        
        SettlementDistance(SettlementGenerator.Settlement settlement, double distance) {
            this.settlement = settlement;
            this.distance = distance;
        }
    }
}
