package ai.elthoria.services.worldgen;

import ai.elthoria.models.dto.ParsedHexMapData.*;
import java.util.*;

/**
 * Populates world with detailed features: POIs, resources, blockers, encounters
 */
public class DetailPopulator {
    
    private final TerrainGenerator terrainGen;
    private final HydrologySimulator hydrology;
    private final RegionGenerator regionGen;
    private final SettlementGenerator settlementGen;
    private final WorldGenerationConfig config;
    private final NameGenerator nameGen;
    private final Random random;
    
    private Map<String, PointOfInterest> pointsOfInterest = new HashMap<>();
    private Map<String, Resource> resources = new HashMap<>();
    private Map<String, Blocker> blockers = new HashMap<>();
    private Map<String, EncounterTable> encounters = new HashMap<>();
    
    public DetailPopulator(TerrainGenerator terrainGen, HydrologySimulator hydrology,
                          RegionGenerator regionGen, SettlementGenerator settlementGen,
                          WorldGenerationConfig config, NameGenerator nameGen) {
        this.terrainGen = terrainGen;
        this.hydrology = hydrology;
        this.regionGen = regionGen;
        this.settlementGen = settlementGen;
        this.config = config;
        this.nameGen = nameGen;
        this.random = new Random(config.getSeed() + 6);
    }
    
    /**
     * Populate all details
     */
    public void populateDetails() {
        generatePointsOfInterest();
        generateResources();
        generateBlockers();
        generateEncounters();
    }
    
    /**
     * Generate points of interest throughout the world
     */
    private void generatePointsOfInterest() {
        int width = config.getWidth();
        int height = config.getHeight();
        int totalHexes = width * height;
        
        int targetPois = (int)(totalHexes * config.getPoiDensity());
        int targetRuins = (int)(totalHexes * config.getRuinDensity());
        int targetDungeons = (int)(totalHexes * config.getDungeonDensity());
        
        Set<String> usedCoords = new HashSet<>();
        
        // Add settlements to used coords
        for (SettlementGenerator.Settlement s : settlementGen.getAllSettlements()) {
            usedCoords.add(s.getCoordinate());
        }
        
        // Generate regular POIs
        for (int i = 0; i < targetPois; i++) {
            String coord = findValidPoiLocation(usedCoords);
            if (coord != null) {
                createPointOfInterest(coord, selectPoiType(false, false));
                usedCoords.add(coord);
            }
        }
        
        // Generate ruins
        for (int i = 0; i < targetRuins; i++) {
            String coord = findValidPoiLocation(usedCoords);
            if (coord != null) {
                createPointOfInterest(coord, selectPoiType(true, false));
                usedCoords.add(coord);
            }
        }
        
        // Generate dungeons
        for (int i = 0; i < targetDungeons; i++) {
            String coord = findValidPoiLocation(usedCoords);
            if (coord != null) {
                createPointOfInterest(coord, selectPoiType(false, true));
                usedCoords.add(coord);
            }
        }
    }
    
    /**
     * Find a valid location for a POI
     */
    private String findValidPoiLocation(Set<String> usedCoords) {
        int attempts = 0;
        int maxAttempts = 100;
        
        while (attempts < maxAttempts) {
            int x = random.nextInt(config.getWidth());
            int y = random.nextInt(config.getHeight());
            String coord = x + "," + y;
            
            // Skip if already used
            if (usedCoords.contains(coord)) {
                attempts++;
                continue;
            }
            
            // Skip water hexes (mostly)
            String terrain = terrainGen.getTerrainAt(x, y);
            if (terrain.equals("W") && random.nextDouble() < 0.9) {
                attempts++;
                continue;
            }
            
            return coord;
        }
        
        return null;
    }
    
    /**
     * Select appropriate POI type based on flags
     */
    private String selectPoiType(boolean isRuin, boolean isDungeon) {
        if (isDungeon) {
            return "ruin-dungeon";
        }
        
        if (isRuin) {
            String[] ruinTypes = {
                "ruin-ancient", "ruin-recent", "ruin-temple", "ruin-fortress", "ruin-town"
            };
            return ruinTypes[random.nextInt(ruinTypes.length)];
        }
        
        // Regular POIs - choose based on terrain
        String[] generalPois = {
            "landmark-natural", "structure-shrine", "natural-cave", "natural-spring",
            "natural-grove", "resource-mine", "encounter-lair", "social-inn",
            "treasure-cache", "structure-tower", "social-crossroads"
        };
        
        return generalPois[random.nextInt(generalPois.length)];
    }
    
