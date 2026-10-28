package ai.elthoria.grid;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.TerrainType;
import ai.elthoria.models.BiomeType;

import java.util.*;

/**
 * Generator for different biome types with specific terrain patterns.
 * Used to create varied environments beyond the standard dungeon.
 */
public class BiomeGenerator {
    private Random random;
    private long seed;
    private Map<String, Object> parameters;

    // Biome settings
    private BiomeType biomeType;
    private Map<String, TerrainType> terrainTypes;
    private String defaultFloorTerrainId;
    private String defaultWallTerrainId;
    private List<String> specialTerrainIds;

    /**
     * Creates a new biome generator.
     *
     * @param seed Random seed to use
     * @param biomeType Type of biome to generate
     * @param parameters Additional parameters
     */
    public BiomeGenerator(long seed, BiomeType biomeType, Map<String, Object> parameters) {
        this.seed = seed;
        this.random = new Random(seed);
        this.biomeType = biomeType;
        this.parameters = parameters != null ? parameters : new HashMap<>();
        this.terrainTypes = new HashMap<>();
        this.specialTerrainIds = new ArrayList<>();

        // Initialize terrain types
        initializeTerrainTypes();

        // Configure biome-specific settings
        configureBiome();
    }

    /**
     * Initialize all available terrain types.
     */
    private void initializeTerrainTypes() {
        // Basic terrain types (common across biomes)
        addTerrainType("stone_floor", '.', "Stone Floor", true, true, false, 1.0);
        addTerrainType("stone_wall", '#', "Stone Wall", false, false, false, 0.0);
        addTerrainType("shallow_water", '~', "Shallow Water", true, true, true, 2.0);
        addTerrainType("deep_water", 'W', "Deep Water", false, true, true, 0.0);
        addTerrainType("rubble", '^', "Rubble", true, true, false, 1.5);

        // Dungeon specific
        addTerrainType("wooden_floor", '_', "Wooden Floor", true, true, false, 1.0);
        addTerrainType("marble_floor", 'm', "Marble Floor", true, true, false, 0.8);
        addTerrainType("carpet", ',', "Carpet", true, true, false, 0.8);

        // Cave specific
        addTerrainType("cave_floor", '.', "Cave Floor", true, true, false, 1.2);
        addTerrainType("cave_wall", '#', "Cave Wall", false, false, false, 0.0);
        addTerrainType("stalagmite", 'A', "Stalagmite", false, true, false, 0.0);
        addTerrainType("underground_pool", '~', "Underground Pool", false, true, true, 0.0);
        addTerrainType("crystal_formation", '*', "Crystal Formation", false, true, false, 0.0);

        // Forest specific
        addTerrainType("grass", '"', "Grass", true, true, false, 1.0);
        addTerrainType("dense_grass", '%', "Dense Grass", true, true, false, 1.5);
        addTerrainType("tree", 'T', "Tree", false, false, false, 0.0);
        addTerrainType("bush", 'b', "Bush", true, false, false, 1.8);
        addTerrainType("fallen_tree", 'f', "Fallen Tree", true, false, false, 2.0);

        // Desert specific
        addTerrainType("sand", '.', "Sand", true, true, false, 1.5);
        addTerrainType("sandstone", '#', "Sandstone", false, false, false, 0.0);
        addTerrainType("dune", 'd', "Sand Dune", true, true, false, 2.0);
        addTerrainType("quicksand", 'q', "Quicksand", true, true, false, 4.0)
                .addEffect(TerrainType.TerrainEffect.SINKING);
        addTerrainType("cactus", 'c', "Cactus", false, true, false, 0.0)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);

        // Swamp specific
        addTerrainType("mud", '.', "Mud", true, true, false, 1.8);
        addTerrainType("swamp_water", '~', "Swamp Water", true, true, true, 2.5);
        addTerrainType("reed", 'r', "Reed", true, true, false, 1.2);
        addTerrainType("swamp_tree", 'T', "Swamp Tree", false, false, false, 0.0);

