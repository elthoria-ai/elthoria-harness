package ai.elthoria.mcp;

import ai.elthoria.grid.model.*;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.dto.SavedGridDTO;
import ai.elthoria.services.GridService;
import ai.elthoria.services.SavedGridService;
import ai.elthoria.services.TTRPGMapFormatter;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.grid.model.Entity;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for Grid and Map Management.
 *
 * Provides tools for:
 * - Generating grids
 * - Parsing ANTLR grid DSL
 * - Saving and loading grids
 * - Generating TTRPG map text
 */
@Component
public class GridMcpTools {

    @Autowired
    private GridService gridService;

    @Autowired
    private SavedGridService savedGridService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                generateGridTool(),
                parseAntlrGridTool(),
                saveGridTool(),
                loadGridTool(),
                listSavedGridsTool(),
                getGridAntlrTextTool(),
                generateTtrpgMapTool(),
                // Grid update tools
                updateGridCellTool(),
                getGridCellTool(),
                addEntityToGridTool(),
                removeEntityFromGridTool(),
                moveEntityOnGridTool(),
                listGridEntitiesTool(),
                getGridInfoTool(),
                // Procedural layout tools
                generateProceduralLayoutTool(),
                getGridAsciiTool(),
                updateGridCellsBatchTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification generateGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "width": {
                        "type": "integer",
                        "description": "Grid width in cells",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "height": {
                        "type": "integer",
                        "description": "Grid height in cells",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "terrain_type": {
                        "type": "string",
                        "enum": ["DUNGEON", "CAVE", "FOREST", "PLAINS", "TOWN"],
                        "description": "Type of terrain to generate"
                    }
                },
                "required": ["width", "height"]
            }
            """;

        Tool tool = new Tool(
                "generate_grid",
                "Generate a tactical battle grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Integer width = McpToolRegistry.getRequiredInt(args, "width");
                        Integer height = McpToolRegistry.getRequiredInt(args, "height");
                        String terrainType = McpToolRegistry.getOptionalString(args, "terrain_type");

                        // Validate dimensions
                        if (width < 5 || width > 100 || height < 5 || height > 100) {
                            return McpToolRegistry.errorResult("Grid dimensions must be between 5 and 100");
                        }

                        // GridService.generateGrid returns a gridId (String), not Grid
                        String gridId = gridService.generateGrid(
                                width,
                                height,
                                terrainType != null ? terrainType : "dungeon",
                                System.currentTimeMillis(), // seed
                                "default", // algorithm
                                new HashMap<>() // parameters
                        );

                        Grid grid = gridService.getGrid(gridId);
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("width", width);
                        result.put("height", height);
                        result.put("terrain_type", terrainType != null ? terrainType : "DUNGEON");
                        result.put("generated", true);

                        if (grid != null) {
                            result.put("ascii_map", grid.toString());

                            // Generate full ANTLR text with descriptions
                            String antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                                    grid, "Generated Map", "System", "Campaign Builder",
                                    new HashMap<>());
                            result.put("map_text", antlrText);
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification parseAntlrGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "antlr_text": {
                        "type": "string",
                        "description": "ANTLR grid DSL text to parse"
                    }
                },
                "required": ["antlr_text"]
            }
            """;

