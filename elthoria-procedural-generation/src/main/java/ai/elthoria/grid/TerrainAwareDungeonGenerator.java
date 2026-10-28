package ai.elthoria.grid;

import ai.elthoria.models.BiomeType;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.model.*;

import java.util.*;

/**
 * Extending DefaultDungeonGenerator with terrain support.
 * This class adds biome-specific terrain features and room templates to the generated dungeons.
 */
public class TerrainAwareDungeonGenerator extends DefaultDungeonGenerator {
    private BiomeGenerator biomeGenerator;
    private BiomeType biomeType;
    private Map<String, TerrainType> terrainTypes;
    private String defaultFloorTerrainId = "stone_floor";
    private String defaultWallTerrainId = "stone_wall";
    private List<String> specialTerrainIds = new ArrayList<>();

    /**
     * Constructor with added biome support.
     *
     * @param width Width of the dungeon
     * @param height Height of the dungeon
     * @param seed Random seed for generation
     * @param parameters Additional generation parameters
     */
    public TerrainAwareDungeonGenerator(int width, int height, long seed, Map<String, Object> parameters) {
        super(width, height, seed, parameters);

        // Determine biome type from parameters
        String biomeParam = (String) parameters.getOrDefault("biomeType", "dungeon");
        this.biomeType = BiomeType.fromString(biomeParam);

        // Create biome generator
        this.biomeGenerator = new BiomeGenerator(seed, biomeType, parameters);

        // Initialize terrain types
        this.terrainTypes = this.biomeGenerator.getTerrainTypes();
    }

    @Override
    public Grid generate() {
        // Generate the base grid using the parent implementation
        Grid grid = super.generate();

        // Apply terrain features based on biome
        applyBiomeTerrainFeatures(grid);

        return grid;
    }

    /**
     * Apply biome-specific terrain to the generated grid.
     */
    private void applyBiomeTerrainFeatures(Grid grid) {
        // Apply terrain based on biome
        char[][] cells = grid.getCellsArray();
        if (cells == null) return;

        // Apply default terrain mapping
        applyDefaultTerrains(grid, cells);

        // Apply special terrain features
        applySpecialTerrainFeatures(grid, cells);

        // Apply room-specific terrain
        applyRoomSpecificTerrains(grid, cells);

        // Update the grid with modified cells
        grid.setCellsArray(cells);
    }

    /**
     * Apply default terrain types to basic cells.
     */
    private void applyDefaultTerrains(Grid grid, char[][] cells) {
        Map<Position, String> terrainMap = new HashMap<>();

        // Get default terrain types
        TerrainType floorTerrain = terrainTypes.get(defaultFloorTerrainId);
        TerrainType wallTerrain = terrainTypes.get(defaultWallTerrainId);

        if (floorTerrain == null || wallTerrain == null) {
            // Fallback to basic types
            System.err.println("Default terrain types not found, using fallback values");
            return;
        }

        // Map cells to terrain IDs
        for (int y = 0; y < cells.length; y++) {
            for (int x = 0; x < cells[y].length; x++) {
                Position pos = new Position(x, y);
                String terrainId = null;

                switch (cells[y][x]) {
                    case '.': // Basic floor
                        terrainId = floorTerrain.getId();
                        cells[y][x] = floorTerrain.getSymbol();
                        break;

                    case '#': // Basic wall
                        terrainId = wallTerrain.getId();
                        cells[y][x] = wallTerrain.getSymbol();
                        break;

                    default:
                        // Leave unchanged for now
                        continue;
                }

                if (terrainId != null) {
                    terrainMap.put(pos, terrainId);
                }
            }
        }

        // Add terrain map to grid
        Map<Position, String> existingMap = grid.getTerrainMap();
        if (existingMap != null && !existingMap.isEmpty()) {
            existingMap.putAll(terrainMap);
        } else {
            grid.setTerrainMap(terrainMap);
        }

        // Add terrain types to grid
        grid.setTerrainTypes(terrainTypes);
    }