    /**
     * Create a point of interest
     */
    private void createPointOfInterest(String coord, String poiType) {
        String id = "poi_" + pointsOfInterest.size();
        
        PointOfInterest poi = new PointOfInterest();
        poi.setId(id);
        poi.setCoordinate(coord);
        poi.setName(nameGen.generatePoiName(poiType));
        poi.setPoiType(poiType);
        poi.setDescription(generatePoiDescription(poiType));
        poi.setInteractable(true);
        
        // Set danger rating based on region and type
        String[] parts = coord.split(",");
        int x = Integer.parseInt(parts[0]);
        int y = Integer.parseInt(parts[1]);
        String regionId = regionGen.getRegionAt(x, y);
        int baseDanger = 3;
        if (regionId != null) {
            RegionGenerator.GeneratedRegion region = regionGen.getRegionById(regionId);
            if (region != null) {
                baseDanger = region.getDangerLevel();
            }
        }
        
        poi.setDangerRating(Math.max(1, Math.min(10, baseDanger + random.nextInt(3) - 1)));
        poi.setDiscoveryDc(10 + random.nextInt(11)); // DC 10-20
        
        // Add categories
        poi.setCategories(determinePoiCategories(poiType));
        
        pointsOfInterest.put(id, poi);
    }
    
    /**
     * Generate POI description
     */
    private String generatePoiDescription(String poiType) {
        switch (poiType) {
            case "landmark-natural":
                return "A striking natural landmark visible from a distance.";
            case "ruin-ancient":
                return "Ancient ruins from a long-lost civilization.";
            case "ruin-dungeon":
                return "The entrance to an underground dungeon complex.";
            case "structure-shrine":
                return "A small shrine dedicated to an unknown deity.";
            case "natural-cave":
                return "A dark cave entrance leading into the earth.";
            case "resource-mine":
                return "An abandoned or active mine rich with resources.";
            case "encounter-lair":
                return "A creature's lair, signs of habitation are evident.";
            default:
                return "An interesting location worth investigating.";
        }
    }
    
    /**
     * Determine POI categories from type
     */
    private List<String> determinePoiCategories(String poiType) {
        List<String> categories = new ArrayList<>();
        
        if (poiType.startsWith("ruin-")) categories.add("ruin");
        if (poiType.startsWith("landmark-")) categories.add("landmark");
        if (poiType.startsWith("structure-")) categories.add("structure");
        if (poiType.startsWith("natural-")) categories.add("natural");
        if (poiType.startsWith("resource-")) categories.add("resource");
        if (poiType.startsWith("encounter-")) categories.add("encounter");
        if (poiType.startsWith("social-")) categories.add("social");
        
        return categories;
    }
    
    /**
     * Generate natural resources
     */
    private void generateResources() {
        // Add resources based on terrain types
        for (int y = 0; y < config.getHeight(); y++) {
            for (int x = 0; x < config.getWidth(); x++) {
                String terrain = terrainGen.getTerrainAt(x, y);
                
                // Chance to have a resource based on terrain
                if (shouldHaveResource(terrain)) {
                    String resourceType = selectResourceType(terrain);
                    if (resourceType != null) {
                        createResource(x, y, resourceType);
                    }
                }
            }
        }
    }
    
    /**
     * Check if hex should have a resource
     */
    private boolean shouldHaveResource(String terrain) {
        double chance = 0.0;
        
        switch (terrain) {
            case "M": chance = 0.4; break; // Mountains - minerals
            case "H": chance = 0.25; break; // Hills - some minerals
            case "F": chance = 0.3; break; // Forest - lumber
            case "P": chance = 0.2; break; // Plains - crops/livestock
            case "R": chance = 0.15; break; // Rivers - fish
            case "W": chance = 0.1; break; // Water - fish
            default: chance = 0.05; break;
        }
        
        return random.nextDouble() < chance;
    }
    
    /**
     * Select resource type based on terrain
     */
    private String selectResourceType(String terrain) {
        switch (terrain) {
            case "M":
                return pickRandom("mineral-iron", "mineral-copper", "mineral-silver",
                                "mineral-gold", "mineral-gems", "mineral-stone");
            case "H":
                return pickRandom("mineral-iron", "mineral-copper", "mineral-stone");
            case "F":
                return pickRandom("lumber-common", "lumber-rare", "herb-medicinal",
                                "food-game", "fur-common");
            case "P":
                return pickRandom("food-crops", "food-livestock", "herb-medicinal");
            case "R":
            case "W":
                return "food-fish";
            default:
                return null;
        }
    }
    
