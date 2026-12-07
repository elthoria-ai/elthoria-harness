package ai.elthoria.services;

import ai.elthoria.grid.model.*;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.BiomeType;
import org.antlr.v4.runtime.*;
import ai.elthoria.grammar.TTRPGMapBaseListener;
import ai.elthoria.grammar.TTRPGMapLexer;
import ai.elthoria.grammar.TTRPGMapParser;
import ai.elthoria.grid.BiomeGenerator;
import ai.elthoria.grid.model.*;;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.util.StatBlockFormatter;
import ai.elthoria.util.ANTLRManipulator;

import ai.elthoria.grid.GridGenerator;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.KeyDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;

import ai.elthoria.grid.story.StoryGenerator;
import ai.elthoria.grid.story.StoryContext;
import ai.elthoria.grid.quest.QuestGenerator;
import ai.elthoria.grid.quest.Quest;
import ai.elthoria.grid.quest.QuestObjective;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for generating and managing grid maps
 */
@Service
public class GridService {

    @Autowired
    private AntlrParserService antlrParserService;

    @Autowired
    private StatBlockFormatter statBlockFormatter;

    @Autowired
    private ANTLRManipulator antlrManipulator;

    // In-memory store of generated grids (in production, consider using a database)
    private final Map<String, Grid> gridCache = new ConcurrentHashMap<>();

    // A managed cache entry is a draft, never the authority for its revision.
    record ManagedDraft(Grid grid, String revision, ObjectNode canonical, ObjectNode projection) {}
    private final Map<String, ManagedDraft> managedDrafts = new ConcurrentHashMap<>();

    ManagedDraft managedDraft(String gridId) { return managedDrafts.get(gridId); }

    void confirmManagedSave(String gridId, ManagedDraft draft, String revision,
                            ObjectNode canonical, ObjectNode projection) {
        ManagedDraft confirmed = new ManagedDraft(draft.grid(), revision, canonical.deepCopy(), projection.deepCopy());
        afterCommitOrNow(() -> managedDrafts.computeIfPresent(gridId,
                (id, current) -> current == draft ? confirmed : current));
    }