        Tool tool = new Tool(
                "parse_antlr_grid",
                "Parse ANTLR grid DSL text into a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String antlrText = McpToolRegistry.getRequiredString(args, "antlr_text");

                        // Generate grid from TTRPG map text, returns gridId
                        String gridId = gridService.generateFromTTRPGMapString(antlrText);
                        Grid grid = gridService.getGrid(gridId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("width", grid != null ? grid.getWidth() : 0);
                        result.put("height", grid != null ? grid.getHeight() : 0);
                        result.put("parsed", true);

                        // Include entity count if available
                        if (grid != null && grid.getEntities() != null) {
                            result.put("entity_count", grid.getEntities().size());
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to parse ANTLR text: " + e.getMessage());
                    }
                }
        );
    }

    private static String expectedRevision(Map<String, Object> args) {
        if (args.containsKey("boardRevision") && args.containsKey("expected_revision"))
            throw ai.elthoria.services.board.TacticalBoardService.invalid("Supply only one revision field");
        Object value = args.containsKey("boardRevision") ? args.get("boardRevision") : args.get("expected_revision");
        if (value != null && !(value instanceof String)) throw ai.elthoria.services.board.TacticalBoardService.invalid("Revision must be a string");
        return (String) value;
    }

    private McpServerFeatures.SyncToolSpecification saveGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID to save"
                    },
                    "expected_revision": {"type":"string", "description":"Loaded boardRevision; required for managed grids"},
                    "boardRevision": {"type":"string"},
                    "name": {
                        "type": "string",
                        "description": "Name for the saved grid"
                    },
                    "description": {
                        "type": "string",
                        "description": "Description of the grid"
                    },
                    "tags": {
                        "type": "array",
                        "items": {"type": "string"},
                        "description": "Tags for categorizing the grid"
                    }
                },
                "required": ["grid_id", "name"]
            }
            """;

        Tool tool = new Tool(
                "save_grid",
                "Save a grid to the database for later use",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        String description = McpToolRegistry.getOptionalString(args, "description");

                        @SuppressWarnings("unchecked")
                        List<String> tags = (List<String>) args.get("tags");
                        String tagsStr = tags != null ? String.join(",", tags) : "";

                        // SavedGridService.saveGrid returns SavedGridDTO
                        SavedGridDTO savedGrid = savedGridService.saveGrid(
                                gridId,
                                name,
                                description != null ? description : "",
                                "", // campaign name
                                tagsStr,
                                null, // discoveryState
                                expectedRevision(args)
                        );

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("saved_grid_id", savedGrid.getId());
                        result.put("savedGridId", savedGrid.getId());
                        result.put("boardRevision", savedGrid.getBoardRevision());
                        result.put("name", savedGrid.getName());
                        result.put("description", savedGrid.getDescription());
                        result.put("saved", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (ai.elthoria.services.board.TacticalBoardException e) {
                        io.modelcontextprotocol.spec.McpSchema.CallToolResult payload = McpToolRegistry.successResult(
                                Map.of("code", e.code(), "message", e.getMessage()), objectMapper);
                        return new io.modelcontextprotocol.spec.McpSchema.CallToolResult(payload.content(), true);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification loadGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "saved_grid_id": {
                        "type": "integer",
                        "description": "Saved grid ID to load"
                    }
                },
                "required": ["saved_grid_id"]
            }
            """;

        Tool tool = new Tool(
                "load_grid",
                "Load a saved grid from the database",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long savedGridId = McpToolRegistry.getRequiredLong(args, "saved_grid_id");

                        SavedGridDTO savedGrid = savedGridService.getGridById(savedGridId);
                        if (savedGrid == null) {
                            return McpToolRegistry.errorResult("Saved grid not found: " + savedGridId);
                        }

                        // Load the grid into memory - returns Map with gridId
                        Map<String, Object> loadResult = savedGridService.loadGrid(savedGridId);
                        String gridId = (String) loadResult.get("gridId");
                        Grid grid = gridService.getGrid(gridId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("saved_grid_id", savedGrid.getId());
                        result.put("savedGridId", savedGrid.getId());
                        result.put("boardRevision", savedGrid.getBoardRevision());
                        result.put("name", savedGrid.getName());
                        result.put("grid_id", gridId);
                        result.put("boardRevision", loadResult.get("boardRevision"));
                        result.put("width", grid != null ? grid.getWidth() : savedGrid.getWidth());
                        result.put("height", grid != null ? grid.getHeight() : savedGrid.getHeight());
                        result.put("loaded", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listSavedGridsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Optional explicit campaign filter. Omit to list recent grids across campaigns, including unowned drafts."
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_saved_grids",
                "List recent saved grid metadata and board revisions for explicit tactical activation. Optional campaign_id filters owned grids.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Object requestedCampaign = args.get("campaign_id");
                        Long campaignId = null;
                        if (requestedCampaign != null) {
                            if (!(requestedCampaign instanceof Number number)) throw new IllegalArgumentException("campaign_id must be an integer");
                            campaignId = new java.math.BigDecimal(number.toString()).longValueExact();
                            if (campaignId <= 0 || campaignId > 9_007_199_254_740_991L) throw new IllegalArgumentException("Invalid campaign_id");
                        }
                        List<SavedGridDTO> grids = campaignId == null ? savedGridService.getRecentGrids(50)
                                : savedGridService.getRecentGridsForGame(campaignId, 50);

                        List<Map<String, Object>> results = new ArrayList<>();
                        for (SavedGridDTO grid : grids) {
                            if (campaignId != null && !campaignId.equals(grid.getGameId())) continue;
                            Map<String, Object> gridInfo = new LinkedHashMap<>();
                            gridInfo.put("id", grid.getId());
                            gridInfo.put("grid_id", grid.getGridId());
                            gridInfo.put("campaign_id", grid.getGameId());
                            gridInfo.put("board_revision", grid.getBoardRevision());
                            gridInfo.put("tactical_managed", grid.isTacticalManaged());
                            gridInfo.put("name", grid.getName());
                            gridInfo.put("description", grid.getDescription());
                            gridInfo.put("tags", grid.getTags());
                            results.add(gridInfo);
                        }

                        return McpToolRegistry.successResult(results, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getGridAntlrTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID to get ANTLR text for"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "get_grid_antlr_text",
                "Get the ANTLR DSL text representation of a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        // Get TTRPG map text for the grid
                        String antlrText = gridService.getTTRPGMap(gridId);
                        if (antlrText == null) {
                            // Generate TTRPG map from grid if not in cache
                            String mapId = gridService.generateTTRPGMap(
                                    gridId, "Generated Map", "System", "Campaign Builder", new HashMap<>()
                            );
                            antlrText = gridService.getTTRPGMap(mapId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("antlr_text", antlrText != null ? antlrText : "");

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateTtrpgMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID to generate TTRPG map from"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "generate_ttrpg_map",
                "Generate TTRPG map text from a grid (includes stat blocks, encounters)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        // generateTTRPGMap returns a mapId, need to get the content
                        String mapId = gridService.generateTTRPGMap(
                                gridId, "Generated Map", "System", "Campaign Builder", new HashMap<>()
                        );
                        String mapText = gridService.getTTRPGMap(mapId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("map_id", mapId);
                        result.put("ttrpg_map_text", mapText != null ? mapText : "");
                        result.put("generated", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateGridCellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    },
                    "x": {
                        "type": "integer",
                        "description": "X coordinate"
                    },
                    "y": {
                        "type": "integer",
                        "description": "Y coordinate"
                    },
                    "cell_type": {
                        "type": "string",
                        "description": "Cell type character (e.g., '#' for wall, '.' for floor, '~' for water)"
                    }
                },
                "required": ["grid_id", "x", "y", "cell_type"]
            }
            """;

        Tool tool = new Tool(
                "update_grid_cell",
                "Update a single cell in a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Integer x = McpToolRegistry.getRequiredInt(args, "x");
                        Integer y = McpToolRegistry.getRequiredInt(args, "y");
                        String cellTypeStr = McpToolRegistry.getRequiredString(args, "cell_type");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        // Validate coordinates
                        if (x < 0 || x >= grid.getWidth() || y < 0 || y >= grid.getHeight()) {
                            return McpToolRegistry.errorResult("Coordinates out of bounds. Grid is " + grid.getWidth() + "x" + grid.getHeight());
                        }

                        // Get the first character of the cell type
                        char cellType = cellTypeStr.charAt(0);
                        grid.setCellType(x, y, cellType);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("x", x);
                        result.put("y", y);
                        result.put("new_cell_type", String.valueOf(cellType));
                        result.put("updated", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getGridCellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    },
                    "x": {
                        "type": "integer",
                        "description": "X coordinate"
                    },
                    "y": {
                        "type": "integer",
                        "description": "Y coordinate"
                    }
                },
                "required": ["grid_id", "x", "y"]
            }
            """;

        Tool tool = new Tool(
                "get_grid_cell",
                "Get information about a specific cell in a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Integer x = McpToolRegistry.getRequiredInt(args, "x");
                        Integer y = McpToolRegistry.getRequiredInt(args, "y");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        Position pos = new Position(x, y);
                        char cellType = grid.getCellType(x, y);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("x", x);
                        result.put("y", y);
                        result.put("cell_type", String.valueOf(cellType));

                        // Check for entities at this position
                        Entity entity = grid.getEntity(pos);
                        if (entity != null) {
                            Map<String, Object> entityInfo = new LinkedHashMap<>();
                            entityInfo.put("id", entity.getId());
                            entityInfo.put("name", entity.getName());
                            entityInfo.put("type", entity.getType());
                            result.put("entity", entityInfo);
                        }

                        // Check for traps
                        if (grid.getTrap(pos) != null) {
                            result.put("has_trap", true);
                        }

                        // Check for loot
                        if (grid.getLoot(pos) != null) {
                            result.put("has_loot", true);
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addEntityToGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    },
                    "x": {
                        "type": "integer",
                        "description": "X coordinate"
                    },
                    "y": {
                        "type": "integer",
                        "description": "Y coordinate"
                    },
                    "entity_name": {
                        "type": "string",
                        "description": "Name of the entity"
                    },
                    "entity_type": {
                        "type": "string",
                        "description": "Type of entity (e.g., 'monster', 'npc', 'player')"
                    },
                    "hp": {
                        "type": "integer",
                        "description": "Hit points (optional)"
                    },
                    "ac": {
                        "type": "integer",
                        "description": "Armor class (optional)"
                    }
                },
                "required": ["grid_id", "x", "y", "entity_name", "entity_type"]
            }
            """;

        Tool tool = new Tool(
                "add_entity_to_grid",
                "Add an entity (monster, NPC, etc.) to a grid position",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Integer x = McpToolRegistry.getRequiredInt(args, "x");
                        Integer y = McpToolRegistry.getRequiredInt(args, "y");
                        String entityName = McpToolRegistry.getRequiredString(args, "entity_name");
                        String entityType = McpToolRegistry.getRequiredString(args, "entity_type");
                        Integer hp = McpToolRegistry.getOptionalInt(args, "hp");
                        Integer ac = McpToolRegistry.getOptionalInt(args, "ac");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        // Validate coordinates
                        if (x < 0 || x >= grid.getWidth() || y < 0 || y >= grid.getHeight()) {
                            return McpToolRegistry.errorResult("Coordinates out of bounds");
                        }

                        Position pos = new Position(x, y);

                        // Check if position already has an entity
                        if (grid.getEntity(pos) != null) {
                            return McpToolRegistry.errorResult("Position already occupied by another entity");
                        }

                        // Create entity with required constructor parameters
                        String entityId = "entity_" + System.currentTimeMillis();
                        Entity entity = new Entity(entityId, entityType, entityName);
                        entity.setPosition(pos);

                        // Create stat block for HP/AC if provided
                        if (hp != null || ac != null) {
                            ParsedAntlrData.EntityStatBlock statBlock = new ParsedAntlrData.EntityStatBlock();
                            statBlock.setId(entityId);
                            statBlock.setName(entityName);
                            statBlock.setType(entityType);
                            if (hp != null) {
                                statBlock.setHp(hp);
                            }
                            if (ac != null) {
                                statBlock.setAc(ac);
                            }
                            entity.setStatBlock(statBlock);
                        }

                        grid.addEntity(pos, entity);

                        // Mark cell as entity position
                        grid.setCellType(x, y, 'E');

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("entity_id", entity.getId());
                        result.put("name", entity.getName());
                        result.put("position", Map.of("x", x, "y", y));
                        result.put("added", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification removeEntityFromGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    },
                    "x": {
                        "type": "integer",
                        "description": "X coordinate of the entity"
                    },
                    "y": {
                        "type": "integer",
                        "description": "Y coordinate of the entity"
                    }
                },
                "required": ["grid_id", "x", "y"]
            }
            """;

        Tool tool = new Tool(
                "remove_entity_from_grid",
                "Remove an entity from a grid position",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Integer x = McpToolRegistry.getRequiredInt(args, "x");
                        Integer y = McpToolRegistry.getRequiredInt(args, "y");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        Position pos = new Position(x, y);
                        Entity entity = grid.getEntity(pos);

                        if (entity == null) {
                            return McpToolRegistry.errorResult("No entity at position (" + x + ", " + y + ")");
                        }

                        String entityId = entity.getId();
                        String entityName = entity.getName();

                        // Remove entity
                        grid.getEntities().remove(pos);

                        // Reset cell to floor
                        grid.setCellType(x, y, '.');

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("removed_entity_id", entityId);
                        result.put("removed_entity_name", entityName);
                        result.put("position", Map.of("x", x, "y", y));
                        result.put("removed", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification moveEntityOnGridTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    },
                    "from_x": {
                        "type": "integer",
                        "description": "Current X coordinate of the entity"
                    },
                    "from_y": {
                        "type": "integer",
                        "description": "Current Y coordinate of the entity"
                    },
                    "to_x": {
                        "type": "integer",
                        "description": "Target X coordinate"
                    },
                    "to_y": {
                        "type": "integer",
                        "description": "Target Y coordinate"
                    }
                },
                "required": ["grid_id", "from_x", "from_y", "to_x", "to_y"]
            }
            """;

        Tool tool = new Tool(
                "move_entity_on_grid",
                "Move an entity from one position to another on the grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Integer fromX = McpToolRegistry.getRequiredInt(args, "from_x");
                        Integer fromY = McpToolRegistry.getRequiredInt(args, "from_y");
                        Integer toX = McpToolRegistry.getRequiredInt(args, "to_x");
                        Integer toY = McpToolRegistry.getRequiredInt(args, "to_y");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        // Validate coordinates
                        if (toX < 0 || toX >= grid.getWidth() || toY < 0 || toY >= grid.getHeight()) {
                            return McpToolRegistry.errorResult("Target coordinates out of bounds");
                        }

                        Position fromPos = new Position(fromX, fromY);
                        Position toPos = new Position(toX, toY);

                        Entity entity = grid.getEntity(fromPos);
                        if (entity == null) {
                            return McpToolRegistry.errorResult("No entity at position (" + fromX + ", " + fromY + ")");
                        }

                        // Check if target position is occupied
                        if (grid.getEntity(toPos) != null) {
                            return McpToolRegistry.errorResult("Target position is occupied by another entity");
                        }

                        // Check if target is walkable (not a wall)
                        char targetCell = grid.getCellType(toX, toY);
                        if (targetCell == '#') {
                            return McpToolRegistry.errorResult("Cannot move to wall position");
                        }

                        // Move entity
                        grid.getEntities().remove(fromPos);
                        entity.setPosition(toPos);
                        grid.addEntity(toPos, entity);

                        // Update cells
                        grid.setCellType(fromX, fromY, '.');
                        grid.setCellType(toX, toY, 'E');

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("entity_id", entity.getId());
                        result.put("entity_name", entity.getName());
                        result.put("from", Map.of("x", fromX, "y", fromY));
                        result.put("to", Map.of("x", toX, "y", toY));
                        result.put("moved", true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listGridEntitiesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "list_grid_entities",
                "List all entities on a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        List<Map<String, Object>> entities = new ArrayList<>();
                        for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                            Position pos = entry.getKey();
                            Entity entity = entry.getValue();

                            Map<String, Object> entityInfo = new LinkedHashMap<>();
                            entityInfo.put("id", entity.getId());

                            // Get name from stat block (more descriptive) or entity
                            ParsedAntlrData.EntityStatBlock statBlock = entity.getStatBlock();
                            if (statBlock != null && statBlock.getName() != null && !statBlock.getName().isEmpty()) {
                                entityInfo.put("name", statBlock.getName());
                            } else {
                                entityInfo.put("name", entity.getName());
                            }
                            entityInfo.put("type", entity.getType());
                            entityInfo.put("symbol", String.valueOf(entity.getSymbol()));
                            entityInfo.put("position", Map.of("x", pos.getX(), "y", pos.getY()));

                            // Get HP and AC from stat block if available
                            if (statBlock != null) {
                                if (statBlock.getHp() != null) {
                                    entityInfo.put("hp", statBlock.getHp());
                                }
                                if (statBlock.getAc() != null) {
                                    entityInfo.put("ac", statBlock.getAc());
                                }
                                if (statBlock.getSize() != null) {
                                    entityInfo.put("size", statBlock.getSize());
                                }
                                if (statBlock.getAlignment() != null) {
                                    entityInfo.put("alignment", statBlock.getAlignment());
                                }
                            }

                            // Include CR if available
                            if (entity.getChallengeRating() != null) {
                                entityInfo.put("cr", entity.getChallengeRating());
                            } else if (statBlock != null && statBlock.getCr() != null) {
                                entityInfo.put("cr", statBlock.getCr());
                            }

                            entities.add(entityInfo);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("entity_count", entities.size());
                        result.put("entities", entities);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getGridInfoTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "get_grid_info",
                "Get detailed information about a grid",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("width", grid.getWidth());
                        result.put("height", grid.getHeight());
                        result.put("biome_type", grid.getBiomeType() != null ? grid.getBiomeType().name() : "DUNGEON");
                        result.put("entity_count", grid.getEntities() != null ? grid.getEntities().size() : 0);
                        result.put("trap_count", grid.getTraps() != null ? grid.getTraps().size() : 0);
                        result.put("loot_count", grid.getLoot() != null ? grid.getLoot().size() : 0);
                        result.put("room_count", grid.getRooms() != null ? grid.getRooms().size() : 0);
                        result.put("passage_count", grid.getPassages() != null ? grid.getPassages().size() : 0);

                        // Include entrance/exit if set
                        if (grid.getEntrancePosition() != null) {
                            result.put("entrance", Map.of("x", grid.getEntrancePosition().getX(), "y", grid.getEntrancePosition().getY()));
                        }
                        if (grid.getExitPosition() != null) {
                            result.put("exit", Map.of("x", grid.getExitPosition().getX(), "y", grid.getExitPosition().getY()));
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateProceduralLayoutTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "width": {
                        "type": "integer",
                        "description": "Grid width in cells",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "height": {
                        "type": "integer",
                        "description": "Grid height in cells",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "biome": {
                        "type": "string",
                        "enum": ["DUNGEON", "CAVE", "FOREST", "DESERT", "SWAMP", "PLAINS", "TOWN"],
                        "description": "Biome type for terrain generation"
                    },
                    "algorithm": {
                        "type": "string",
                        "enum": ["rooms_corridors", "cellular_automata", "default"],
                        "description": "Generation algorithm to use"
                    },
                    "room_count": {
                        "type": "integer",
                        "description": "Target number of rooms (hint for the generator)",
                        "minimum": 1,
                        "maximum": 30
                    },
                    "corridor_style": {
                        "type": "string",
                        "enum": ["straight", "winding"],
                        "description": "Style of corridors between rooms"
                    },
                    "seed": {
                        "type": "integer",
                        "description": "Random seed for reproducible generation. Different seeds produce different layouts."
                    },
                    "theme": {
                        "type": "string",
                        "description": "Descriptive theme like 'abandoned temple', 'goblin warren', 'crystal cavern' (metadata only, returned in response)"
                    }
                },
                "required": ["width", "height"]
            }
            """;

        Tool tool = new Tool(
                "generate_procedural_layout",
                "Generate a procedural map layout and return the full ASCII map with room details. " +
                "Unlike generate_grid, this tool returns the complete ASCII representation so you can " +
                "see and evaluate the layout. Use different seeds to generate varied layouts for comparison.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Integer width = McpToolRegistry.getRequiredInt(args, "width");
                        Integer height = McpToolRegistry.getRequiredInt(args, "height");
                        String biome = McpToolRegistry.getOptionalString(args, "biome");
                        String algorithm = McpToolRegistry.getOptionalString(args, "algorithm");
                        String corridorStyle = McpToolRegistry.getOptionalString(args, "corridor_style");
                        Integer roomCount = McpToolRegistry.getOptionalInt(args, "room_count");
                        String theme = McpToolRegistry.getOptionalString(args, "theme");

                        // Validate dimensions
                        if (width < 5 || width > 100 || height < 5 || height > 100) {
                            return McpToolRegistry.errorResult("Grid dimensions must be between 5 and 100");
                        }

                        // Build parameters map
                        Map<String, Object> params = new HashMap<>();
                        if (corridorStyle != null) {
                            params.put("corridorStyle", corridorStyle);
                        }
                        if (roomCount != null) {
                            params.put("roomCount", roomCount);
                        }

                        // Determine seed
                        long seed;
                        Object seedArg = args.get("seed");
                        if (seedArg != null) {
                            seed = ((Number) seedArg).longValue();
                        } else {
                            seed = System.currentTimeMillis();
                        }

                        String gridId = gridService.generateGrid(
                                width, height,
                                biome != null ? biome.toLowerCase() : "dungeon",
                                seed,
                                algorithm != null ? algorithm : "default",
                                params
                        );

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid generation failed - grid not found after generation");
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        // Use toString() to include entity/trap/puzzle/loot markers on the map
                        result.put("ascii_map", grid.toString());
                        result.put("width", grid.getWidth());
                        result.put("height", grid.getHeight());
                        result.put("biome", biome != null ? biome : "DUNGEON");
                        if (theme != null) {
                            result.put("theme", theme);
                        }
                        result.put("seed", seed);

                        // Generate full ANTLR text with all descriptions
                        Map<String, Object> fmtParams = new HashMap<>();
                        fmtParams.put("seed", seed);
                        if (algorithm != null) fmtParams.put("algorithm", algorithm);
                        String antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                                grid, theme != null ? theme : "Generated Map", "System",
                                "Campaign Builder", fmtParams);
                        result.put("map_text", antlrText);

                        // Room details
                        List<Map<String, Object>> roomList = new ArrayList<>();
                        if (grid.getRooms() != null) {
                            for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
                                Room room = entry.getValue();
                                Map<String, Object> roomInfo = new LinkedHashMap<>();
                                roomInfo.put("id", entry.getKey());
                                if (room.getDescription() != null && !room.getDescription().isEmpty()) {
                                    roomInfo.put("description", room.getDescription());
                                }
                                Position center = room.getCenterPosition() != null
                                        ? room.getCenterPosition()
                                        : room.calculateCenterPosition();
                                if (center != null) {
                                    roomInfo.put("center", Map.of("x", center.getX(), "y", center.getY()));
                                }
                                roomInfo.put("cell_count", room.getPositions() != null ? room.getPositions().size() : 0);
                                roomList.add(roomInfo);
                            }
                        }
                        result.put("rooms", roomList);
                        result.put("room_count", roomList.size());

                        // Passage count
                        result.put("passage_count", grid.getPassages() != null ? grid.getPassages().size() : 0);

                        // Trap details
                        if (grid.getTraps() != null && !grid.getTraps().isEmpty()) {
                            List<Map<String, Object>> trapList = new ArrayList<>();
                            for (Map.Entry<Position, Trap> entry : grid.getTraps().entrySet()) {
                                Trap trap = entry.getValue();
                                Map<String, Object> trapInfo = new LinkedHashMap<>();
                                trapInfo.put("id", trap.getId());
                                trapInfo.put("type", trap.getType());
                                trapInfo.put("position", Map.of("x", entry.getKey().getX(), "y", entry.getKey().getY()));
                                if (trap.getDescription() != null) trapInfo.put("description", trap.getDescription());
                                if (trap.getProperties() != null && !trap.getProperties().isEmpty()) trapInfo.put("properties", trap.getProperties());
                                trapList.add(trapInfo);
                            }
                            result.put("traps", trapList);
                        }

                        // Puzzle details
                        if (grid.getPuzzles() != null && !grid.getPuzzles().isEmpty()) {
                            List<Map<String, Object>> puzzleList = new ArrayList<>();
                            for (Map.Entry<Position, Puzzle> entry : grid.getPuzzles().entrySet()) {
                                Puzzle puzzle = entry.getValue();
                                Map<String, Object> puzzleInfo = new LinkedHashMap<>();
                                puzzleInfo.put("id", puzzle.getId());
                                puzzleInfo.put("type", puzzle.getType());
                                puzzleInfo.put("position", Map.of("x", entry.getKey().getX(), "y", entry.getKey().getY()));
                                if (puzzle.getDescription() != null) puzzleInfo.put("description", puzzle.getDescription());
                                if (puzzle.getProperties() != null && !puzzle.getProperties().isEmpty()) puzzleInfo.put("properties", puzzle.getProperties());
                                puzzleList.add(puzzleInfo);
                            }
                            result.put("puzzles", puzzleList);
                        }

                        // Loot details
                        if (grid.getLoot() != null && !grid.getLoot().isEmpty()) {
                            List<Map<String, Object>> lootList = new ArrayList<>();
                            for (Map.Entry<Position, LootContainer> entry : grid.getLoot().entrySet()) {
                                LootContainer loot = entry.getValue();
                                Map<String, Object> lootInfo = new LinkedHashMap<>();
                                lootInfo.put("id", loot.getId());
                                lootInfo.put("position", Map.of("x", entry.getKey().getX(), "y", entry.getKey().getY()));
                                if (loot.getDescription() != null) lootInfo.put("description", loot.getDescription());
                                if (loot.getItems() != null && loot.getItems().length > 0) lootInfo.put("items", loot.getItems());
                                if (loot.getProperties() != null && !loot.getProperties().isEmpty()) lootInfo.put("properties", loot.getProperties());
                                lootList.add(lootInfo);
                            }
                            result.put("loot", lootList);
                        }

                        // Interactive object details
                        if (grid.getObjects() != null && !grid.getObjects().isEmpty()) {
                            List<Map<String, Object>> objectList = new ArrayList<>();
                            for (Map.Entry<Position, InteractiveObject> entry : grid.getObjects().entrySet()) {
                                InteractiveObject obj = entry.getValue();
                                Map<String, Object> objInfo = new LinkedHashMap<>();
                                objInfo.put("id", obj.getId());
                                objInfo.put("type", obj.getType());
                                objInfo.put("position", Map.of("x", entry.getKey().getX(), "y", entry.getKey().getY()));
                                if (obj.getDescription() != null) objInfo.put("description", obj.getDescription());
                                if (obj.getProperties() != null && !obj.getProperties().isEmpty()) objInfo.put("properties", obj.getProperties());
                                objectList.add(objInfo);
                            }
                            result.put("interactive_objects", objectList);
                        }

                        // Obstacle details
                        if (grid.getObstacles() != null && !grid.getObstacles().isEmpty()) {
                            List<Map<String, Object>> obstacleList = new ArrayList<>();
                            for (Map.Entry<String, Obstacle> entry : grid.getObstacles().entrySet()) {
                                Obstacle obs = entry.getValue();
                                Map<String, Object> obsInfo = new LinkedHashMap<>();
                                obsInfo.put("id", obs.getId());
                                obsInfo.put("type", obs.getType());
                                if (obs.getMainPosition() != null) {
                                    obsInfo.put("position", Map.of("x", obs.getMainPosition().getX(), "y", obs.getMainPosition().getY()));
                                }
                                if (obs.getProperties() != null && !obs.getProperties().isEmpty()) obsInfo.put("properties", obs.getProperties());
                                obstacleList.add(obsInfo);
                            }
                            result.put("obstacles", obstacleList);
                        }

                        // Entrance/exit
                        if (grid.getEntrancePosition() != null) {
                            result.put("entrance", Map.of(
                                    "x", grid.getEntrancePosition().getX(),
                                    "y", grid.getEntrancePosition().getY()));
                        }
                        if (grid.getExitPosition() != null) {
                            result.put("exit", Map.of(
                                    "x", grid.getExitPosition().getX(),
                                    "y", grid.getExitPosition().getY()));
                        }

                        // Entity details with names, CR, HP, AC
                        if (grid.getEntities() != null && !grid.getEntities().isEmpty()) {
                            List<Map<String, Object>> entityList = new ArrayList<>();
                            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                                Entity entity = entry.getValue();
                                if ("passage".equals(entity.getType())) continue;

                                Map<String, Object> entityInfo = new LinkedHashMap<>();
                                entityInfo.put("id", entity.getId());
                                entityInfo.put("x", entry.getKey().getX());
                                entityInfo.put("y", entry.getKey().getY());
                                entityInfo.put("symbol", String.valueOf(entity.getSymbol()));

                                ParsedAntlrData.EntityStatBlock esb = entity.getStatBlock();
                                if (esb != null && esb.getName() != null) {
                                    entityInfo.put("name", esb.getName());
                                } else {
                                    entityInfo.put("name", entity.getName());
                                }
                                entityInfo.put("type", entity.getType());

                                if (entity.getChallengeRating() != null) {
                                    entityInfo.put("cr", entity.getChallengeRating());
                                } else if (esb != null && esb.getCr() != null) {
                                    entityInfo.put("cr", esb.getCr());
                                }
                                if (esb != null) {
                                    if (esb.getHp() != null) entityInfo.put("hp", esb.getHp());
                                    if (esb.getAc() != null) entityInfo.put("ac", esb.getAc());
                                    if (esb.getSize() != null) entityInfo.put("size", esb.getSize());
                                    if (esb.getAlignment() != null) entityInfo.put("alignment", esb.getAlignment());
                                }

                                entityList.add(entityInfo);
                            }
                            result.put("entities", entityList);
                            result.put("entity_count", entityList.size());
                        }

                        // Legend
                        result.put("legend", Map.of(
                                ".", "floor",
                                "#", "wall",
                                "~", "water",
                                "^", "rubble/difficult terrain",
                                "+", "door",
                                ",", "vegetation/grass",
                                "T", "tree",
                                "E", "entity",
                                "S", "entrance/start",
                                "X", "exit"
                        ));

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to generate procedural layout: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getGridAsciiTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID to retrieve ASCII layout for"
                    },
                    "show_entities": {
                        "type": "boolean",
                        "description": "Whether to overlay entity positions on the map (default: true)"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "get_grid_ascii",
                "Retrieve the full ASCII layout of an existing grid. Use this to inspect a grid " +
                "after modifications or to re-examine a previously generated layout.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");
                        Object showEntitiesArg = args.get("show_entities");
                        boolean showEntities = showEntitiesArg == null || Boolean.TRUE.equals(showEntitiesArg);

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);

                        // Always use toString() to show entity/trap/puzzle/loot markers
                        result.put("ascii_map", grid.toString());

                        result.put("width", grid.getWidth());
                        result.put("height", grid.getHeight());

                        // Entity positions
                        List<Map<String, Object>> entityPositions = new ArrayList<>();
                        if (grid.getEntities() != null) {
                            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                                Position pos = entry.getKey();
                                Entity entity = entry.getValue();
                                if ("passage".equals(entity.getType())) continue;

                                Map<String, Object> entityInfo = new LinkedHashMap<>();
                                entityInfo.put("x", pos.getX());
                                entityInfo.put("y", pos.getY());
                                entityInfo.put("symbol", String.valueOf(entity.getSymbol()));

                                // Get name from stat block or entity
                                ParsedAntlrData.EntityStatBlock sb = entity.getStatBlock();
                                if (sb != null && sb.getName() != null) {
                                    entityInfo.put("name", sb.getName());
                                } else {
                                    entityInfo.put("name", entity.getName());
                                }
                                entityInfo.put("type", entity.getType());

                                // Add combat stats
                                if (entity.getChallengeRating() != null) {
                                    entityInfo.put("cr", entity.getChallengeRating());
                                } else if (sb != null && sb.getCr() != null) {
                                    entityInfo.put("cr", sb.getCr());
                                }
                                if (sb != null) {
                                    if (sb.getHp() != null) entityInfo.put("hp", sb.getHp());
                                    if (sb.getAc() != null) entityInfo.put("ac", sb.getAc());
                                    if (sb.getSize() != null) entityInfo.put("size", sb.getSize());
                                    if (sb.getAlignment() != null) entityInfo.put("alignment", sb.getAlignment());
                                }

                                entityPositions.add(entityInfo);
                            }
                        }
                        result.put("entity_positions", entityPositions);

                        result.put("room_count", grid.getRooms() != null ? grid.getRooms().size() : 0);
                        result.put("entity_count", entityPositions.size());

                        // Generate full ANTLR text with all descriptions
                        String antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                                grid, "Generated Map", "System", "Campaign Builder",
                                new HashMap<>());
                        result.put("map_text", antlrText);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to get grid ASCII: " + e.getMessage());
                    }
                }
        );
    }

    @SuppressWarnings("unchecked")
    private McpServerFeatures.SyncToolSpecification updateGridCellsBatchTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Grid ID to modify"
                    },
                    "updates": {
                        "type": "array",
                        "description": "List of individual cell updates",
                        "items": {
                            "type": "object",
                            "properties": {
                                "x": {"type": "integer", "description": "X coordinate"},
                                "y": {"type": "integer", "description": "Y coordinate"},
                                "cell_type": {"type": "string", "description": "Cell type character (e.g., '#' wall, '.' floor, '~' water, '^' rubble, '+' door, ',' vegetation, 'T' tree)"}
                            },
                            "required": ["x", "y", "cell_type"]
                        }
                    },
                    "region": {
                        "type": "object",
                        "description": "Fill a rectangular region with a single cell type",
                        "properties": {
                            "x": {"type": "integer", "description": "Top-left X coordinate"},
                            "y": {"type": "integer", "description": "Top-left Y coordinate"},
                            "width": {"type": "integer", "description": "Region width"},
                            "height": {"type": "integer", "description": "Region height"},
                            "cell_type": {"type": "string", "description": "Cell type character to fill with"}
                        },
                        "required": ["x", "y", "width", "height", "cell_type"]
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "update_grid_cells_batch",
                "Update multiple grid cells in one call. Supports individual cell updates and/or rectangular " +
                "region fills. Returns the updated ASCII map so you can see the result immediately. " +
                "Use this to carve rooms, add water features, create corridors, or modify terrain.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        int cellsUpdated = 0;

                        // Handle region fill
                        Object regionObj = args.get("region");
                        if (regionObj instanceof Map) {
                            Map<String, Object> region = (Map<String, Object>) regionObj;
                            int rx = ((Number) region.get("x")).intValue();
                            int ry = ((Number) region.get("y")).intValue();
                            int rw = ((Number) region.get("width")).intValue();
                            int rh = ((Number) region.get("height")).intValue();
                            String cellTypeStr = region.get("cell_type").toString();
                            char cellType = cellTypeStr.charAt(0);

                            // Validate region bounds
                            if (rx < 0 || ry < 0 || rx + rw > grid.getWidth() || ry + rh > grid.getHeight()) {
                                return McpToolRegistry.errorResult("Region extends outside grid bounds. Grid is " +
                                        grid.getWidth() + "x" + grid.getHeight());
                            }

                            for (int y = ry; y < ry + rh; y++) {
                                for (int x = rx; x < rx + rw; x++) {
                                    grid.setCellType(x, y, cellType);
                                    cellsUpdated++;
                                }
                            }
                        }

                        // Handle individual updates
                        Object updatesObj = args.get("updates");
                        if (updatesObj instanceof List) {
                            List<Map<String, Object>> updates = (List<Map<String, Object>>) updatesObj;
                            for (Map<String, Object> update : updates) {
                                int x = ((Number) update.get("x")).intValue();
                                int y = ((Number) update.get("y")).intValue();
                                String cellTypeStr = update.get("cell_type").toString();
                                char cellType = cellTypeStr.charAt(0);

                                if (x < 0 || x >= grid.getWidth() || y < 0 || y >= grid.getHeight()) {
                                    continue; // Skip out-of-bounds updates silently
                                }

                                grid.setCellType(x, y, cellType);
                                cellsUpdated++;
                            }
                        }

                        if (cellsUpdated == 0) {
                            return McpToolRegistry.errorResult("No cells were updated. Provide 'updates' array and/or 'region' object.");
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("cells_updated", cellsUpdated);
                        result.put("ascii_map", grid.toString());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to update grid cells: " + e.getMessage());
                    }
                }
        );
    }
}