    /**
     * Create a resource
     */
    private void createResource(int x, int y, String resourceType) {
        String id = "res_" + resources.size();
        String coord = x + "," + y;
        
        Resource resource = new Resource();
        resource.setId(id);
        resource.setName(generateResourceName(resourceType));
        resource.setResourceType(resourceType);
        resource.setHexes(Collections.singletonList(coord));
        resource.setAbundance(selectAbundance());
        resource.setQuality(selectQuality());
        resource.setHarvestDc(10 + random.nextInt(11)); // DC 10-20
        resource.setRenewable(isResourceRenewable(resourceType));
        
        resources.put(id, resource);
    }
    
    /**
     * Generate resource name
     */
    private String generateResourceName(String resourceType) {
        String baseName = resourceType.replace("-", " ");
        baseName = baseName.substring(0, 1).toUpperCase() + baseName.substring(1);
        return baseName + " Deposit";
    }
    
    /**
     * Select resource abundance
     */
    private String selectAbundance() {
        double roll = random.nextDouble();
        if (roll < 0.05) return "rich";
        if (roll < 0.20) return "abundant";
        if (roll < 0.50) return "moderate";
        if (roll < 0.80) return "limited";
        return "scarce";
    }
    
    /**
     * Select resource quality
     */
    private String selectQuality() {
        double roll = random.nextDouble();
        if (roll < 0.05) return "legendary";
        if (roll < 0.15) return "masterwork";
        if (roll < 0.35) return "excellent";
        if (roll < 0.65) return "good";
        return "common";
    }
    
    /**
     * Check if resource type is renewable
     */
    private boolean isResourceRenewable(String resourceType) {
        return resourceType.startsWith("food-") || resourceType.startsWith("lumber-") ||
               resourceType.startsWith("herb-");
    }
    
    /**
     * Generate blockers at natural boundaries
     */
    private void generateBlockers() {
        // Mountain ranges can be blockers
        createMountainBlockers();
        
        // Rivers can be blockers without bridges
        createRiverBlockers();
    }
    
    /**
     * Create blockers for mountain ranges
     */
    private void createMountainBlockers() {
        Set<String> processedMountains = new HashSet<>();
        
        for (int y = 0; y < config.getHeight(); y++) {
            for (int x = 0; x < config.getWidth(); x++) {
                String terrain = terrainGen.getTerrainAt(x, y);
                String coord = x + "," + y;
                
                if (terrain.equals("M") && !processedMountains.contains(coord)) {
                    // Find contiguous mountain range
                    List<String> range = findContiguousMountains(x, y, processedMountains);
                    
                    if (range.size() >= 3) { // Only create blocker for significant ranges
                        String id = "block_" + blockers.size();
                        
                        Blocker blocker = new Blocker();
                        blocker.setId(id);
                        blocker.setName("Mountain Range");
                        blocker.setBlockerType("cliff");
                        blocker.setDescription("A towering mountain range blocking passage.");
                        blocker.setHexes(range);
                        blocker.setDirections(Arrays.asList("all"));
                        blocker.setSeverity("extreme");
                        blocker.setPassConditions(Arrays.asList("DC 20 Athletics check", "Find a pass"));
                        blocker.setBypassMethods(Arrays.asList("Mountain pass", "Fly", "Teleport"));
                        
                        blockers.put(id, blocker);
                    }
                }
            }
        }
    }
    
    /**
     * Find contiguous mountain hexes
     */
    private List<String> findContiguousMountains(int startX, int startY, Set<String> processed) {
        List<String> range = new ArrayList<>();
        Queue<int[]> queue = new LinkedList<>();
        queue.add(new int[]{startX, startY});
        
        while (!queue.isEmpty() && range.size() < 20) { // Limit size
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            String coord = x + "," + y;
            
            if (processed.contains(coord)) continue;
            
            String terrain = terrainGen.getTerrainAt(x, y);
            if (!terrain.equals("M")) continue;
            
            range.add(coord);
            processed.add(coord);
            
            // Add neighbors
            List<int[]> neighbors = getNeighbors(x, y);
            queue.addAll(neighbors);
        }
        
        return range;
    }
    