    private static void afterCommitOrNow(Runnable publish) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override public void afterCommit() { publish.run(); }
                    });
        } else publish.run();
    }

    // In-memory store of generated TTRPG map content
    private final Map<String, String> ttrpgMapCache = new ConcurrentHashMap<>();

    // Grid generator for creating grids
    private final GridGenerator gridGenerator = new GridGenerator();

    // Store grid parameters for each grid
    private final Map<String, Map<String, Object>> gridParametersCache = new ConcurrentHashMap<>();
    
    // Object mapper for JSON serialization and the persisted Position-keyed maps.
    private final ObjectMapper objectMapper = createGridObjectMapper();

    private static ObjectMapper createGridObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule persistenceModule = new SimpleModule("elthoria-grid-persistence");
        persistenceModule.addKeyDeserializer(Position.class, new PositionKeyDeserializer());
        mapper.registerModule(persistenceModule);
        return mapper;
    }

    /**
     * Parse the key formats emitted by the grid serializer and by the older
     * controller representation (for example, "(2,3)" and "2,3").
     */
    static Position parsePositionKey(String key) {
        if (key == null) {
            throw new IllegalArgumentException("Position map key cannot be null");
        }

        String normalized = key.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Position map key cannot be empty");
        }

        boolean hasOpeningParenthesis = normalized.startsWith("(");
        boolean hasClosingParenthesis = normalized.endsWith(")");
        if (hasOpeningParenthesis != hasClosingParenthesis) {
            throw new IllegalArgumentException("Invalid position map key '" + key
                    + "'; expected '(x,y)' or 'x,y'");
        }
        if (hasOpeningParenthesis) {
            normalized = normalized.substring(1, normalized.length() - 1).trim();
        }

        String[] coordinates = normalized.split(",", -1);
        if (coordinates.length != 2) {
            throw new IllegalArgumentException("Invalid position map key '" + key
                    + "'; expected '(x,y)' or 'x,y'");
        }

        try {
            return new Position(Integer.parseInt(coordinates[0].trim()),
                    Integer.parseInt(coordinates[1].trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid position map key '" + key
                    + "'; coordinates must be integers", e);
        }
    }

    private static final class PositionKeyDeserializer extends KeyDeserializer {
        @Override
        public Position deserializeKey(String key, DeserializationContext context) throws IOException {
            try {
                return parsePositionKey(key);
            } catch (IllegalArgumentException e) {
                throw context.weirdKeyException(Position.class, key, e.getMessage());
            }
        }
    }

    /**
     * Replace CR marker with NPC from library
     */
    public Grid replaceCRMarkerWithNPC(String gridId, String markerId, NPC npc) {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }
        
        // Find marker and get position
        Marker marker = grid.getMarkers().get(markerId);
        if (marker == null) {
            throw new IllegalArgumentException("Marker not found: " + markerId);
        }
        
        Position pos = marker.getPosition();
        
        // Convert NPC to ANTLR
        String antlrStatBlock = statBlockFormatter.npcToANTLRFormat(npc);
        
        // Get ANTLR representation
        String currentANTLR = TTRPGMapFormatter.gridToTTRPGMap(
            grid, "Updated Grid", "System", "Campaign", new HashMap<>()
        );
        
        // Remove marker
        currentANTLR = antlrManipulator.removeMarkerFromANTLR(currentANTLR, markerId);
        
        // Add NPC entity
        String statBlockId = antlrManipulator.extractStatBlockId(antlrStatBlock);
        String entityId = "npc_" + npc.getId() + "_" + System.currentTimeMillis();
        
        currentANTLR = antlrManipulator.addStatBlockToANTLR(currentANTLR, antlrStatBlock);
        currentANTLR = antlrManipulator.addEntityPlacementToANTLR(
            currentANTLR, entityId, pos.getX(), pos.getY(), statBlockId, npc.getName()
        );
        currentANTLR = antlrManipulator.updateGridCell(currentANTLR, pos.getX(), pos.getY(), 'E');
        
        // Regenerate grid
        String newGridId = generateFromTTRPGMapString(currentANTLR);
        
        return getGrid(newGridId);
    }
    
    /**
     * Parse ANTLR data for a grid
     */
    public ParsedAntlrData parseAntlrData(String gridId) {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }

        // Generate the ANTLR representation if not cached
        String antlrText = ttrpgMapCache.get(gridId);
        if (antlrText == null) {
            // Generate ANTLR representation
            Map<String, Object> parameters = gridParametersCache.get(gridId);
            antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                grid,
                "Generated Map",
                "System",
                "Campaign Builder",
                parameters != null ? parameters : new HashMap<>()
            );
            ttrpgMapCache.put(gridId, antlrText);
        }

        // Parse using AntlrParserService
        return antlrParserService.parseAntlrText(antlrText);
    }

    /**
     * Generate a grid from a map file
     */
    public String generateFromFile(String filePath) throws IOException {
        // Read the map file
        Grid grid = readGridFromFile(filePath);

        // Store in cache and return ID
        String gridId = TTRPGMapFormatter.generateUniqueId();
        gridCache.put(gridId, grid);

        // Store parameters
        gridParametersCache.put(gridId, new HashMap<>());
        return gridId;
    }

    /**
     * Read a grid from a file
     */
    private Grid readGridFromFile(String filePath) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            // Read dimensions from first line
            String[] dimensions = reader.readLine().split("x");
            int width = Integer.parseInt(dimensions[0].trim());
            int height = Integer.parseInt(dimensions[1].trim());

            // Initialize the grid
            char[][] cells = new char[height][width];

            // Read grid cells
            for (int y = 0; y < height; y++) {
                String line = reader.readLine();
                if (line == null) break;

                for (int x = 0; x < Math.min(width, line.length()); x++) {
                    cells[y][x] = line.charAt(x);
                }
            }

            return new Grid(cells);
        }
    }
    
    /**
     * Generate a grid from a TTRPG map string
     */
    public String generateFromTTRPGMapString(String mapContent) {
        // Parse the TTRPG map content
        Grid grid = TTRPGMapFormatter.ttrpgMapToGrid(mapContent);

        // Validate and relocate entities that ended up in unreachable areas
        GridGenerator.validateEntityPositions(grid);

        // Use a single ID for both caches so that getTTRPGMap(gridId) works
        // when saving the grid to the database later
        String gridId = TTRPGMapFormatter.generateUniqueId();
        ttrpgMapCache.put(gridId, mapContent);
        gridCache.put(gridId, grid);

        return gridId;
    }

    /**
     * Generate a grid with specified parameters
     */
    public String generateGrid(int width, int height, String type, long seed,
                               String algorithm, Map<String, Object> parameters) {
        // Set the seed for the generator
        gridGenerator.setSeed(seed);

        // Add biomeType to parameters if not already present
        if (parameters != null && !parameters.containsKey("biomeType")) {
            // Convert the grid type to a biome type if possible
            parameters.put("biomeType", convertTypeToBiome(type));
        }

        // Generate grid
        Grid grid = gridGenerator.generateGrid(width, height, type, algorithm, parameters);

        // Initialize terrain types based on the biome if not already set
        if (grid.getTerrainTypes() == null || grid.getTerrainTypes().isEmpty()) {
            initializeTerrainTypes(grid, convertTypeToBiome(type));
        }

        // Map cells to terrain types if not already done
        if (grid.getTerrainMap() == null || grid.getTerrainMap().isEmpty()) {
            mapCellsToTerrain(grid);
        }

        // Store in cache
        String gridId = TTRPGMapFormatter.generateUniqueId();
        gridCache.put(gridId, grid);

        // Store parameters for this grid
        if (parameters != null) {
            gridParametersCache.put(gridId, new HashMap<>(parameters));
        }

        return gridId;
    }

    /**
     * Initialize terrain types based on the biome
     */
    private void initializeTerrainTypes(Grid grid, String biomeType) {
        Map<String, TerrainType> terrainTypes = new HashMap<>();
        BiomeType biome = BiomeType.valueOf(biomeType.toUpperCase());
        grid.setBiomeType(biome);

        // Define common terrain types
        TerrainType stoneFloor = new TerrainType("stone_floor", '.', "Stone Floor");
        stoneFloor.setColor("#888888");
        terrainTypes.put("stone_floor", stoneFloor);

        TerrainType stoneWall = new TerrainType("stone_wall", '#', "Stone Wall");
        stoneWall.setWalkable(false);
        stoneWall.setTransparent(false);
        stoneWall.setColor("#444444");
        terrainTypes.put("stone_wall", stoneWall);

        TerrainType woodenFloor = new TerrainType("wooden_floor", '_', "Wooden Floor");
        woodenFloor.setColor("#8B4513");
        terrainTypes.put("wooden_floor", woodenFloor);

        TerrainType water = new TerrainType("water", '~', "Water");
        water.setLiquid(true);
        water.setMovementCost(2.0);
        water.setColor("#0088FF");
        terrainTypes.put("water", water);

        TerrainType rubble = new TerrainType("rubble", '^', "Rubble");
        rubble.setMovementCost(1.5);
        rubble.setColor("#AAAAAA");
        terrainTypes.put("rubble", rubble);

        // Add biome-specific terrain types
        switch (biome) {
            case DUNGEON:
                TerrainType marbleFloor = new TerrainType("marble_floor", 'm', "Marble Floor");
                marbleFloor.setColor("#E8E8E8");
                terrainTypes.put("marble_floor", marbleFloor);

                TerrainType carpet = new TerrainType("carpet", ',', "Carpet");
                carpet.setColor("#AA0000");
                terrainTypes.put("carpet", carpet);
                break;

            case CAVE:
                TerrainType caveFloor = new TerrainType("cave_floor", '.', "Cave Floor");
                caveFloor.setColor("#777777");
                terrainTypes.put("cave_floor", caveFloor);

                TerrainType caveWall = new TerrainType("cave_wall", '#', "Cave Wall");
                caveWall.setWalkable(false);
                caveWall.setTransparent(false);
                caveWall.setColor("#555555");
                terrainTypes.put("cave_wall", caveWall);

                TerrainType undergroundPool = new TerrainType("underground_pool", '~', "Underground Pool");
                undergroundPool.setLiquid(true);
                undergroundPool.setMovementCost(2.0);
                undergroundPool.setColor("#4466AA");
                terrainTypes.put("underground_pool", undergroundPool);
                break;

            case FOREST:
                TerrainType grass = new TerrainType("grass", '"', "Grass");
                grass.setColor("#00AA00");
                terrainTypes.put("grass", grass);

                TerrainType denseGrass = new TerrainType("dense_grass", '%', "Dense Grass");
                denseGrass.setMovementCost(1.5);
                denseGrass.setColor("#008800");
                terrainTypes.put("dense_grass", denseGrass);

                TerrainType tree = new TerrainType("tree", 'T', "Tree");
                tree.setWalkable(false);
                tree.setTransparent(false);
                tree.setColor("#006600");
                terrainTypes.put("tree", tree);
                break;

            case DESERT:
                TerrainType sand = new TerrainType("sand", '.', "Sand");
                sand.setMovementCost(1.5);
                sand.setColor("#EEEE77");
                terrainTypes.put("sand", sand);

                TerrainType sandstone = new TerrainType("sandstone", '#', "Sandstone");
                sandstone.setWalkable(false);
                sandstone.setTransparent(false);
                sandstone.setColor("#DDDD66");
                terrainTypes.put("sandstone", sandstone);

                TerrainType dune = new TerrainType("dune", 'd', "Sand Dune");
                dune.setMovementCost(2.0);
                dune.setColor("#DDDD88");
                terrainTypes.put("dune", dune);
                break;

            case SWAMP:
                TerrainType mud = new TerrainType("mud", '.', "Mud");
                mud.setMovementCost(2.0);
                mud.setColor("#664422");
                terrainTypes.put("mud", mud);

                TerrainType swampWater = new TerrainType("swamp_water", '~', "Swamp Water");
                swampWater.setLiquid(true);
                swampWater.setMovementCost(3.0);
                swampWater.setColor("#336633");
                terrainTypes.put("swamp_water", swampWater);

                TerrainType swampTree = new TerrainType("swamp_tree", 'T', "Swamp Tree");
                swampTree.setWalkable(false);
                swampTree.setTransparent(false);
                swampTree.setColor("#335533");
                terrainTypes.put("swamp_tree", swampTree);
                break;

            case VOLCANIC:
                TerrainType obsidian = new TerrainType("obsidian", '.', "Obsidian Floor");
                obsidian.setColor("#222222");
                terrainTypes.put("obsidian", obsidian);

                TerrainType lava = new TerrainType("lava", 'L', "Lava");
                lava.setWalkable(false);
                lava.setLiquid(true);
                lava.setMovementCost(10.0);
                lava.setColor("#FF4400");
                lava.addEffect(TerrainType.TerrainEffect.BURNING);
                lava.addEffect(TerrainType.TerrainEffect.DAMAGE);
                terrainTypes.put("lava", lava);
                break;

            case ARCTIC:
                TerrainType snow = new TerrainType("snow", '.', "Snow");
                snow.setMovementCost(1.5);
                snow.setColor("#FFFFFF");
                terrainTypes.put("snow", snow);

                TerrainType ice = new TerrainType("ice", '_', "Ice");
                ice.setMovementCost(3.0);
                ice.setColor("#AADDFF");
                ice.addEffect(TerrainType.TerrainEffect.SLIPPERY);
                terrainTypes.put("ice", ice);
                break;

            case UNDERWATER:
                TerrainType shallowWater = new TerrainType("shallow_water", '~', "Shallow Water");
                shallowWater.setLiquid(true);
                shallowWater.setMovementCost(2.0);
                shallowWater.setColor("#0088FF");
                terrainTypes.put("shallow_water", shallowWater);

                TerrainType deepWater = new TerrainType("deep_water", 'W', "Deep Water");
                deepWater.setLiquid(true);
                deepWater.setMovementCost(3.0);
                deepWater.setColor("#0000AA");
                terrainTypes.put("deep_water", deepWater);
                break;

            default:
                // Already added common types
                break;
        }

        grid.setTerrainTypes(terrainTypes);
    }

    /**
     * Map cells in the grid to appropriate terrain types
     */
    private void mapCellsToTerrain(Grid grid) {
        Map<Position, String> terrainMap = new HashMap<>();
        BiomeType biome = grid.getBiomeType();

        // Default terrain IDs based on biome
        String defaultFloorId;
        String defaultWallId;
        String defaultWaterId = "water";
        String defaultRubbleId = "rubble";

        // Set default terrain types based on biome
        switch (biome) {
            case CAVE:
                defaultFloorId = "cave_floor";
                defaultWallId = "cave_wall";
                break;
            case FOREST:
                defaultFloorId = "grass";
                defaultWallId = "tree";
                break;
            case DESERT:
                defaultFloorId = "sand";
                defaultWallId = "sandstone";
                break;
            case SWAMP:
                defaultFloorId = "mud";
                defaultWallId = "swamp_tree";
                defaultWaterId = "swamp_water";
                break;
            case VOLCANIC:
                defaultFloorId = "obsidian";
                defaultWallId = "obsidian";
                break;
            case ARCTIC:
                defaultFloorId = "snow";
                defaultWallId = "ice";
                break;
            case UNDERWATER:
                defaultFloorId = "shallow_water";
                defaultWallId = "deep_water";
                break;
            case DUNGEON:
            default:
                defaultFloorId = "stone_floor";
                defaultWallId = "stone_wall";
        }

        // Process each cell in the grid
        char[][] cells = grid.getCellsArray();
        for (int y = 0; y < grid.getHeight(); y++) {
            for (int x = 0; x < grid.getWidth(); x++) {
                Position pos = new Position(x, y);
                char cellChar = cells[y][x];

                // Map cell character to terrain ID
                String terrainId;
                switch (cellChar) {
                    case '.':  // Floor
                        terrainId = defaultFloorId;
                        break;
                    case '#':  // Wall
                        terrainId = defaultWallId;
                        break;
                    case '~':  // Water
                        terrainId = defaultWaterId;
                        break;
                    case '^':  // Rubble
                        terrainId = defaultRubbleId;
                        break;
                    case 'T':  // Tree/Trap
                        if (grid.getTraps().containsKey(pos)) {
                            terrainId = defaultFloorId; // Trap is on floor
                        } else {
                            terrainId = biome == BiomeType.FOREST ? "tree" : defaultWallId;
                        }
                        break;
                    case '_':  // Special floor
                        if (biome == BiomeType.DUNGEON) {
                            terrainId = "wooden_floor";
                        } else if (biome == BiomeType.ARCTIC) {
                            terrainId = "ice";
                        } else {
                            terrainId = defaultFloorId;
                        }
                        break;
                    case ',':  // Special decor
                        if (biome == BiomeType.DUNGEON) {
                            terrainId = "carpet";
                        } else if (biome == BiomeType.FOREST) {
                            terrainId = "dense_grass";
                        } else {
                            terrainId = defaultFloorId;
                        }
                        break;
                    default:
                        // For other characters (entities, furniture, etc.), use default floor
                        terrainId = defaultFloorId;
                }

                terrainMap.put(pos, terrainId);
            }
        }

        grid.setTerrainMap(terrainMap);
    }

    /**
     * Convert a grid type to the corresponding biome type
     */
    private String convertTypeToBiome(String type) {
        if (type == null) return "dungeon";

        switch (type.toLowerCase()) {
            case "cave": return "cave";
            case "forest": return "forest";
            case "desert": return "desert";
            case "swamp": return "swamp";
            case "mountain": return "mountain";
            case "arctic": return "arctic";
            case "volcanic": return "volcanic";
            case "underwater": return "underwater";
            case "dungeon":
            default: return "dungeon";
        }
    }

    /**
     * Generate a TTRPG map from a grid with specified parameters
     */
    public String generateTTRPGMap(String gridId, String title, String author, String campaign, Map<String, Object> parameters) {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }

        // Generate the ANTLR representation using the formatter
        String mapContent = TTRPGMapFormatter.gridToTTRPGMap(grid, title, author, campaign, parameters);

        // Validate using ANTLR grammar
        boolean isValid = validateTTRPGMapWithGrammar(mapContent);
        if (!isValid) {
            System.err.println("Warning: Generated TTRPG map does not conform to the grammar!");
        }

        // Store in cache
        String mapId = TTRPGMapFormatter.generateUniqueId();
        ttrpgMapCache.put(mapId, mapContent);

        return mapId;
    }

    /**
     * Generate a TTRPG map directly with specified parameters
     */
    public String generateTTRPGMapDirect(int width, int height, String title,
                                         String author, String campaign, long seed,
                                         String algorithm, Map<String, Object> parameters) {
        // First, generate a grid
        Grid grid = createGrid(width, height, seed, algorithm, parameters);

        // Then generate the TTRPG map using the formatter
        String mapContent = TTRPGMapFormatter.gridToTTRPGMap(grid, title, author, campaign, parameters);

        // Validate
        boolean isValid = validateTTRPGMapWithGrammar(mapContent);
        if (!isValid) {
            System.err.println("Warning: Generated TTRPG map does not conform to the grammar!");
        }

        // Store in cache
        String mapId = TTRPGMapFormatter.generateUniqueId();
        ttrpgMapCache.put(mapId, mapContent);

        return mapId;
    }

    /**
     * Create a grid with the specified parameters
     */
    private Grid createGrid(int width, int height, long seed, String algorithm, Map<String, Object> parameters) {
        // Use the GridGenerator for this
        gridGenerator.setSeed(seed);

        // Ensure biomeType parameter is set
        Map<String, Object> updatedParams = new HashMap<>(parameters != null ? parameters : new HashMap<>());
        if (!updatedParams.containsKey("biomeType")) {
            updatedParams.put("biomeType", "dungeon");
        }

        return gridGenerator.generateGrid(width, height, "dungeon", algorithm, updatedParams);
    }

    /**
     * Get a TTRPG map by its ID
     */
    public String getTTRPGMap(String mapId) {
        return ttrpgMapCache.get(mapId);
    }

    /**
     * Delete a TTRPG map from the cache
     */
    public boolean deleteTTRPGMap(String mapId) {
        return ttrpgMapCache.remove(mapId) != null;
    }

    /**
     * Save a TTRPG map to a file
     */
    public void saveTTRPGMapToFile(String mapId, String filePath) throws IOException {
        String mapContent = ttrpgMapCache.get(mapId);
        if (mapContent == null) {
            throw new IllegalArgumentException("TTRPG map not found: " + mapId);
        }

        Files.writeString(Paths.get(filePath), mapContent);
    }

    /**
     * Validate a TTRPG map by ID
     */
    public boolean validateTTRPGMap(String mapId) {
        String mapContent = ttrpgMapCache.get(mapId);
        if (mapContent == null) {
            throw new IllegalArgumentException("TTRPG map not found: " + mapId);
        }

        return validateTTRPGMapWithGrammar(mapContent);
    }

    /**
     * Validate a TTRPG map against the grammar
     */
    private boolean validateTTRPGMapWithGrammar(String mapContent) {
        try {
            // Use ANTLR to parse the map content
            TTRPGMapLexer lexer = new TTRPGMapLexer(CharStreams.fromString(mapContent));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            TTRPGMapParser parser = new TTRPGMapParser(tokens);
            
            // Attempt to parse and see if any errors occur
            parser.dungeon();
            return !(parser.getNumberOfSyntaxErrors() > 0);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validate a TTRPG map content string and return errors
     */
    public List<String> validateTTRPGMapMarkup(String mapContent) {
        List<String> errors = new ArrayList<>();
        try {
            // Use ANTLR to parse the map content
            TTRPGMapLexer lexer = new TTRPGMapLexer(CharStreams.fromString(mapContent));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            TTRPGMapParser parser = new TTRPGMapParser(tokens);

            // Add an error listener to collect errors
            parser.removeErrorListeners();

            parser.addParseListener(new TTRPGMapBaseListener());

            parser.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                        int line, int charPositionInLine,
                                        String msg, RecognitionException e) {
                    errors.add("Line " + line + ":" + charPositionInLine + " - " + msg);
                }
            });

            // Parse and record errors
            parser.dungeon();

            // Add any additional semantic validation errors here
            if (parser.getNumberOfSyntaxErrors() > 0) {
                if (errors.isEmpty()) {
                    errors.add("Found " + parser.getNumberOfSyntaxErrors() + " syntax errors");
                }
            }

            return errors;
        } catch (Exception e) {
            errors.add("Parsing exception: " + e.getMessage());
            return errors;
        }
    }

    /**
     * Delete a grid from the cache
     */
    public boolean deleteGrid(String gridId) {
        boolean managed = managedDrafts.remove(gridId) != null;
        return gridCache.remove(gridId) != null || managed;
    }

    /**
     * Save a grid to a file
     */
    public void saveGridToFile(String gridId, String filePath) throws IOException {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }

        try (FileWriter writer = new FileWriter(filePath)) {
            // Write dimensions
            writer.write(grid.getWidth() + "x" + grid.getHeight() + "\n");

            // Write grid
            writer.write(grid.toString());
        }
    }

    /**
     * Save a detailed grid representation to a file
     */
    public void saveDetailedGridToFile(String gridId, String filePath) throws IOException {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }

        // Create a TTRPG map from the grid
        String mapContent = TTRPGMapFormatter.gridToTTRPGMap(
            grid, 
            "Generated Map", 
            "System", 
            "Campaign Builder", 
            TTRPGMapFormatter.generateSampleMetadata()
        );

        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write(mapContent);
        }
    }

    /**
     * Get the parameters used to generate a grid
     */
    public Map<String, Object> getGridParameters(String gridId) {
        return gridParametersCache.getOrDefault(gridId, new HashMap<>());
    }

    /**
     * Convert a grid to a map representation suitable for serialization
     */
    public Map<String, Object> convertGridToMap(String gridId) {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }
        return convertGridToMap(grid);
    }

    // Serialize the captured draft, not a second cache lookup after revision validation.
    Map<String, Object> convertGridToMap(Grid grid) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("width", grid.getWidth());
        dto.put("height", grid.getHeight());
        dto.put("cells", grid.toString());
        dto.put("baseCells", grid.getCellsString());
        
        if (grid.getBiomeType() != null) {
            dto.put("biomeType", grid.getBiomeType().toString());
        }
        
        dto.put("traps", grid.getTraps());
        dto.put("puzzles", grid.getPuzzles());
        dto.put("loot", grid.getLoot());
        dto.put("entities", grid.getEntities());
        dto.put("obstacles", grid.getObstacles());
        dto.put("passages", grid.getPassages());
        dto.put("rooms", grid.getRooms());
        dto.put("objects", grid.getObjects());
        dto.put("passagePositions", grid.getPassagePositions());
        dto.put("roomPositions", grid.getRoomPositions());
        dto.put("corridorPositions", grid.getCorridorPositions());
        dto.put("terrainMap", grid.getTerrainMap());
        
        if (grid.getEntrancePosition() != null) {
            Map<String, Integer> entrance = new HashMap<>();
            entrance.put("x", grid.getEntrancePosition().getX());
            entrance.put("y", grid.getEntrancePosition().getY());
            dto.put("entrance", entrance);
        }
        
        if (grid.getExitPosition() != null) {
            Map<String, Integer> exit = new HashMap<>();
            exit.put("x", grid.getExitPosition().getX());
            exit.put("y", grid.getExitPosition().getY());
            dto.put("exit", exit);
        }
        
        return dto;
    }
    
    /**
     * Load a grid from a map representation
     */
    public String loadGridFromMap(Map<String, Object> gridData) {
        return loadGridFromMap(gridData, null);
    }

    /** Managed loads use stable persisted identity and publish only after successful commit. */
    public String loadGridFromMap(Map<String, Object> gridData, String stableGridId) {
        return loadGridFromMap(gridData, stableGridId, null);
    }

    public String loadGridFromMap(Map<String, Object> gridData, String stableGridId, String loadedRevision) {
        if (stableGridId != null) {
            for (String section : java.util.List.of("entities", "objects", "traps", "puzzles", "loot",
                    "passagePositions", "roomPositions", "terrainMap")) {
                Object raw = gridData.get(section);
                if (!(raw instanceof Map<?, ?> positions)) continue;
                java.util.Set<Position> seen = new java.util.HashSet<>();
                for (Object key : positions.keySet()) {
                    if (!(key instanceof String text) || !seen.add(parsePositionKey(text)))
                        throw new IllegalArgumentException("Ambiguous managed Position dictionary: " + section);
                }
            }
        }
        // Tolerate extensions only in managed projections; the raw canonical copy retains them.
        ObjectMapper decoder = stableGridId == null ? objectMapper : objectMapper.copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        try {
            int width = readPositiveDimension(gridData, "width");
            int height = readPositiveDimension(gridData, "height");
            String cellsString = readRequiredString(gridData, stableGridId != null ? "baseCells" : "cells");
            char[][] cells = parseCells(cellsString, width, height);

            Grid grid = new Grid(cells);

            if (gridData.containsKey("biomeType") && gridData.get("biomeType") != null) {
                String biomeTypeStr = readRequiredString(gridData, "biomeType");
                grid.setBiomeType(BiomeType.valueOf(biomeTypeStr.toUpperCase()));
            }

            // Restore rich data using the explicit Position key deserializer. Any
            // malformed structured section fails the load instead of returning a
            // board that looks valid but silently lost part of its state.
            if (gridData.containsKey("entities") && gridData.get("entities") != null) {
                Map<Position, Entity> entities = decoder.convertValue(
                        gridData.get("entities"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, Entity.class));
                grid.setEntities(entities);
            }
            if (gridData.containsKey("objects") && gridData.get("objects") != null) {
                Map<Position, InteractiveObject> objects = decoder.convertValue(
                        gridData.get("objects"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, InteractiveObject.class));
                grid.setObjects(objects);
            }
            if (gridData.containsKey("traps") && gridData.get("traps") != null) {
                Map<Position, Trap> traps = decoder.convertValue(
                        gridData.get("traps"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, Trap.class));
                grid.setTraps(traps);
            }
            if (gridData.containsKey("rooms") && gridData.get("rooms") != null) {
                Map<String, Room> rooms = decoder.convertValue(
                        gridData.get("rooms"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, String.class, Room.class));
                grid.setRooms(rooms);
            }
            if (gridData.containsKey("passages") && gridData.get("passages") != null) {
                Map<String, Passage> passages = decoder.convertValue(
                        gridData.get("passages"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, String.class, Passage.class));
                grid.setPassages(passages);
            }
            if (gridData.containsKey("obstacles") && gridData.get("obstacles") != null) {
                Map<String, Obstacle> obstacles = decoder.convertValue(
                        gridData.get("obstacles"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, String.class, Obstacle.class));
                grid.setObstacles(obstacles);
            }
            if (gridData.containsKey("passagePositions") && gridData.get("passagePositions") != null) {
                Map<Position, String> passagePositions = decoder.convertValue(
                        gridData.get("passagePositions"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, String.class));
                grid.setPassagePositions(passagePositions);
            }
            if (gridData.containsKey("roomPositions") && gridData.get("roomPositions") != null) {
                Map<Position, String> roomPositions = decoder.convertValue(
                        gridData.get("roomPositions"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, String.class));
                grid.setRoomPositions(roomPositions);
            }
            if (gridData.containsKey("corridorPositions") && gridData.get("corridorPositions") != null) {
                Map<String, List<Position>> corridorPositions = decoder.convertValue(
                        gridData.get("corridorPositions"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, objectMapper.constructType(String.class),
                                        objectMapper.getTypeFactory().constructCollectionType(List.class, Position.class)));
                grid.setCorridorPositions(corridorPositions);
            }
            if (gridData.containsKey("terrainMap") && gridData.get("terrainMap") != null) {
                Map<Position, String> terrainMap = decoder.convertValue(
                        gridData.get("terrainMap"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, String.class));
                grid.setTerrainMap(terrainMap);
            }
            if (gridData.containsKey("puzzles") && gridData.get("puzzles") != null) {
                Map<Position, Puzzle> puzzles = decoder.convertValue(
                        gridData.get("puzzles"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, Puzzle.class));
                grid.setPuzzles(puzzles);
            }
            if (gridData.containsKey("loot") && gridData.get("loot") != null) {
                Map<Position, LootContainer> loot = decoder.convertValue(
                        gridData.get("loot"), objectMapper.getTypeFactory()
                                .constructMapType(HashMap.class, Position.class, LootContainer.class));
                grid.setLoot(loot);
            }
            if (gridData.containsKey("entrance") && gridData.get("entrance") != null) {
                Position entrance = decoder.convertValue(gridData.get("entrance"), Position.class);
                grid.setEntrancePosition(entrance);
            }
            if (gridData.containsKey("exit") && gridData.get("exit") != null) {
                Position exit = decoder.convertValue(gridData.get("exit"), Position.class);
                grid.setExitPosition(exit);
            }
            restoreLegacyDerivedPositionMaps(grid, gridData);

            String gridId = stableGridId != null ? stableGridId : TTRPGMapFormatter.generateUniqueId();
            grid.setId(gridId);
            if (stableGridId != null) {
                ManagedDraft draft = new ManagedDraft(grid, loadedRevision, decoder.valueToTree(gridData),
                        decoder.valueToTree(convertGridToMap(grid)));
                afterCommitOrNow(() -> {
                    managedDrafts.put(gridId, draft);
                    ttrpgMapCache.remove(gridId);
                });
            } else gridCache.put(gridId, grid);

            return gridId;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load grid from map: " + e.getMessage(), e);
        }
    }

    private static void restoreLegacyDerivedPositionMaps(Grid grid, Map<String, Object> gridData) {
        if (!gridData.containsKey("passagePositions") || gridData.get("passagePositions") == null) {
            grid.getPassagePositions().clear();
            for (Passage passage : grid.getPassages().values()) {
                if (passage.getFromPosition() != null) {
                    grid.getPassagePositions().put(passage.getFromPosition(), passage.getId());
                }
                if (passage.getToPosition() != null) {
                    grid.getPassagePositions().put(passage.getToPosition(), passage.getId());
                }
            }
        }
        if (!gridData.containsKey("roomPositions") || gridData.get("roomPositions") == null) {
            grid.getRoomPositions().clear();
            for (Room room : grid.getRooms().values()) {
                if (room.getPositions() != null) {
                    for (Position position : room.getPositions()) {
                        if (position != null) {
                            grid.getRoomPositions().put(position, room.getId());
                        }
                    }
                }
            }
        }
    }

    private static int readPositiveDimension(Map<String, Object> gridData, String fieldName) {
        Object value = gridData.get(fieldName);
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException("Grid " + fieldName + " must be a number");
        }
        try {
            int dimension = new BigDecimal(value.toString()).intValueExact();
            if (dimension > 0) {
                return dimension;
            }
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("Grid " + fieldName + " must be a positive integer", e);
        }
        throw new IllegalArgumentException("Grid " + fieldName + " must be a positive integer");
    }

    private static String readRequiredString(Map<String, Object> gridData, String fieldName) {
        Object value = gridData.get(fieldName);
        if (!(value instanceof String) || ((String) value).isEmpty()) {
            throw new IllegalArgumentException("Grid " + fieldName + " must be a non-empty string");
        }
        return (String) value;
    }

    private static char[][] parseCells(String cellsString, int width, int height) {
        String[] lines = cellsString.split("\\n", -1);
        int lineCount = lines.length;
        if (lineCount == height + 1 && lines[height].isEmpty()) {
            lineCount = height;
        }
        if (lineCount != height) {
            throw new IllegalArgumentException("Grid cells contain " + lineCount
                    + " rows but dimensions require " + height);
        }

        // Allocate each row only after checking its actual length, not the untrusted width.
        char[][] cells = new char[height][];
        for (int y = 0; y < height; y++) {
            String line = lines[y];
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            if (line.length() != width) {
                throw new IllegalArgumentException("Grid row " + y + " contains " + line.length()
                        + " cells but dimensions require " + width);
            }
            cells[y] = line.toCharArray();
        }
        return cells;
    }

    /**
     * Regenerate story and quests for an existing grid
     */
    public boolean regenerateStoryAndQuests(String gridId, String storyTheme) {
        Grid grid = getGrid(gridId);
        if (grid == null) {
            return false;
        }

        // Get original parameters if available
        Map<String, Object> parameters = gridParametersCache.get(gridId);
        if (parameters == null) {
            parameters = new HashMap<>();
        }

        // Get seed from parameters or use current time
        long seed = System.currentTimeMillis();
        if (parameters.containsKey("seed")) {
            seed = Long.parseLong(parameters.get("seed").toString());
        }

        // Generate new story context
        StoryGenerator storyGenerator = new StoryGenerator(seed);
        Map<String, Object> gridContext = new HashMap<>();
        gridContext.put("grid", grid);
        gridContext.put("width", grid.getWidth());
        gridContext.put("height", grid.getHeight());
        gridContext.put("roomCount", grid.getRooms().size());

        String biome = "dungeon";
        if (grid.getBiomeType() != null) {
            biome = grid.getBiomeType().toString().toLowerCase();
        }

        Map<String, Object> storyContextMap = storyGenerator.generateStoryContext(gridContext, biome, storyTheme);

        if (storyContextMap != null) {
            // Create StoryContext object
            StoryContext storyContext = new StoryContext((String)storyContextMap.get("theme"));
            storyContext.setSetting(biome);
            storyContext.setMainConflict((String)storyContextMap.get("conflict"));

            // Add narrative beats
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> storyBeats = (List<Map<String, Object>>) storyContextMap.get("storyBeats");
            if (storyBeats != null) {
                for (Map<String, Object> beat : storyBeats) {
                    storyContext.addNarrativeBeat((String)beat.get("description"));
                }
            }

            // Generate narrative
            String narrative = storyGenerator.generateNarrative(storyContextMap);
            storyContext.addProperty("narrative", narrative);

            grid.setStoryContext(storyContext);
            grid.setNarrative(narrative);
        }

        // Generate new quests
        QuestGenerator questGenerator = new QuestGenerator(seed);
        gridContext.put("storyTheme", storyContextMap != null ? storyContextMap.get("theme") : null);
        gridContext.put("storyConflict", storyContextMap != null ? storyContextMap.get("conflict") : null);

        int questCount = Math.min(5, Math.max(2, grid.getRooms().size() / 3));
        List<Map<String, Object>> questDataList = questGenerator.generateQuests(gridContext, questCount);

        // Clear old quests and add new ones
        grid.getQuests().clear();
        for (Map<String, Object> questData : questDataList) {
            Quest quest = createQuestFromData(questData);
            grid.addQuest(quest);
        }

        return true;
    }

    /**
     * Creates a Quest object from quest data map
     */
    private Quest createQuestFromData(Map<String, Object> questData) {
        String id = (String) questData.get("id");
        String name = (String) questData.getOrDefault("name", "Unknown Quest");
        String category = (String) questData.getOrDefault("category", "exploration");

        // Map category to QuestType enum
        Quest.QuestType questType = Quest.QuestType.EXPLORE;
        switch (category.toLowerCase()) {
            case "kill": questType = Quest.QuestType.KILL; break;
            case "collect": questType = Quest.QuestType.COLLECTION; break;
            case "escort": questType = Quest.QuestType.ESCORT; break;
            case "puzzle": questType = Quest.QuestType.PUZZLE; break;
            case "survival": questType = Quest.QuestType.SURVIVAL; break;
            case "boss": questType = Quest.QuestType.BOSS; break;
            case "fetch": questType = Quest.QuestType.FETCH; break;
        }

        Quest quest = new Quest(id, name, questType);
        quest.setDescription((String) questData.getOrDefault("description", "Complete this quest"));

        // Set difficulty
        Integer difficulty = (Integer) questData.get("difficulty");
        if (difficulty != null) {
            quest.setDifficultyRating(difficulty);
            quest.setRecommendedLevel(Math.max(1, difficulty / 2));
        }

        // Add objectives
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> objectives = (List<Map<String, Object>>) questData.get("objectives");
        if (objectives != null) {
            for (Map<String, Object> objData : objectives) {
                QuestObjective objective = createObjectiveFromData(objData);
                quest.addObjective(objective);
            }
        }

        // Add rewards
        @SuppressWarnings("unchecked")
        Map<String, Object> rewards = (Map<String, Object>) questData.get("rewards");
        if (rewards != null) {
            quest.setRewards(rewards);
        }

        return quest;
    }

    /**
     * Creates a QuestObjective from data map
     */
    private QuestObjective createObjectiveFromData(Map<String, Object> objData) {
        String id = (String) objData.get("id");
        String description = (String) objData.getOrDefault("description", "Complete objective");
        String type = (String) objData.get("type");

        // Map string type to ObjectiveType enum
        QuestObjective.ObjectiveType objectiveType = QuestObjective.ObjectiveType.REACH_LOCATION;
        switch (type) {
            case "kill": objectiveType = QuestObjective.ObjectiveType.KILL_ENTITY; break;
            case "collect": objectiveType = QuestObjective.ObjectiveType.COLLECT_ITEM; break;
            case "reach": objectiveType = QuestObjective.ObjectiveType.REACH_LOCATION; break;
            case "interact": objectiveType = QuestObjective.ObjectiveType.INTERACT_OBJECT; break;
            case "puzzle": objectiveType = QuestObjective.ObjectiveType.SOLVE_PUZZLE; break;
            case "escort": objectiveType = QuestObjective.ObjectiveType.ESCORT_NPC; break;
            case "discover": objectiveType = QuestObjective.ObjectiveType.DISCOVER_SECRET; break;
            case "survive": objectiveType = QuestObjective.ObjectiveType.SURVIVE_TIME; break;
            case "talk": objectiveType = QuestObjective.ObjectiveType.TALK_TO_NPC; break;
            case "activate": objectiveType = QuestObjective.ObjectiveType.ACTIVATE_MECHANISM; break;
        }

        QuestObjective objective = new QuestObjective(id, description, objectiveType);

        // Set target
        String targetId = (String) objData.get("target");
        if (targetId != null) {
            objective.setTargetId(targetId);
        }

        // Set count
        Integer count = (Integer) objData.get("count");
        if (count != null) {
            objective.setRequiredCount(count);
        }

        // Set position if available
        if (objData.containsKey("position")) {
            Position pos = (Position) objData.get("position");
            if (pos != null) {
                objective.setTargetPosition(pos);
            }
        }

        return objective;
    }
    
    /**
     * Get a grid by its ID
     */
    public Grid getGrid(String gridId) {
        ManagedDraft draft = managedDrafts.get(gridId);
        return draft != null ? draft.grid() : gridCache.get(gridId);
    }
}