    /**
     * Apply special terrain features based on biome.
     */
    private void applySpecialTerrainFeatures(Grid grid, char[][] cells) {
        // Add terrain features based on biome type
        Map<Position, String> terrainMap = grid.getTerrainMap();
        if (terrainMap == null) {
            terrainMap = new HashMap<>();
            grid.setTerrainMap(terrainMap);
        }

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
                // Add general dungeon features
                addGenericSpecialFeatures(grid, cells, terrainMap);
                break;
        }
    }

    /**
     * Apply terrain specific to each room's function.
     */
    private void applyRoomSpecificTerrains(Grid grid, char[][] cells) {
        // Skip if no rooms defined
        Map<String, Room> rooms = grid.getRooms();
        if (rooms == null || rooms.isEmpty()) {
            return;
        }

        Map<String, Object> gridProps = grid.getProperties();
        @SuppressWarnings("unchecked")
        Map<String, RoomTemplate> templates = gridProps != null ?
                (Map<String, RoomTemplate>) gridProps.get("roomTemplates") : null;

        if (templates == null || templates.isEmpty()) {
            templates = getRoomTemplatesForBiome(biomeType);
            grid.setProperty("roomTemplates", templates);
        }

        Map<Position, String> terrainMap = grid.getTerrainMap();
        if (terrainMap == null) {
            terrainMap = new HashMap<>();
            grid.setTerrainMap(terrainMap);
        }

        // Apply templates to rooms
        for (Room room : rooms.values()) {
            if (room == null) continue;

            Map<String, String> roomProps = room.getProperties();
            if (roomProps == null) {
                roomProps = new HashMap<>();
                room.setProperties(roomProps);
            }

            // Check if room already has a template
            String templateId = (String) roomProps.get("template");
            if (templateId == null) {
                // Assign a template based on room attributes
                templateId = selectTemplateForRoom(room, templates);
                roomProps.put("template", templateId);
            }

            // Apply template to room
            if (templateId != null && templates.containsKey(templateId)) {
                RoomTemplate template = templates.get(templateId);
                applyTemplateToRoom(room, template, cells, terrainMap);
            }
        }
    }

    /**
     * Add cave-specific features like stalagmites and pools.
     */
    private void addCaveSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int poolCount = getIntParam("poolCount", 2);
        for (int i = 0; i < poolCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "underground_pool", 3, 7);
        }

        int stalagmiteCount = getIntParam("stalagmiteCount", 5);
        placeSingleTileFeatures(grid, cells, terrainMap, "stalagmite", stalagmiteCount);

        int crystalCount = getIntParam("crystalCount", 2);
        placeSingleTileFeatures(grid, cells, terrainMap, "crystal_formation", crystalCount);
    }

    /**
     * Add forest-specific features like dense grass and bushes.
     */
    private void addForestSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int denseGrassCount = getIntParam("denseGrassPatchCount", 3);
        for (int i = 0; i < denseGrassCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "dense_grass", 5, 10);
        }

        int bushCount = getIntParam("bushCount", 8);
        placeSingleTileFeatures(grid, cells, terrainMap, "bush", bushCount);

        int fallenTreeCount = getIntParam("fallenTreeCount", 2);
        for (int i = 0; i < fallenTreeCount; i++) {
            placeLinearFeature(grid, cells, terrainMap, "fallen_tree", 1, 2);
        }
    }

    /**
     * Add desert-specific features like sand dunes and cacti.
     */
    private void addDesertSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int duneCount = getIntParam("duneCount", 3);
        for (int i = 0; i < duneCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "dune", 4, 8);
        }

        int cactusCount = getIntParam("cactusCount", 6);
        placeSingleTileFeatures(grid, cells, terrainMap, "cactus", cactusCount);

        int quicksandCount = getIntParam("quicksandCount", 2);
        for (int i = 0; i < quicksandCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "quicksand", 2, 5);
        }
    }

    /**
     * Add swamp features like water patches and reeds.
     */
    private void addSwampSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int swampWaterCount = getIntParam("swampWaterCount", 3);
        for (int i = 0; i < swampWaterCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "swamp_water", 4, 10);
        }

        int reedCount = getIntParam("reedCount", 8);
        placeSingleTileFeatures(grid, cells, terrainMap, "reed", reedCount);
    }

    /**
     * Add volcanic features like lava pools and steam vents.
     */
    private void addVolcanicSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int lavaPoolCount = getIntParam("lavaPoolCount", 2);
        for (int i = 0; i < lavaPoolCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "lava", 3, 7);
        }

        int steamVentCount = getIntParam("steamVentCount", 4);
        placeSingleTileFeatures(grid, cells, terrainMap, "steam_vent", steamVentCount);
    }

    /**
     * Add arctic features like ice patches and thin ice.
     */
    private void addArcticSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        int icePatchCount = getIntParam("icePatchCount", 3);
        for (int i = 0; i < icePatchCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "ice", 3, 8);
        }

        int frozenWaterCount = getIntParam("frozenWaterCount", 2);
        for (int i = 0; i < frozenWaterCount; i++) {
            placeTerrainPatch(grid, cells, terrainMap, "frozen_water", 4, 9);
        }

        int thinIceCount = getIntParam("thinIceCount", 3);
        placeSingleTileFeatures(grid, cells, terrainMap, "thin_ice", thinIceCount);
    }

    /**
     * Add generic special features that could fit in many biomes.
     */
    private void addGenericSpecialFeatures(Grid grid, char[][] cells, Map<Position, String> terrainMap) {
        for (String terrainId : specialTerrainIds) {
            if (terrainTypes.containsKey(terrainId)) {
                TerrainType terrain = terrainTypes.get(terrainId);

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
     * Place a patch of terrain of a specific type.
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
     * Select an appropriate template for a room based on its attributes.
     */
    private String selectTemplateForRoom(Room room, Map<String, RoomTemplate> templates) {
        // Check if room already has a template
        if (room.getProperties() != null && room.getProperties().containsKey("template")) {
            String existing = (String) room.getProperties().get("template");
            if (templates.containsKey(existing)) {
                return existing;
            }
        }

        // Calculate room size
        int size = room.getPositions().size();

        // Large rooms are more likely to be important
        if (size > 40) {
            // Large room - could be throne room, hall, etc.
            if (biomeType == BiomeType.DUNGEON) {
                double roll = random.nextDouble();
                if (roll < 0.5) return "throne_room";
                else return "barracks";
            } else if (biomeType == BiomeType.CAVE) {
                double roll = random.nextDouble();
                if (roll < 0.6) return "underground_lake";
                else return "crystal_chamber";
            } else if (biomeType == BiomeType.FOREST) {
                return "clearing";
            } else if (biomeType == BiomeType.DESERT) {
                return "oasis";
            } else if (biomeType == BiomeType.SWAMP) {
                return "bog";
            } else if (biomeType == BiomeType.VOLCANIC) {
                return "lava_chamber";
            } else if (biomeType == BiomeType.ARCTIC) {
                return "frozen_lake";
            } else if (biomeType == BiomeType.MOUNTAIN) {
                return "summit";
            } else if (biomeType == BiomeType.UNDERWATER) {
                return "coral_reef";
            }
        } else if (size > 20) {
            // Medium room
            if (biomeType == BiomeType.DUNGEON) {
                double roll = random.nextDouble();
                if (roll < 0.4) return "kitchen";
                else return "treasury";
            } else if (biomeType == BiomeType.CAVE) {
                return "fungal_garden";
            } else if (biomeType == BiomeType.FOREST) {
                return "druid_circle";
            } else if (biomeType == BiomeType.DESERT) {
                return "buried_ruin";
            } else if (biomeType == BiomeType.SWAMP) {
                return "witch_hut";
            } else if (biomeType == BiomeType.VOLCANIC) {
                return "forge";
            } else if (biomeType == BiomeType.ARCTIC) {
                return "ice_cave";
            } else if (biomeType == BiomeType.MOUNTAIN) {
                return "mine";
            } else if (biomeType == BiomeType.UNDERWATER) {
                return "sunken_ship";
            }
        }

        // Default to generic template
        return "generic";
    }

    /**
     * Apply a template to a room, updating its terrain and expected contents.
     */
    /**
     * Apply a template to a room, updating its terrain and expected contents.
     */
    private void applyTemplateToRoom(Room room, RoomTemplate template, char[][] cells, Map<Position, String> terrainMap) {
        if (room == null || template == null) return;

        // Set room description based on template
        room.setDescription(template.getDescription());

        // Apply floor terrain if specified
        String floorTerrainId = template.getDefaultFloorTerrain();
        if (floorTerrainId != null && terrainTypes.containsKey(floorTerrainId)) {
            TerrainType floorTerrain = terrainTypes.get(floorTerrainId);

            // Update cells with the floor terrain symbol
            for (Position pos : room.getPositions()) {
                int x = pos.getX();
                int y = pos.getY();

                // Only update floor tiles (not walls or existing special terrain)
                if (cells[y][x] == '.' || cells[y][x] == terrainTypes.get(defaultFloorTerrainId).getSymbol()) {
                    cells[y][x] = floorTerrain.getSymbol();
                    terrainMap.put(pos, floorTerrainId);
                }
            }
        }

        // Store element distributions as serialized strings
        if (room.getProperties() == null) {
            room.setProperties(new HashMap<>());
        }

        // Convert element distributions to a string representation
        Map<String, String> elementDistributions = template.getElementDistributions();
        if (elementDistributions != null && !elementDistributions.isEmpty()) {
            // Store each distribution as a separate property with a prefix
            for (Map.Entry<String, String> entry : elementDistributions.entrySet()) {
                room.getProperties().put("element_distribution." + entry.getKey(), entry.getValue());
            }

            // Store the list of distribution keys for easier iteration later
            String distributionKeys = String.join(",", elementDistributions.keySet());
            room.getProperties().put("element_distribution_keys", distributionKeys);
        }
    }

    /**
     * Get room templates appropriate for the current biome.
     */
    private Map<String, RoomTemplate> getRoomTemplatesForBiome(BiomeType biomeType) {
        Map<String, RoomTemplate> templates = new HashMap<>();

        // Add common templates
        RoomTemplate generic = new RoomTemplate("generic", "Generic Room");
        generic.setDescription("A plain room with no special features");
        templates.put("generic", generic);

        // Add biome-specific templates
        switch (biomeType) {
            case DUNGEON:
                // Dungeon templates
                addDungeonTemplates(templates);
                break;

            case CAVE:
                // Cave templates
                addCaveTemplates(templates);
                break;

            case FOREST:
                // Forest templates
                addForestTemplates(templates);
                break;

            case DESERT:
                // Desert templates
                addDesertTemplates(templates);
                break;

            case SWAMP:
                // Swamp templates
                addSwampTemplates(templates);
                break;

            case VOLCANIC:
                // Volcanic templates
                addVolcanicTemplates(templates);
                break;

            case ARCTIC:
                // Arctic templates
                addArcticTemplates(templates);
                break;

            case MOUNTAIN:
                // Mountain templates
                addMountainTemplates(templates);
                break;

            case UNDERWATER:
                // Underwater templates
                addUnderwaterTemplates(templates);
                break;

            default:
                // Use generic templates for unknown biomes
                break;
        }

        return templates;
    }

    /**
     * Add dungeon-specific room templates.
     */
    private void addDungeonTemplates(Map<String, RoomTemplate> templates) {
        // Throne room
        RoomTemplate throne = new RoomTemplate("throne_room", "Throne Room");
        throne.setDescription("An ornate room with a throne");
        throne.setDefaultFloorTerrain("marble_floor");
        templates.put("throne_room", throne);

        // Barracks
        RoomTemplate barracks = new RoomTemplate("barracks", "Barracks");
        barracks.setDescription("Sleeping quarters for guards or soldiers");
        barracks.setDefaultFloorTerrain("wooden_floor");
        templates.put("barracks", barracks);

        // Treasury
        RoomTemplate treasury = new RoomTemplate("treasury", "Treasury");
        treasury.setDescription("Storage for valuable items");
        treasury.setDefaultFloorTerrain("stone_floor");
        templates.put("treasury", treasury);

        // Kitchen
        RoomTemplate kitchen = new RoomTemplate("kitchen", "Kitchen");
        kitchen.setDescription("Food preparation area");
        kitchen.setDefaultFloorTerrain("stone_floor");
        templates.put("kitchen", kitchen);

        // Library
        RoomTemplate library = new RoomTemplate("library", "Library");
        library.setDescription("A room filled with bookshelves");
        library.setDefaultFloorTerrain("wooden_floor");
        templates.put("library", library);
    }

    /**
     * Add cave-specific room templates.
     */
    private void addCaveTemplates(Map<String, RoomTemplate> templates) {
        // Crystal chamber
        RoomTemplate crystalChamber = new RoomTemplate("crystal_chamber", "Crystal Chamber");
        crystalChamber.setDescription("A chamber filled with glowing crystals");
        crystalChamber.setDefaultFloorTerrain("cave_floor");
        templates.put("crystal_chamber", crystalChamber);

        // Underground lake
        RoomTemplate undergroundLake = new RoomTemplate("underground_lake", "Underground Lake");
        undergroundLake.setDescription("A large underground body of water");
        undergroundLake.setDefaultFloorTerrain("cave_floor");
        templates.put("underground_lake", undergroundLake);

        // Fungal garden
        RoomTemplate fungalGarden = new RoomTemplate("fungal_garden", "Fungal Garden");
        fungalGarden.setDescription("An area overgrown with mushrooms and fungi");
        fungalGarden.setDefaultFloorTerrain("cave_floor");
        templates.put("fungal_garden", fungalGarden);
    }

    /**
     * Add forest-specific room templates.
     */
    private void addForestTemplates(Map<String, RoomTemplate> templates) {
        // Clearing
        RoomTemplate clearing = new RoomTemplate("clearing", "Forest Clearing");
        clearing.setDescription("An open area in the forest");
        clearing.setDefaultFloorTerrain("grass");
        templates.put("clearing", clearing);

        // Druid circle
        RoomTemplate druidCircle = new RoomTemplate("druid_circle", "Druid Circle");
        druidCircle.setDescription("A mystical arrangement of stones");
        druidCircle.setDefaultFloorTerrain("grass");
        templates.put("druid_circle", druidCircle);
    }

    /**
     * Add desert-specific room templates.
     */
    private void addDesertTemplates(Map<String, RoomTemplate> templates) {
        // Oasis
        RoomTemplate oasis = new RoomTemplate("oasis", "Oasis");
        oasis.setDescription("A verdant area surrounding a water source");
        oasis.setDefaultFloorTerrain("sand");
        templates.put("oasis", oasis);

        // Buried ruin
        RoomTemplate buriedRuin = new RoomTemplate("buried_ruin", "Buried Ruin");
        buriedRuin.setDescription("Ancient structure partially buried in sand");
        buriedRuin.setDefaultFloorTerrain("sand");
        templates.put("buried_ruin", buriedRuin);
    }

    /**
     * Add swamp-specific room templates.
     */
    private void addSwampTemplates(Map<String, RoomTemplate> templates) {
        // Witch hut
        RoomTemplate witchHut = new RoomTemplate("witch_hut", "Witch's Hut");
        witchHut.setDescription("A mysterious dwelling in the swamp");
        witchHut.setDefaultFloorTerrain("wooden_floor");
        templates.put("witch_hut", witchHut);

        // Bog
        RoomTemplate bog = new RoomTemplate("bog", "Bog");
        bog.setDescription("An area of muddy, waterlogged ground");
        bog.setDefaultFloorTerrain("mud");
        templates.put("bog", bog);
    }

    /**
     * Add volcanic-specific room templates.
     */
    private void addVolcanicTemplates(Map<String, RoomTemplate> templates) {
        // Lava chamber
        RoomTemplate lavaChamber = new RoomTemplate("lava_chamber", "Lava Chamber");
        lavaChamber.setDescription("A chamber with flowing lava");
        lavaChamber.setDefaultFloorTerrain("obsidian");
        templates.put("lava_chamber", lavaChamber);

        // Forge
        RoomTemplate forge = new RoomTemplate("forge", "Forge");
        forge.setDescription("A workshop for metalworking");
        forge.setDefaultFloorTerrain("obsidian");
        templates.put("forge", forge);
    }

    /**
     * Add arctic-specific room templates.
     */
    private void addArcticTemplates(Map<String, RoomTemplate> templates) {
        // Ice cave
        RoomTemplate iceCave = new RoomTemplate("ice_cave", "Ice Cave");
        iceCave.setDescription("A cave with walls and floor of ice");
        iceCave.setDefaultFloorTerrain("ice");
        templates.put("ice_cave", iceCave);

        // Frozen lake
        RoomTemplate frozenLake = new RoomTemplate("frozen_lake", "Frozen Lake");
        frozenLake.setDescription("A lake frozen solid");
        frozenLake.setDefaultFloorTerrain("frozen_water");
        templates.put("frozen_lake", frozenLake);
    }

    /**
     * Add mountain-specific room templates.
     */
    private void addMountainTemplates(Map<String, RoomTemplate> templates) {
        // Summit
        RoomTemplate summit = new RoomTemplate("summit", "Mountain Summit");
        summit.setDescription("The peak of a mountain");
        summit.setDefaultFloorTerrain("stone_floor");
        templates.put("summit", summit);

        // Mine
        RoomTemplate mine = new RoomTemplate("mine", "Mine");
        mine.setDescription("An excavated tunnel for resource extraction");
        mine.setDefaultFloorTerrain("stone_floor");
        templates.put("mine", mine);
    }

    /**
     * Add underwater-specific room templates.
     */
    private void addUnderwaterTemplates(Map<String, RoomTemplate> templates) {
        // Coral reef
        RoomTemplate coralReef = new RoomTemplate("coral_reef", "Coral Reef");
        coralReef.setDescription("A vibrant underwater ecosystem");
        coralReef.setDefaultFloorTerrain("shallow_water");
        templates.put("coral_reef", coralReef);

        // Sunken ship
        RoomTemplate sunkenShip = new RoomTemplate("sunken_ship", "Sunken Ship");
        sunkenShip.setDescription("The remains of a sunken vessel");
        sunkenShip.setDefaultFloorTerrain("wooden_floor");
        templates.put("sunken_ship", sunkenShip);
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
    
    
}