    /**
     * Create blockers for rivers
     */
    private void createRiverBlockers() {
        // Only some rivers are blockers (wide/deep ones)
        for (Map.Entry<String, List<String>> entry : hydrology.getRiverSystems().entrySet()) {
            List<String> riverPath = entry.getValue();
            
            if (riverPath.size() >= 5 && random.nextDouble() < 0.5) {
                String id = "block_" + blockers.size();
                
                Blocker blocker = new Blocker();
                blocker.setId(id);
                blocker.setName(nameGen.generateRiverName());
                blocker.setBlockerType("water-deep");
                blocker.setDescription("A deep river that must be crossed.");
                blocker.setHexes(riverPath);
                blocker.setDirections(Arrays.asList("all"));
                blocker.setSeverity("moderate");
                blocker.setPassConditions(Arrays.asList("DC 15 Athletics check", "Find a bridge or ford"));
                blocker.setBypassMethods(Arrays.asList("Bridge", "Ford", "Boat", "Swim"));
                
                blockers.put(id, blocker);
            }
        }
    }
    
    /**
     * Generate encounter tables for regions
     */
    private void generateEncounters() {
        for (RegionGenerator.GeneratedRegion region : regionGen.getRegions()) {
            String id = "enc_" + region.getId();
            
            EncounterTable table = new EncounterTable();
            table.setId(id);
            table.setHexes(region.getHexes());
            
            // Generate encounters based on terrain and danger level
            List<String> encounterList = generateEncounterList(region);
            table.setEncounters(encounterList);
            
            encounters.put(id, table);
        }
    }
    
    /**
     * Generate encounter list for a region
     */
    private List<String> generateEncounterList(RegionGenerator.GeneratedRegion region) {
        List<String> encounterList = new ArrayList<>();
        
        // Base encounters on terrain type
        switch (region.getTerrainType()) {
            case "M":
                encounterList.add("1-2: Mountain Giant");
                encounterList.add("3-4: Griffon");
                encounterList.add("5-6: Rock Troll");
                encounterList.add("7-8: Avalanche");
                encounterList.add("9-10: Dragon");
                break;
            case "F":
                encounterList.add("1-2: Wolf Pack");
                encounterList.add("3-4: Bandit Group");
                encounterList.add("5-6: Dryad");
                encounterList.add("7-8: Owlbear");
                encounterList.add("9-10: Treant");
                break;
            case "P":
                encounterList.add("1-2: Merchant Caravan");
                encounterList.add("3-4: Wild Horses");
                encounterList.add("5-6: Bandits");
                encounterList.add("7-8: Gnolls");
                encounterList.add("9-10: Traveling Knight");
                break;
            case "D":
                encounterList.add("1-2: Sandstorm");
                encounterList.add("3-4: Giant Scorpion");
                encounterList.add("5-6: Desert Nomads");
                encounterList.add("7-8: Blue Dragon");
                encounterList.add("9-10: Mummy");
                break;
            case "S":
                encounterList.add("1-2: Giant Frog");
                encounterList.add("3-4: Lizardfolk");
                encounterList.add("5-6: Hag");
                encounterList.add("7-8: Black Dragon");
                encounterList.add("9-10: Shambling Mound");
                break;
            case "J":
                encounterList.add("1-2: Giant Snake");
                encounterList.add("3-4: Yuan-ti");
                encounterList.add("5-6: Dinosaur");
                encounterList.add("7-8: Green Dragon");
                encounterList.add("9-10: Ape Colony");
                break;
            case "T":
                encounterList.add("1-2: Frost Giant");
                encounterList.add("3-4: Winter Wolf");
                encounterList.add("5-6: Yeti");
                encounterList.add("7-8: White Dragon");
                encounterList.add("9-10: Remorhaz");
                break;
            default:
                encounterList.add("1-2: Wild Animals");
                encounterList.add("3-4: Bandits");
                encounterList.add("5-6: Merchants");
                encounterList.add("7-8: Monsters");
                encounterList.add("9-10: Nothing");
        }
        
        // Modify based on danger level
        if (region.getDangerLevel() > 6) {
            encounterList.add("11-12: Deadly Creature");
        }
        
        return encounterList;
    }
    
    /**
     * Get hex neighbors
     */
    private List<int[]> getNeighbors(int x, int y) {
        List<int[]> neighbors = new ArrayList<>();
        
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
            if (nx >= 0 && nx < config.getWidth() && ny >= 0 && ny < config.getHeight()) {
                neighbors.add(new int[] {nx, ny});
            }
        }
        
        return neighbors;
    }
    
    private String pickRandom(String... options) {
        return options[random.nextInt(options.length)];
    }
    
    // Getters
    public Map<String, PointOfInterest> getPointsOfInterest() { return pointsOfInterest; }
    public Map<String, Resource> getResources() { return resources; }
    public Map<String, Blocker> getBlockers() { return blockers; }
    public Map<String, EncounterTable> getEncounters() { return encounters; }
}
