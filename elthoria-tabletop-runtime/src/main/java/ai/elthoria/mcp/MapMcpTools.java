package ai.elthoria.mcp;

import ai.elthoria.models.dto.SavedMapDTO;
import ai.elthoria.services.SavedMapService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for Saved Map Management.
 *
 * Provides tools for:
 * - Listing saved maps
 * - Getting map details
 * - Searching maps by various criteria
 * - Creating and updating maps
 */
@Component
public class MapMcpTools {

    @Autowired
    private SavedMapService savedMapService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listSavedMapsTool(),
                getSavedMapTool(),
                searchMapsByTitleTool(),
                searchMapsByAuthorTool(),
                searchMapsByCampaignTool(),
                deleteSavedMapTool(),
                getMapAntlrContentTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification listSavedMapsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "page": {
                        "type": "integer",
                        "description": "Page number (0-based)",
                        "default": 0
                    },
                    "size": {
                        "type": "integer",
                        "description": "Page size",
                        "default": 20
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_saved_maps",
                "List all saved maps with pagination",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Integer page = McpToolRegistry.getOptionalInt(args, "page");
                        Integer size = McpToolRegistry.getOptionalInt(args, "size");

                        Pageable pageable = PageRequest.of(
                                page != null ? page : 0,
                                size != null ? size : 20
                        );

                        Page<SavedMapDTO> maps = savedMapService.getAllMaps(pageable);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("maps", maps.getContent());
                        result.put("total_elements", maps.getTotalElements());
                        result.put("total_pages", maps.getTotalPages());
                        result.put("current_page", maps.getNumber());
                        result.put("page_size", maps.getSize());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getSavedMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "string",
                        "description": "Saved map ID"
                    }
                },
                "required": ["map_id"]
            }
            """;

        Tool tool = new Tool(
                "get_saved_map",
                "Get a specific saved map by ID",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String mapId = McpToolRegistry.getRequiredString(args, "map_id");

                        SavedMapDTO map = savedMapService.getMapById(mapId)
                                .orElseThrow(() -> new RuntimeException("Saved map not found: " + mapId));

                        return McpToolRegistry.successResult(map, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchMapsByTitleTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "title": {
                        "type": "string",
                        "description": "Title to search for (partial match)"
                    },
                    "page": {
                        "type": "integer",
                        "description": "Page number (0-based)",
                        "default": 0
                    },
                    "size": {
                        "type": "integer",
                        "description": "Page size",
                        "default": 20
                    }
                },
                "required": ["title"]
            }
            """;

        Tool tool = new Tool(
                "search_maps_by_title",
                "Search saved maps by title",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String title = McpToolRegistry.getRequiredString(args, "title");
                        Integer page = McpToolRegistry.getOptionalInt(args, "page");
                        Integer size = McpToolRegistry.getOptionalInt(args, "size");

                        Pageable pageable = PageRequest.of(
                                page != null ? page : 0,
                                size != null ? size : 20
                        );

                        Page<SavedMapDTO> maps = savedMapService.findMapsByTitle(title, pageable);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("maps", maps.getContent());
                        result.put("total_elements", maps.getTotalElements());
                        result.put("search_term", title);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchMapsByAuthorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "author": {
                        "type": "string",
                        "description": "Author name to search for (partial match)"
                    },
                    "page": {
                        "type": "integer",
                        "description": "Page number (0-based)",
                        "default": 0
                    },
                    "size": {
                        "type": "integer",
                        "description": "Page size",
                        "default": 20
                    }
                },
                "required": ["author"]
            }
            """;

        Tool tool = new Tool(
                "search_maps_by_author",
                "Search saved maps by author",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String author = McpToolRegistry.getRequiredString(args, "author");
                        Integer page = McpToolRegistry.getOptionalInt(args, "page");
                        Integer size = McpToolRegistry.getOptionalInt(args, "size");

                        Pageable pageable = PageRequest.of(
                                page != null ? page : 0,
                                size != null ? size : 20
                        );

                        Page<SavedMapDTO> maps = savedMapService.findMapsByAuthor(author, pageable);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("maps", maps.getContent());
                        result.put("total_elements", maps.getTotalElements());
                        result.put("search_term", author);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchMapsByCampaignTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign": {
                        "type": "string",
                        "description": "Campaign name to search for (partial match)"
                    },
                    "page": {
                        "type": "integer",
                        "description": "Page number (0-based)",
                        "default": 0
                    },
                    "size": {
                        "type": "integer",
                        "description": "Page size",
                        "default": 20
                    }
                },
                "required": ["campaign"]
            }
            """;

        Tool tool = new Tool(
                "search_maps_by_campaign",
                "Search saved maps by campaign name",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String campaign = McpToolRegistry.getRequiredString(args, "campaign");
                        Integer page = McpToolRegistry.getOptionalInt(args, "page");
                        Integer size = McpToolRegistry.getOptionalInt(args, "size");

                        Pageable pageable = PageRequest.of(
                                page != null ? page : 0,
                                size != null ? size : 20
                        );

                        Page<SavedMapDTO> maps = savedMapService.findMapsByCampaign(campaign, pageable);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("maps", maps.getContent());
                        result.put("total_elements", maps.getTotalElements());
                        result.put("search_term", campaign);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteSavedMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "string",
                        "description": "Saved map ID to delete"
                    }
                },
                "required": ["map_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_saved_map",
                "Delete a saved map",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String mapId = McpToolRegistry.getRequiredString(args, "map_id");

                        savedMapService.deleteMap(mapId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("success", true);
                        result.put("deleted_map_id", mapId);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getMapAntlrContentTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "map_id": {
                        "type": "string",
                        "description": "Saved map ID"
                    }
                },
                "required": ["map_id"]
            }
            """;

        Tool tool = new Tool(
                "get_map_antlr_content",
                "Get the ANTLR DSL content of a saved map",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String mapId = McpToolRegistry.getRequiredString(args, "map_id");

                        SavedMapDTO map = savedMapService.getMapById(mapId)
                                .orElseThrow(() -> new RuntimeException("Saved map not found: " + mapId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("map_id", mapId);
                        result.put("title", map.getTitle());
                        result.put("antlr_content", map.getAntlrContent());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }
}
