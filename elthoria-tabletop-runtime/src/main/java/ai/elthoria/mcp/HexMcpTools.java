package ai.elthoria.mcp;

import ai.elthoria.models.Game;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.HexLocation;
import ai.elthoria.models.dto.HexLocationDTO;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.repositories.HexLocationRepository;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.HexLocationService;
import ai.elthoria.services.board.HexBoardService;
import ai.elthoria.services.board.HexBoardException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Tools for Hex Campaign Map and Hex Location Management.
 *
 * Provides tools for:
 * - Listing, loading, saving, and deleting hex campaign maps
 * - Parsing and generating hex map ANTLR text
 * - Creating, reading, updating, deleting, and searching hex locations
 * - Querying hex locations by coordinates, terrain, exploration status
 */
@Component
public class HexMcpTools {

    @Autowired
    private HexCampaignMapService hexCampaignMapService;

    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;

    @Autowired
    private HexLocationService hexLocationService;

    @Autowired
    private HexLocationRepository hexLocationRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HexBoardService hexBoardService;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Hex Campaign Map tools
                listHexCampaignMapsTool(),
                getHexCampaignMapTool(),
                saveHexCampaignMapTool(),
                deleteHexCampaignMapTool(),
                parseHexMapTextTool(),
                generateHexMapTextTool(),
                searchHexCampaignMapsTool(),
                // Hex Location tools
                listHexLocationsTool(),
                getHexLocationTool(),
                createHexLocationTool(),
                updateHexLocationTool(),
                deleteHexLocationTool(),
                searchHexLocationsTool(),
                getHexLocationByCoordsTool()
        );
    }

    // ===== Hex Campaign Map Tools =====

    private McpServerFeatures.SyncToolSpecification listHexCampaignMapsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "game_id": {
                        "type": "integer",
                        "description": "Optional: filter maps by game ID"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool("list_hex_campaign_maps", "List all hex campaign maps, optionally filtered by game ID. Returns metadata (title, campaign, dimensions, timestamps) without full map data.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long gameId = McpToolRegistry.getOptionalLong(args, "game_id");
                        List<HexCampaignMapEntity> entities;

                        if (gameId != null) {
                            entities = hexCampaignMapRepository.findAllByGameId(gameId);
                        } else {
                            entities = hexCampaignMapRepository.findAll();
                        }

                        List<Map<String, Object>> result = entities.stream()
                                .map(this::campaignMapToSummary)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "maps", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to list hex campaign maps: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getHexCampaignMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "integer",
                        "description": "The ID of the hex campaign map to load"
                    }
                },
                "required": ["map_id"]
            }
            """;

        Tool tool = new Tool("get_hex_campaign_map", "Load a hex campaign map by ID, including full map data (locations, terrain grid, POIs, etc.).", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "map_id");
                        Optional<HexCampaignMapEntity> entityOpt = hexCampaignMapRepository.findById(mapId);
                        if (entityOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Hex campaign map not found with ID: " + mapId);
                        }

                        HexCampaignMapEntity entity = entityOpt.get();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = objectMapper.readValue(entity.getMapData(), Map.class);
                        mapData.put("id", entity.getId());
                        String revision = hexBoardService.revision(entity);
                        mapData.put("boardRevision", revision);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("id", entity.getId());
                        result.put("title", entity.getTitle());
                        result.put("campaign", entity.getCampaign());
                        result.put("width", entity.getWidth());
                        result.put("height", entity.getHeight());
                        result.put("createdAt", entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null);
                        result.put("updatedAt", entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null);
                        result.put("data", mapData);
                        result.put("map_data", mapData);
                        result.put("board_revision", revision);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to load hex campaign map: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification saveHexCampaignMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "integer",
                        "description": "Optional: ID of existing map to update. Omit to create new."
                    },
                    "expected_revision": {
                        "type": "string",
                        "description": "Required when map_id is supplied: board_revision returned by get/save. Must exactly match map_data.boardRevision when present."
                    },
                    "title": {
                        "type": "string",
                        "description": "Title of the hex campaign map"
                    },
                    "campaign": {
                        "type": "string",
                        "description": "Campaign name this map belongs to"
                    },
                    "game_id": {
                        "type": "integer",
                        "description": "Optional: game ID to associate the map with"
                    },
                    "width": {
                        "type": "integer",
                        "description": "Width of the map in hexes"
                    },
                    "height": {
                        "type": "integer",
                        "description": "Height of the map in hexes"
                    },
                    "map_data": {
                        "type": "object",
                        "description": "Full map data JSON (header, mapDefinition, hexGrid, locations, etc.)"
                    }
                },
                "required": ["title", "map_data"],
                "allOf": [{"if": {"required": ["map_id"]}, "then": {"required": ["expected_revision"]}}]
            }
            """;

        Tool tool = new Tool("save_hex_campaign_map", "Save a hex campaign map (create new or update existing). Provide full map_data JSON structure.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getOptionalLong(args, "map_id");
                        String title = McpToolRegistry.getRequiredString(args, "title");
                        String campaign = McpToolRegistry.getOptionalString(args, "campaign");
                        Long gameId = McpToolRegistry.getOptionalLong(args, "game_id");
                        Integer width = McpToolRegistry.getOptionalInt(args, "width");
                        Integer height = McpToolRegistry.getOptionalInt(args, "height");

                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = (Map<String, Object>) args.get("map_data");
                        if (mapData == null) {
                            return McpToolRegistry.errorResult("map_data is required");
                        }

                        Game game = gameId == null ? null : gameRepository.findById(gameId).orElseThrow(() ->
                                new HexBoardException(404, "game_not_found", "Game not found"));
                        HexCampaignMapEntity entity = hexBoardService.replaceLegacyMap(mapId, args.get("expected_revision"),
                                mapData, new HexBoardService.LegacyMapMetadata(title, campaign, width, height, game));

                        Map<String, Object> result = campaignMapToSummary(entity);
                        String revision = hexBoardService.revision(entity);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> savedData = objectMapper.readValue(entity.getMapData(), Map.class);
                        savedData.put("id", entity.getId());
                        savedData.put("boardRevision", revision);
                        result.put("board_revision", revision);
                        result.put("map_data", savedData);
                        result.put("message", mapId != null ? "Map updated successfully" : "Map created successfully");

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (HexBoardException e) {
                        return McpToolRegistry.errorResult(e.code() + ": " + e.getMessage());
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to save hex campaign map: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteHexCampaignMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "integer",
                        "description": "The ID of the hex campaign map to delete"
                    }
                },
                "required": ["map_id"]
            }
            """;

        Tool tool = new Tool("delete_hex_campaign_map", "Delete a hex campaign map by its ID.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "map_id");
                        Optional<HexCampaignMapEntity> entityOpt = hexCampaignMapRepository.findById(mapId);
                        if (entityOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Hex campaign map not found with ID: " + mapId);
                        }

                        String deletedTitle = entityOpt.get().getTitle();
                        hexCampaignMapRepository.deleteById(mapId);

                        return McpToolRegistry.successResult(Map.of(
                                "deleted", true,
                                "id", mapId,
                                "title", deletedTitle,
                                "message", "Hex campaign map '" + deletedTitle + "' deleted successfully"
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to delete hex campaign map: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification parseHexMapTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_text": {
                        "type": "string",
                        "description": "ANTLR hex map text to parse (using HexMap.g4 grammar)"
                    }
                },
                "required": ["map_text"]
            }
            """;

        Tool tool = new Tool("parse_hex_map_text", "Parse hex map ANTLR text into structured data. Returns parsed locations, terrain grid, POIs, connections, etc.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String mapText = McpToolRegistry.getRequiredString(args, "map_text");
                        ParsedHexMapData parsedData = hexCampaignMapService.parseHexMap(mapText);
                        List<String> validationErrors = hexCampaignMapService.validateHexMap(parsedData);
                        Map<String, Object> mapData = hexCampaignMapService.convertToMap(parsedData);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("success", true);
                        result.put("data", mapData);
                        result.put("validationErrors", validationErrors);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to parse hex map text: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateHexMapTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_data": {
                        "type": "object",
                        "description": "Structured hex map data (header, mapDefinition, hexGrid, locations, etc.) to convert to ANTLR text format"
                    }
                },
                "required": ["map_data"]
            }
            """;

        Tool tool = new Tool("generate_hex_map_text", "Generate hex map ANTLR text from structured JSON data. Produces text in HexMap.g4 grammar format.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = (Map<String, Object>) args.get("map_data");
                        if (mapData == null) {
                            return McpToolRegistry.errorResult("map_data is required");
                        }

                        ParsedHexMapData parsedData = hexCampaignMapService.convertFromMap(mapData);
                        String mapText = hexCampaignMapService.generateHexMapText(parsedData);

                        return McpToolRegistry.successResult(Map.of(
                                "success", true,
                                "mapText", mapText
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to generate hex map text: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchHexCampaignMapsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against map title or campaign name"
                    },
                    "game_id": {
                        "type": "integer",
                        "description": "Optional: scope search to a specific game"
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool("search_hex_campaign_maps", "Search hex campaign maps by title or campaign name. Optionally scope to a specific game.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getRequiredString(args, "query");
                        Long gameId = McpToolRegistry.getOptionalLong(args, "game_id");

                        List<HexCampaignMapEntity> entities;
                        if (gameId != null) {
                            entities = hexCampaignMapRepository.searchByGameIdAndTitleOrCampaign(gameId, query);
                        } else {
                            entities = hexCampaignMapRepository.searchByTitleOrCampaign(query);
                        }

                        List<Map<String, Object>> result = entities.stream()
                                .map(this::campaignMapToSummary)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "maps", result,
                                "count", result.size(),
                                "query", query
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to search hex campaign maps: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Hex Location Tools =====

    private McpServerFeatures.SyncToolSpecification listHexLocationsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "act_id": {
                        "type": "integer",
                        "description": "Optional: filter locations by act ID"
                    },
                    "terrain_type": {
                        "type": "string",
                        "description": "Optional: filter by terrain type (e.g., 'forest', 'mountain', 'plains')"
                    },
                    "explored_only": {
                        "type": "boolean",
                        "description": "Optional: if true, only return explored locations; if false, only unexplored"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool("list_hex_locations", "List hex locations with optional filters. Filter by act, terrain type, or exploration status.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long actId = McpToolRegistry.getOptionalLong(args, "act_id");
                        String terrainType = McpToolRegistry.getOptionalString(args, "terrain_type");
                        Boolean exploredOnly = McpToolRegistry.getOptionalBoolean(args, "explored_only");

                        List<HexLocation> locations;

                        if (actId != null) {
                            locations = hexLocationRepository.findByAct_Id(actId);
                        } else if (terrainType != null && !terrainType.isEmpty()) {
                            locations = hexLocationRepository.findByTerrainType(terrainType);
                        } else if (exploredOnly != null) {
                            locations = exploredOnly
                                    ? hexLocationRepository.findByExploredTrue()
                                    : hexLocationRepository.findByExploredFalse();
                        } else {
                            locations = hexLocationRepository.findAll();
                        }

                        List<Map<String, Object>> result = locations.stream()
                                .map(this::hexLocationToMap)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "locations", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to list hex locations: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getHexLocationTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "hex_id": {
                        "type": "string",
                        "description": "The hex ID string of the location"
                    },
                    "location_id": {
                        "type": "integer",
                        "description": "The database ID of the location (alternative to hex_id)"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool("get_hex_location", "Get a hex location by its hex ID string or database ID.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String hexId = McpToolRegistry.getOptionalString(args, "hex_id");
                        Long locationId = McpToolRegistry.getOptionalLong(args, "location_id");

                        if (hexId == null && locationId == null) {
                            return McpToolRegistry.errorResult("Either hex_id or location_id is required");
                        }

                        HexLocation location = null;
                        if (hexId != null) {
                            location = hexLocationRepository.findByHexId(hexId).orElse(null);
                        } else {
                            location = hexLocationRepository.findById(locationId).orElse(null);
                        }

                        if (location == null) {
                            return McpToolRegistry.errorResult("Hex location not found");
                        }

                        return McpToolRegistry.successResult(hexLocationToMap(location), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to get hex location: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getHexLocationByCoordsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "x": {
                        "type": "integer",
                        "description": "The x coordinate of the hex"
                    },
                    "y": {
                        "type": "integer",
                        "description": "The y coordinate of the hex"
                    }
                },
                "required": ["x", "y"]
            }
            """;

        Tool tool = new Tool("get_hex_location_by_coords", "Get a hex location by its x,y coordinates. Searches both the hex_location table and hex campaign map data.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        int x = McpToolRegistry.getRequiredInt(args, "x");
                        int y = McpToolRegistry.getRequiredInt(args, "y");

                        // First try the hex_location table
                        HexLocationDTO location = hexLocationService.getHexLocationByCoords(x, y);
                        if (location != null) {
                            return McpToolRegistry.successResult(hexLocationDtoToMap(location), objectMapper);
                        }

                        // Fall back to searching campaign map data
                        String coordStr = x + "," + y;
                        List<HexCampaignMapEntity> allMaps = hexCampaignMapRepository.findAll();
                        for (HexCampaignMapEntity mapEntity : allMaps) {
                            if (mapEntity.getMapData() == null) continue;
                            try {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> mapData = objectMapper.readValue(mapEntity.getMapData(), Map.class);
                                @SuppressWarnings("unchecked")
                                Map<String, Object> locations = (Map<String, Object>) mapData.get("locations");
                                if (locations != null) {
                                    for (Map.Entry<String, Object> entry : locations.entrySet()) {
                                        @SuppressWarnings("unchecked")
                                        Map<String, Object> loc = (Map<String, Object>) entry.getValue();
                                        String locCoord = loc.get("coordinate") != null ? loc.get("coordinate").toString() : "";
                                        if (coordStr.equals(locCoord)) {
                                            Map<String, Object> result = new LinkedHashMap<>();
                                            result.put("source", "campaign_map");
                                            result.put("mapId", mapEntity.getId());
                                            result.put("mapTitle", mapEntity.getTitle());
                                            result.put("hexId", entry.getKey());
                                            result.putAll(loc);
                                            return McpToolRegistry.successResult(result, objectMapper);
                                        }
                                    }
                                }
                            } catch (Exception ignored) {
                                // Skip maps with unparseable data
                            }
                        }

                        return McpToolRegistry.errorResult("No hex location found at coordinates (" + x + ", " + y + ")");
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to get hex location by coords: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createHexLocationTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "hex_id": {
                        "type": "string",
                        "description": "Unique hex identifier string"
                    },
                    "name": {
                        "type": "string",
                        "description": "Name of the location"
                    },
                    "description": {
                        "type": "string",
                        "description": "Description of the location"
                    },
                    "x": {
                        "type": "integer",
                        "description": "X coordinate"
                    },
                    "y": {
                        "type": "integer",
                        "description": "Y coordinate"
                    },
                    "terrain_type": {
                        "type": "string",
                        "description": "Terrain type (e.g., 'forest', 'mountain', 'plains', 'swamp', 'desert')"
                    },
                    "climate": {
                        "type": "string",
                        "description": "Climate type"
                    },
                    "danger_level": {
                        "type": "integer",
                        "description": "Danger level (0-10)"
                    },
                    "poi_type": {
                        "type": "string",
                        "description": "Point of interest type"
                    },
                    "explored": {
                        "type": "boolean",
                        "description": "Whether the hex has been explored"
                    }
                },
                "required": ["hex_id", "name", "x", "y"]
            }
            """;

        Tool tool = new Tool("create_hex_location", "Create a new hex location with coordinates, terrain, and metadata.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        HexLocationDTO dto = new HexLocationDTO();
                        dto.setHexId(McpToolRegistry.getRequiredString(args, "hex_id"));
                        dto.setName(McpToolRegistry.getRequiredString(args, "name"));
                        dto.setDescription(McpToolRegistry.getOptionalString(args, "description"));
                        dto.setX(McpToolRegistry.getRequiredInt(args, "x"));
                        dto.setY(McpToolRegistry.getRequiredInt(args, "y"));
                        dto.setTerrainType(McpToolRegistry.getOptionalString(args, "terrain_type"));
                        dto.setClimate(McpToolRegistry.getOptionalString(args, "climate"));
                        dto.setDangerLevel(McpToolRegistry.getOptionalInt(args, "danger_level"));
                        dto.setPoiType(McpToolRegistry.getOptionalString(args, "poi_type"));
                        dto.setExplored(McpToolRegistry.getBoolean(args, "explored", false));

                        HexLocationDTO created = hexLocationService.createHexLocation(dto);
                        return McpToolRegistry.successResult(hexLocationDtoToMap(created), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to create hex location: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateHexLocationTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "hex_id": {
                        "type": "string",
                        "description": "The hex ID of the location to update"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "x": {
                        "type": "integer",
                        "description": "New x coordinate"
                    },
                    "y": {
                        "type": "integer",
                        "description": "New y coordinate"
                    },
                    "terrain_type": {
                        "type": "string",
                        "description": "New terrain type"
                    },
                    "climate": {
                        "type": "string",
                        "description": "New climate type"
                    },
                    "danger_level": {
                        "type": "integer",
                        "description": "New danger level"
                    },
                    "explored": {
                        "type": "boolean",
                        "description": "New exploration status"
                    },
                    "exploration_progress": {
                        "type": "integer",
                        "description": "New exploration progress percentage (0-100)"
                    },
                    "poi_type": {
                        "type": "string",
                        "description": "New point of interest type"
                    },
                    "linked_grid_id": {
                        "type": "integer",
                        "description": "Link to a tactical grid ID"
                    }
                },
                "required": ["hex_id"]
            }
            """;

        Tool tool = new Tool("update_hex_location", "Update an existing hex location. Only provided fields will be changed.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String hexId = McpToolRegistry.getRequiredString(args, "hex_id");

                        Optional<HexLocation> existingOpt = hexLocationRepository.findByHexId(hexId);
                        if (existingOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Hex location not found with hex ID: " + hexId);
                        }

                        HexLocation existing = existingOpt.get();

                        String name = McpToolRegistry.getOptionalString(args, "name");
                        String description = McpToolRegistry.getOptionalString(args, "description");
                        Integer x = McpToolRegistry.getOptionalInt(args, "x");
                        Integer y = McpToolRegistry.getOptionalInt(args, "y");
                        String terrainType = McpToolRegistry.getOptionalString(args, "terrain_type");
                        String climate = McpToolRegistry.getOptionalString(args, "climate");
                        Integer dangerLevel = McpToolRegistry.getOptionalInt(args, "danger_level");
                        Boolean explored = McpToolRegistry.getOptionalBoolean(args, "explored");
                        Integer explorationProgress = McpToolRegistry.getOptionalInt(args, "exploration_progress");
                        String poiType = McpToolRegistry.getOptionalString(args, "poi_type");
                        Long linkedGridId = McpToolRegistry.getOptionalLong(args, "linked_grid_id");

                        if (name != null) existing.setName(name);
                        if (description != null) existing.setDescription(description);
                        if (x != null) existing.setX(x);
                        if (y != null) existing.setY(y);
                        if (terrainType != null) existing.setTerrainType(terrainType);
                        if (climate != null) existing.setClimate(climate);
                        if (dangerLevel != null) existing.setDangerLevel(dangerLevel);
                        if (explored != null) existing.setExplored(explored);
                        if (explorationProgress != null) existing.setExplorationProgress(explorationProgress);
                        if (poiType != null) existing.setPoiType(poiType);
                        if (linkedGridId != null) existing.setLinkedGridId(linkedGridId);

                        HexLocation updated = hexLocationRepository.save(existing);
                        return McpToolRegistry.successResult(hexLocationToMap(updated), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to update hex location: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteHexLocationTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "hex_id": {
                        "type": "string",
                        "description": "The hex ID of the location to delete"
                    }
                },
                "required": ["hex_id"]
            }
            """;

        Tool tool = new Tool("delete_hex_location", "Delete a hex location by its hex ID.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String hexId = McpToolRegistry.getRequiredString(args, "hex_id");

                        Optional<HexLocation> existingOpt = hexLocationRepository.findByHexId(hexId);
                        if (existingOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Hex location not found with hex ID: " + hexId);
                        }

                        String deletedName = existingOpt.get().getName();
                        hexLocationService.deleteHexLocation(hexId);

                        return McpToolRegistry.successResult(Map.of(
                                "deleted", true,
                                "hexId", hexId,
                                "name", deletedName != null ? deletedName : "",
                                "message", "Hex location '" + deletedName + "' deleted successfully"
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to delete hex location: " + e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchHexLocationsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against location name or description"
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool("search_hex_locations", "Search hex locations by name or description.", schema);
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getRequiredString(args, "query");
                        List<HexLocation> locations = hexLocationRepository.searchByNameOrDescription(query);

                        List<Map<String, Object>> result = locations.stream()
                                .map(this::hexLocationToMap)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "locations", result,
                                "count", result.size(),
                                "query", query
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to search hex locations: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Helper Methods =====

    private Map<String, Object> campaignMapToSummary(HexCampaignMapEntity entity) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entity.getId());
        map.put("title", entity.getTitle());
        map.put("campaign", entity.getCampaign());
        map.put("width", entity.getWidth());
        map.put("height", entity.getHeight());
        map.put("createdAt", entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null);
        map.put("updatedAt", entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null);
        return map;
    }

    private Map<String, Object> hexLocationToMap(HexLocation location) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", location.getId());
        map.put("hexId", location.getHexId());
        map.put("name", location.getName());
        map.put("description", location.getDescription());
        map.put("x", location.getX());
        map.put("y", location.getY());
        map.put("terrainType", location.getTerrainType());
        map.put("climate", location.getClimate());
        map.put("dangerLevel", location.getDangerLevel());
        map.put("poiType", location.getPoiType());
        map.put("explored", location.getExplored());
        map.put("explorationProgress", location.getExplorationProgress());
        map.put("linkedGridId", location.getLinkedGridId());
        return map;
    }

    private Map<String, Object> hexLocationDtoToMap(HexLocationDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", dto.getId());
        map.put("hexId", dto.getHexId());
        map.put("name", dto.getName());
        map.put("description", dto.getDescription());
        map.put("x", dto.getX());
        map.put("y", dto.getY());
        map.put("terrainType", dto.getTerrainType());
        map.put("climate", dto.getClimate());
        map.put("dangerLevel", dto.getDangerLevel());
        map.put("poiType", dto.getPoiType());
        map.put("explored", dto.getExplored());
        map.put("explorationProgress", dto.getExplorationProgress());
        map.put("linkedGridId", dto.getLinkedGridId());
        return map;
    }
}