        // Volcanic specific
        addTerrainType("obsidian", '.', "Obsidian Floor", true, true, false, 1.0);
        addTerrainType("lava", 'L', "Lava", false, true, true, 0.0)
                .addEffect(TerrainType.TerrainEffect.BURNING);
        addTerrainType("steam_vent", 'v', "Steam Vent", true, true, false, 1.0)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);

        // Arctic specific
        addTerrainType("snow", '.', "Snow", true, true, false, 1.2);
        addTerrainType("ice", '_', "Ice", true, true, false, 0.5)
                .addEffect(TerrainType.TerrainEffect.SLIPPERY);
        addTerrainType("frozen_water", '=', "Frozen Water", true, true, false, 0.8)
                .addEffect(TerrainType.TerrainEffect.SLIPPERY);
        addTerrainType("thin_ice", '-', "Thin Ice", true, true, false, 0.7)
                .addEffect(TerrainType.TerrainEffect.SLIPPERY);

        // Jungle specific
        addTerrainType("jungle_floor", '.', "Jungle Floor", true, true, false, 1.3);
        addTerrainType("dense_vegetation", '%', "Dense Vegetation", true, false, false, 2.5);
        addTerrainType("jungle_tree", 'T', "Jungle Tree", false, false, false, 0.0);
        addTerrainType("vine_wall", '#', "Vine Wall", false, false, false, 0.0);
        addTerrainType("mosquito_swarm", 'z', "Mosquito Swarm", true, true, false, 1.5)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);
        addTerrainType("muddy_trail", '~', "Muddy Trail", true, true, false, 1.8);

        // Urban specific
        addTerrainType("cobblestone", '.', "Cobblestone Street", true, true, false, 1.0);
        addTerrainType("brick_wall", '#', "Brick Wall", false, false, false, 0.0);
        addTerrainType("wooden_wall", '|', "Wooden Wall", false, false, false, 0.0);
        addTerrainType("market_stall", 'S', "Market Stall", false, true, false, 0.0);
        addTerrainType("fountain", 'O', "Fountain", false, true, true, 0.0);
        addTerrainType("sewer_grate", 'G', "Sewer Grate", true, true, false, 1.2);
        addTerrainType("balcony", 'B', "Balcony", true, true, false, 1.0);
        addTerrainType("rooftop", 'R', "Rooftop", true, true, false, 1.0);

        // Coastal specific
        addTerrainType("beach_sand", '.', "Beach Sand", true, true, false, 1.3);
        addTerrainType("tidal_rock", '#', "Tidal Rock", false, false, false, 0.0);
        addTerrainType("tide_pool", '~', "Tide Pool", true, true, true, 1.5);
        addTerrainType("seaweed", 'w', "Seaweed", true, true, false, 1.4);
        addTerrainType("driftwood", 'f', "Driftwood", true, false, false, 1.8);
        addTerrainType("coral", 'c', "Coral", false, true, false, 0.0)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);
        addTerrainType("sea_cave_floor", '.', "Sea Cave Floor", true, true, false, 1.1);

        // Grassland / Plains specific
        addTerrainType("tall_grass", '"', "Tall Grass", true, false, false, 1.2);
        addTerrainType("short_grass", '.', "Short Grass", true, true, false, 1.0);
        addTerrainType("boulder", '#', "Boulder", false, false, false, 0.0);
        addTerrainType("wildflowers", ',', "Wildflowers", true, true, false, 1.0);
        addTerrainType("standing_stone", 'I', "Standing Stone", false, true, false, 0.0);
        addTerrainType("animal_burrow", 'o', "Animal Burrow", true, true, false, 1.5);
        addTerrainType("creek", '~', "Creek", true, true, true, 1.8);

        // Ruins specific
        addTerrainType("cracked_stone", '.', "Cracked Stone Floor", true, true, false, 1.2);
        addTerrainType("collapsed_wall", '^', "Collapsed Wall", true, false, false, 2.0);
        addTerrainType("ruined_wall", '#', "Ruined Wall", false, false, false, 0.0);
        addTerrainType("overgrown_floor", '"', "Overgrown Floor", true, true, false, 1.3);
        addTerrainType("crumbling_pillar", 'P', "Crumbling Pillar", false, true, false, 0.0);
        addTerrainType("ancient_mosaic", 'm', "Ancient Mosaic", true, true, false, 0.8);

        // Sewer specific
        addTerrainType("sewer_stone", '.', "Sewer Stone", true, true, false, 1.0);
        addTerrainType("sewer_wall", '#', "Sewer Wall", false, false, false, 0.0);
        addTerrainType("sewer_water", '~', "Sewer Water", true, true, true, 2.0);
        addTerrainType("sewer_gunk", 'g', "Sewer Gunk", true, true, false, 2.0)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);
        addTerrainType("drain_pipe", 'D', "Drain Pipe", true, true, false, 1.0);
        addTerrainType("sewer_ledge", '_', "Sewer Ledge", true, true, false, 1.0);

        // Ship specific
        addTerrainType("wooden_deck", '.', "Wooden Deck", true, true, false, 1.0);
        addTerrainType("ship_hull", '#', "Ship Hull", false, false, false, 0.0);
        addTerrainType("mast", 'I', "Mast", false, true, false, 0.0);
        addTerrainType("cargo", 'C', "Cargo", false, true, false, 0.0);
        addTerrainType("rigging", 'r', "Rigging", true, true, false, 2.0);
        addTerrainType("hatch", 'H', "Hatch", true, true, false, 1.0);
        addTerrainType("railing", '-', "Railing", true, true, false, 1.2);

        // Planar specific
        addTerrainType("void_floor", '.', "Void Floor", true, true, false, 1.0);
        addTerrainType("void_wall", '#', "Void Wall", false, false, false, 0.0);
        addTerrainType("energy_stream", '~', "Energy Stream", true, true, true, 0.5)
                .addEffect(TerrainType.TerrainEffect.HASTE);
        addTerrainType("floating_rock", 'F', "Floating Rock", true, true, false, 1.0);
        addTerrainType("portal_residue", '*', "Portal Residue", true, true, false, 1.0)
                .addEffect(TerrainType.TerrainEffect.CURSED);
        addTerrainType("astral_mist", 'a', "Astral Mist", true, false, false, 1.5);
        addTerrainType("crystallized_chaos", 'X', "Crystallized Chaos", false, true, false, 0.0)
                .addEffect(TerrainType.TerrainEffect.DAMAGE);

        // More specialized terrains can be added based on parameters
        if (getBoolParam("enable_special_terrains", true)) {
            addTerrainType("chasm", 'V', "Chasm", false, true, false, 0.0);
            addTerrainType("magical_floor", 'M', "Magical Floor", true, true, false, 0.5)
                    .addEffect(TerrainType.TerrainEffect.HASTE);
            addTerrainType("blessed_ground", 'B', "Blessed Ground", true, true, false, 0.8)
                    .addEffect(TerrainType.TerrainEffect.BLESSED);
            addTerrainType("cursed_ground", 'C', "Cursed Ground", true, true, false, 1.5)
                    .addEffect(TerrainType.TerrainEffect.CURSED);
        }
    }

    /**
     * Configure settings specific to the selected biome.
     */
    private void configureBiome() {
        switch (biomeType) {
            case DUNGEON:
                defaultFloorTerrainId = "stone_floor";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = Arrays.asList("carpet", "marble_floor", "wooden_floor");
                break;

            case CAVE:
                defaultFloorTerrainId = "cave_floor";
                defaultWallTerrainId = "cave_wall";
                specialTerrainIds = Arrays.asList("stalagmite", "underground_pool", "crystal_formation", "rubble");
                break;

            case FOREST:
                defaultFloorTerrainId = "grass";
                defaultWallTerrainId = "tree";
                specialTerrainIds = Arrays.asList("dense_grass", "bush", "fallen_tree", "shallow_water");
                break;

            case DESERT:
                defaultFloorTerrainId = "sand";
                defaultWallTerrainId = "sandstone";
                specialTerrainIds = Arrays.asList("dune", "cactus", "quicksand");
                break;

            case SWAMP:
                defaultFloorTerrainId = "mud";
                defaultWallTerrainId = "swamp_tree";
                specialTerrainIds = Arrays.asList("swamp_water", "reed", "deep_water");
                break;

            case VOLCANIC:
                defaultFloorTerrainId = "obsidian";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = Arrays.asList("lava", "steam_vent", "rubble");
                break;

            case ARCTIC:
                defaultFloorTerrainId = "snow";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = Arrays.asList("ice", "frozen_water", "thin_ice");
                break;

            case UNDERWATER:
                defaultFloorTerrainId = "shallow_water";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = Arrays.asList("deep_water", "rubble");
                break;

            case MOUNTAIN:
                defaultFloorTerrainId = "stone_floor";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = Arrays.asList("rubble", "chasm", "shallow_water");
                break;

            case JUNGLE:
                defaultFloorTerrainId = "jungle_floor";
                defaultWallTerrainId = "jungle_tree";
                specialTerrainIds = Arrays.asList("dense_vegetation", "vine_wall", "muddy_trail", "mosquito_swarm", "shallow_water");
                break;

            case URBAN:
                defaultFloorTerrainId = "cobblestone";
                defaultWallTerrainId = "brick_wall";
                specialTerrainIds = Arrays.asList("wooden_wall", "market_stall", "fountain", "sewer_grate", "balcony", "rooftop");
                break;

            case COASTAL:
                defaultFloorTerrainId = "beach_sand";
                defaultWallTerrainId = "tidal_rock";
                specialTerrainIds = Arrays.asList("tide_pool", "seaweed", "driftwood", "coral", "shallow_water", "sea_cave_floor");
                break;

            case GRASSLAND:
                defaultFloorTerrainId = "short_grass";
                defaultWallTerrainId = "boulder";
                specialTerrainIds = Arrays.asList("tall_grass", "wildflowers", "standing_stone", "animal_burrow", "creek");
                break;

            case RUINS:
                defaultFloorTerrainId = "cracked_stone";
                defaultWallTerrainId = "ruined_wall";
                specialTerrainIds = Arrays.asList("collapsed_wall", "overgrown_floor", "crumbling_pillar", "ancient_mosaic", "rubble");
                break;

            case SEWER:
                defaultFloorTerrainId = "sewer_stone";
                defaultWallTerrainId = "sewer_wall";
                specialTerrainIds = Arrays.asList("sewer_water", "sewer_gunk", "drain_pipe", "sewer_ledge");
                break;

            case SHIP:
                defaultFloorTerrainId = "wooden_deck";
                defaultWallTerrainId = "ship_hull";
                specialTerrainIds = Arrays.asList("mast", "cargo", "rigging", "hatch", "railing");
                break;

            case PLANAR:
                defaultFloorTerrainId = "void_floor";
                defaultWallTerrainId = "void_wall";
                specialTerrainIds = Arrays.asList("energy_stream", "floating_rock", "portal_residue", "astral_mist", "crystallized_chaos");
                break;

            default:
                // Use dungeon defaults
                defaultFloorTerrainId = "stone_floor";
                defaultWallTerrainId = "stone_wall";
                specialTerrainIds = new ArrayList<>();
                break;
        }

        // Allow override from parameters
        if (parameters.containsKey("defaultFloorTerrain")) {
            String paramFloor = (String) parameters.get("defaultFloorTerrain");
            if (terrainTypes.containsKey(paramFloor)) {
                defaultFloorTerrainId = paramFloor;
            }
        }

        if (parameters.containsKey("defaultWallTerrain")) {
            String paramWall = (String) parameters.get("defaultWallTerrain");
            if (terrainTypes.containsKey(paramWall)) {
                defaultWallTerrainId = paramWall;
            }
        }

        if (parameters.containsKey("specialTerrains")) {
            Object specialTerrains = parameters.get("specialTerrains");
            if (specialTerrains instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> terrainList = (List<String>) specialTerrains;
                specialTerrainIds = terrainList;
            }
        }
    }

    /**
     * Add a terrain type to the available types.
     *
     * @param id ID for the terrain
     * @param symbol Character representation
     * @param name Human-readable name
     * @param walkable Whether entities can walk through it
     * @param transparent Whether line of sight passes through it
     * @param liquid Whether it's a liquid
     * @param movementCost Movement cost (1.0 = normal cost)
     * @return The created terrain type for method chaining
     */
    private TerrainType addTerrainType(String id, char symbol, String name,
                                       boolean walkable, boolean transparent,
                                       boolean liquid, double movementCost) {
        TerrainType terrain = new TerrainType(id, symbol, name);
        terrain.setWalkable(walkable);
        terrain.setTransparent(transparent);
        terrain.setLiquid(liquid);
        terrain.setMovementCost(movementCost);
        terrainTypes.put(id, terrain);
        return terrain;
    }

    /**
     * Apply terrains to a grid according to biome rules.
     *
     * @param grid The grid to modify
     * @param cells The cell array (will be modified)
     */
    public void applyTerrainToGrid(Grid grid, char[][] cells) {
        if (grid == null || cells == null) return;

        // Start by applying the default terrain mapping
        applyDefaultTerrains(grid, cells);

        // Then add special terrain features based on biome type
        addSpecialTerrainFeatures(grid, cells);

        // Apply room-specific terrain (e.g., marble in throne rooms)
        applyRoomSpecificTerrains(grid, cells);

        // Ensure grid's terrain types are properly set
        grid.setTerrainTypes(new HashMap<>(terrainTypes));
    }

    /**
     * Maps basic cell types to appropriate terrain for this biome.
     */
    private void applyDefaultTerrains(Grid grid, char[][] cells) {
        Map<Position, String> terrainMap = new HashMap<>();

        // Get default terrain types
        TerrainType floorTerrain = terrainTypes.get(defaultFloorTerrainId);
        TerrainType wallTerrain = terrainTypes.get(defaultWallTerrainId);

        if (floorTerrain == null || wallTerrain == null) {
            // Fallback to basic types if defaults not found
            floorTerrain = terrainTypes.get("stone_floor");
            wallTerrain = terrainTypes.get("stone_wall");
        }

        // Map cells to terrain IDs
        for (int y = 0; y < cells.length; y++) {
            for (int x = 0; x < cells[y].length; x++) {
                Position pos = new Position(x, y);
                String terrainId;

                switch (cells[y][x]) {
                    case '.': // Basic floor
                        terrainId = floorTerrain.getId();
                        cells[y][x] = floorTerrain.getSymbol(); // Update cell symbol
                        break;

                    case '#': // Basic wall
                        terrainId = wallTerrain.getId();
                        cells[y][x] = wallTerrain.getSymbol(); // Update cell symbol
                        break;

                    case '~': // Water
                        terrainId = biomeType == BiomeType.SWAMP ? "swamp_water" :
                                biomeType == BiomeType.UNDERWATER ? "deep_water" : "shallow_water";
                        cells[y][x] = terrainTypes.get(terrainId).getSymbol();
                        break;

                    case '^': // Rubble
                        terrainId = "rubble";
                        // Keep symbol unchanged
                        break;

                    default:
                        // Leave unchanged
                        continue;
                }

                terrainMap.put(pos, terrainId);
            }
        }

        grid.setTerrainMap(terrainMap);
    }

    /**
     * Add special terrain features based on biome type.
     */
    private void addSpecialTerrainFeatures(Grid grid, char[][] cells) {
        // Skip if no special terrains or not enabled
        if (specialTerrainIds.isEmpty() || !getBoolParam("enableSpecialTerrains", true)) {
            return;
        }

        Map<Position, String> terrainMap = grid.getTerrainMap();
        if (terrainMap == null) {
            terrainMap = new HashMap<>();
            grid.setTerrainMap(terrainMap);
        }

        // Add biome-specific features
        switch (biomeType) {
            case CAVE:
                addCaveSpecialFeatures(grid, cells, terrainMap);
                break;

            case FOREST:
                addForestSpecialFeatures(grid, cells, terrainMap);
                break;

            case DESERT:
                addDesertSpecialFeatures(grid, cells, terrainMap);
                break;

            case SWAMP:
                addSwampSpecialFeatures(grid, cells, terrainMap);
                break;

            case VOLCANIC:
                addVolcanicSpecialFeatures(grid, cells, terrainMap);
                break;

            case ARCTIC:
                addArcticSpecialFeatures(grid, cells, terrainMap);
                break;

            default:
                // Add generic special features for other biomes
                addGenericSpecialFeatures(grid, cells, terrainMap);
                break;
        }
    }

    /**
     * Add cave-specific terrain features like stalagmites and pools.
     */
    private void addCaveSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int height = cells.length;
        int width = cells[0].length;

        // Try to place underground pools (small clusters of water)
        int poolCount = getIntParam("poolCount", 2);
        for (int i = 0; i < poolCount; i++) {
            // Find a valid starting point
            int startX = random.nextInt(width - 4) + 2; // Avoid edges
            int startY = random.nextInt(height - 4) + 2;

            // Skip if not a floor tile
            if (cells[startY][startX] != terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                continue;
            }

            // Create a small pool (blob of water tiles)
            int poolSize = random.nextInt(5) + 3; // 3-7 tiles
            char poolSymbol = terrainTypes.get("underground_pool").getSymbol();

            // Simple blob algorithm
            List<Position> poolPositions = new ArrayList<>();
            poolPositions.add(new Position(startX, startY));

            for (int j = 0; j < poolSize; j++) {
                if (poolPositions.isEmpty()) break;

                // Pick a random existing pool tile
                int idx = random.nextInt(poolPositions.size());
                Position pos = poolPositions.get(idx);

                // Try to expand in random direction
                int dx = random.nextInt(3) - 1; // -1, 0, 1
                int dy = random.nextInt(3) - 1;
                int nx = pos.getX() + dx;
                int ny = pos.getY() + dy;

                // Check bounds and if it's a floor tile
                if (nx > 0 && nx < width - 1 && ny > 0 && ny < height - 1 &&
                        cells[ny][nx] == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                    // Convert to pool
                    cells[ny][nx] = poolSymbol;
                    terrainMap.put(new Position(nx, ny), "underground_pool");
                    poolPositions.add(new Position(nx, ny));
                }
            }
        }

        // Add stalagmites (individual rock formations)
        int stalagmiteCount = getIntParam("stalagmiteCount", 5);
        placeSingleTileFeatures(grid, cells, terrainMap, "stalagmite", stalagmiteCount);

        // Add crystal formations (valuable, rare features)
        int crystalCount = getIntParam("crystalCount", 2);
        placeSingleTileFeatures(grid, cells, terrainMap, "crystal_formation", crystalCount);
    }

    /**
     * Add forest-specific features like dense grass patches and bushes.
     */
    private void addForestSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        // Add dense grass patches
        int patchCount = getIntParam("denseGrassPatchCount", 3);
        for (int i = 0; i < patchCount; i++) {
            // Small patches of denser grass/underbrush
            placeTerrainPatch(grid, cells, terrainMap, "dense_grass", 5, 10);
        }

        // Add bushes (individual)
        int bushCount = getIntParam("bushCount", 8);
        placeSingleTileFeatures(grid, cells, terrainMap, "bush", bushCount);

        // Add fallen trees (1-2 tile long obstacles)
        int fallenTreeCount = getIntParam("fallenTreeCount", 2);
        for (int i = 0; i < fallenTreeCount; i++) {
            placeLinearFeature(grid, cells, terrainMap, "fallen_tree", 1, 2);
        }
    }

    /**
     * Apply desert-specific features like sand dunes and cacti.
     */
    private void addDesertSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        // Add sand dunes (elevated sand areas)
        int duneCount = getIntParam("duneCount", 3);
        for (int i = 0; i < duneCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "dune", 4, 8);
        }

        // Add cacti (individual hazardous plants)
        int cactusCount = getIntParam("cactusCount", 6);
        placeSingleTileFeatures(grid, cells, terrainMap, "cactus", cactusCount);

        // Add quicksand (dangerous terrain)
        int quicksandCount = getIntParam("quicksandCount", 2);
        for (int i = 0; i < quicksandCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "quicksand", 2, 5);
        }
    }

    /**
     * Create swamp features like water patches and reeds.
     */
    private void addSwampSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        // Add swamp water patches
        int swampWaterCount = getIntParam("swampWaterCount", 3);
        for (int i = 0; i < swampWaterCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "swamp_water", 4, 10);
        }

        // Add reeds (often in or near water)
        int reedCount = getIntParam("reedCount", 8);
        placeSingleTileFeatures(grid, cells, terrainMap, "reed", reedCount);
    }

    /**
     * Create volcanic features like lava pools and steam vents.
     */
    private void addVolcanicSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int height = cells.length;
        int width = cells[0].length;

        // Add lava pools (dangerous terrain)
        int lavaPoolCount = getIntParam("lavaPoolCount", 2);
        for (int i = 0; i < lavaPoolCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "lava", 3, 7);
        }

        // Add steam vents (hazards)
        int steamVentCount = getIntParam("steamVentCount", 4);
        placeSingleTileFeatures(grid, cells, terrainMap, "steam_vent", steamVentCount);
    }

    /**
     * Create arctic features like ice patches and thin ice.
     */
    private void addArcticSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        // Add ice patches (slippery terrain)
        int icePatchCount = getIntParam("icePatchCount", 3);
        for (int i = 0; i < icePatchCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "ice", 3, 8);
        }

        // Add frozen water patches
        int frozenWaterCount = getIntParam("frozenWaterCount", 2);
        for (int i = 0; i < frozenWaterCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "frozen_water", 4, 9);
        }

        // Add thin ice (dangerous spots)
        int thinIceCount = getIntParam("thinIceCount", 3);
        placeSingleTileFeatures(grid, cells, terrainMap, "thin_ice", thinIceCount);
    }

    /**
     * Add generic special terrain features applicable to most biomes.
     */
    private void addGenericSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        // Add random special terrains
        for (String terrainId : specialTerrainIds) {
            if (terrainTypes.containsKey(terrainId)) {
                TerrainType terrain = terrainTypes.get(terrainId);

                // Determine if this terrain appears in patches or as single tiles
                boolean isPatch = terrain.isWalkable() &&
                        !terrain.getPropertyOrDefault("single_tile", false).equals(true);

                int count = random.nextInt(3) + 1; // 1-3 instances

                if (isPatch) {
                    for (int i = 0; i < count; i++) {
                        placeTerrainPatch(grid, cells, terrainMap, terrainId, 3, 7);
                    }
                } else {
                    placeSingleTileFeatures(grid, cells, terrainMap, terrainId, count);
                }
            }
        }
    }

    /**
     * Apply room-specific terrains based on room purpose/type.
     */
    private void applyRoomSpecificTerrains(Grid grid, char[][] cells) {
        // Skip if no rooms defined
        if (grid.getRooms() == null || grid.getRooms().isEmpty()) {
            return;
        }

        Map<Position, String> terrainMap = grid.getTerrainMap();

        for (Room room : grid.getRooms().values()) {
            // Get room properties
            String roomType = "generic";
            if (room.getProperties() != null && room.getProperties().containsKey("type")) {
                roomType = room.getProperties().get("type").toString();
            }

            // Determine appropriate floor type for this room
            String floorTerrainId = getFloorTerrainForRoomType(roomType);

            // Apply floor terrain to room positions
            if (floorTerrainId != null && terrainTypes.containsKey(floorTerrainId)) {
                TerrainType floorTerrain = terrainTypes.get(floorTerrainId);

                for (Position pos : room.getPositions()) {
                    // Only apply to current floor positions
                    char currentCell = cells[pos.getY()][pos.getX()];
                    if (currentCell == '.' || currentCell == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                        cells[pos.getY()][pos.getX()] = floorTerrain.getSymbol();
                        terrainMap.put(pos, floorTerrainId);
                    }
                }
            }
        }
    }

    /**
     * Get appropriate floor terrain ID for a room type.
     */
    private String getFloorTerrainForRoomType(String roomType) {
        switch (roomType.toLowerCase()) {
            case "throne":
            case "temple":
                return "marble_floor";

            case "bedroom":
            case "barracks":
            case "hall":
            case "dining":
                return "wooden_floor";

            case "library":
            case "study":
                return "carpet";

            default:
                return defaultFloorTerrainId;
        }
    }

    /**
     * Place a patch of terrain of specific type.
     */
    private void placeTerrainPatch(Grid grid, char[][] cells, Map<Position, String> terrainMap,
                                   String terrainId, int minSize, int maxSize) {
        if (!terrainTypes.containsKey(terrainId)) return;

        TerrainType terrain = terrainTypes.get(terrainId);
        int height = cells.length;
        int width = cells[0].length;

        // Find a valid starting point
        int attempts = 0;
        int startX = -1, startY = -1;

        while (attempts < 10) {
            startX = random.nextInt(width - 4) + 2; // Avoid edges
            startY = random.nextInt(height - 4) + 2;

            // Check if this is a valid location (current floor terrain)
            if (cells[startY][startX] == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                break;
            }

            attempts++;
        }

        if (attempts >= 10) return; // Couldn't find a valid location

        // Determine patch size
        int patchSize = minSize + random.nextInt(maxSize - minSize + 1);

        // Create the patch using a flood fill approach
        List<Position> patchCells = new ArrayList<>();
        patchCells.add(new Position(startX, startY));

        // Track tiles we've already processed
        boolean[][] processed = new boolean[height][width];
        processed[startY][startX] = true;

        // Apply initial terrain at start position
        cells[startY][startX] = terrain.getSymbol();
        terrainMap.put(new Position(startX, startY), terrainId);

        // Expand outward until we've reached the desired size
        int currentSize = 1;
        while (currentSize < patchSize && !patchCells.isEmpty()) {
            // Get a random cell from our list
            int index = random.nextInt(patchCells.size());
            Position current = patchCells.get(index);

            // Try to expand in a random direction
            int[] dx = {-1, 0, 1, 0}; // 4-way connectivity
            int[] dy = {0, 1, 0, -1};

            int dir = random.nextInt(4);
            int nx = current.getX() + dx[dir];
            int ny = current.getY() + dy[dir];

            // Check if valid
            if (nx > 0 && nx < width - 1 && ny > 0 && ny < height - 1 && !processed[ny][nx]) {
                processed[ny][nx] = true;

                // Only expand onto floor tiles
                if (cells[ny][nx] == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                    // Apply terrain
                    cells[ny][nx] = terrain.getSymbol();
                    terrainMap.put(new Position(nx, ny), terrainId);
                    patchCells.add(new Position(nx, ny));
                    currentSize++;
                }
            }

            // Remove current cell from list if we've tried all directions
            if (random.nextDouble() < 0.3) { // 30% chance to remove regardless, to create more natural shapes
                patchCells.remove(index);
            }
        }
    }

    /**
     * Place single-tile terrain features.
     */
    private void placeSingleTileFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap,
                                         String terrainId, int count) {
        if (!terrainTypes.containsKey(terrainId)) return;

        TerrainType terrain = terrainTypes.get(terrainId);
        int height = cells.length;
        int width = cells[0].length;

        int placed = 0;
        int attempts = 0;

        while (placed < count && attempts < count * 3) {
            attempts++;

            // Pick a random location
            int x = random.nextInt(width - 4) + 2; // Avoid edges
            int y = random.nextInt(height - 4) + 2;

            // Check if this is a valid floor tile
            if (cells[y][x] != terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                continue;
            }

            // Check if there are too many other features nearby
            boolean tooClose = false;
            for (int nx = x - 2; nx <= x + 2; nx++) {
                for (int ny = y - 2; ny <= y + 2; ny++) {
                    if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                        // Skip checking the tile itself
                        if (nx == x && ny == y) continue;

                        // Check if already has a special terrain
                        if (cells[ny][nx] != terrainTypes.get(defaultFloorTerrainId).getSymbol() &&
                                cells[ny][nx] != '#') { // Also exclude walls
                            tooClose = true;
                            break;
                        }
                    }
                }
                if (tooClose) break;
            }

            if (tooClose) continue;

            // Place the feature
            cells[y][x] = terrain.getSymbol();
            terrainMap.put(new Position(x, y), terrainId);
            placed++;
        }
    }

    /**
     * Place a linear terrain feature like a fallen tree or crevice.
     */
    private void placeLinearFeature(Grid grid, char[][] cells, Map<Position, String> terrainMap,
                                    String terrainId, int minLength, int maxLength) {
        if (!terrainTypes.containsKey(terrainId)) return;

        TerrainType terrain = terrainTypes.get(terrainId);
        int height = cells.length;
        int width = cells[0].length;

        // Find a valid starting point
        int attempts = 0;
        int startX = -1, startY = -1;

        while (attempts < 10) {
            startX = random.nextInt(width - 4) + 2; // Avoid edges
            startY = random.nextInt(height - 4) + 2;

            // Check if this is a valid location (current floor terrain)
            if (cells[startY][startX] == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                break;
            }

            attempts++;
        }

        if (attempts >= 10) return; // Couldn't find a valid location

        // Determine length
        int length = minLength + random.nextInt(maxLength - minLength + 1);

        // Pick a random direction
        int dir = random.nextInt(4);
        int[] dx = {1, 0, -1, 0}; // Right, Down, Left, Up
        int[] dy = {0, 1, 0, -1};

        // Place linear feature
        for (int i = 0; i < length; i++) {
            int x = startX + dx[dir] * i;
            int y = startY + dy[dir] * i;

            // Check bounds
            if (x < 0 || x >= width || y < 0 || y >= height) break;

            // Only place on floor tiles
            if (cells[y][x] != terrainTypes.get(defaultFloorTerrainId).getSymbol()) break;

            // Place terrain
            cells[y][x] = terrain.getSymbol();
            terrainMap.put(new Position(x, y), terrainId);
        }
    }

    /**
     * Get an integer parameter with default.
     */
    private int getIntParam(String key, int defaultValue) {
        if (parameters.containsKey(key)) {
            Object value = parameters.get(key);
            if (value instanceof Number) {
                return ((Number) value).intValue();
            } else if (value instanceof String) {
                try {
                    return Integer.parseInt((String) value);
                } catch (NumberFormatException e) {
                    // Ignore error, return default
                }
            }
        }
        return defaultValue;
    }

    /**
     * Get a boolean parameter with default.
     */
    private boolean getBoolParam(String key, boolean defaultValue) {
        if (parameters.containsKey(key)) {
            Object value = parameters.get(key);
            if (value instanceof Boolean) {
                return (Boolean) value;
            } else if (value instanceof String) {
                // Handle "true"/"false" strings case-insensitively
                return Boolean.parseBoolean((String) value);
            }
        }
        return defaultValue;
    }

    /**
     * Get a double parameter with default.
     */
    private double getDoubleParam(String key, double defaultValue) {
        if (parameters.containsKey(key)) {
            Object value = parameters.get(key);
            if (value instanceof Number) {
                return ((Number) value).doubleValue();
            } else if (value instanceof String) {
                try {
                    return Double.parseDouble((String) value);
                } catch (NumberFormatException e) {
                    // Ignore error, return default
                }
            }
        }
        return defaultValue;
    }

    /**
     * Get the terrain types map.
     *
     * @return Map of terrain type IDs to their definitions
     */
    public Map<String, TerrainType> getTerrainTypes() {
        return terrainTypes;
    }

    /**
     * Get the default floor terrain ID.
     *
     * @return Default floor terrain ID for this biome
     */
    public String getDefaultFloorTerrainId() {
        return defaultFloorTerrainId;
    }

    /**
     * Get the default wall terrain ID.
     *
     * @return Default wall terrain ID for this biome
     */
    public String getDefaultWallTerrainId() {
        return defaultWallTerrainId;
    }

    /**
     * Get the special terrain IDs for this biome.
     *
     * @return List of special terrain IDs
     */
    public List<String> getSpecialTerrainIds() {
        return specialTerrainIds;
    }

    /**
     * Get the biome type.
     *
     * @return The current biome type
     */
    public BiomeType getBiomeType() {
        return biomeType;
    }
}