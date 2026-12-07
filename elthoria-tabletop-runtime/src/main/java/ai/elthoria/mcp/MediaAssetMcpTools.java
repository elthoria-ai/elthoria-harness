package ai.elthoria.mcp;

import ai.elthoria.application.port.MediaCatalogPort;
import ai.elthoria.contracts.media.MediaAsset;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * MCP access to the provider-neutral media catalog.
 *
 * <p>The tool exposes the same catalog boundary used by REST and the frontend
 * client, including structured scene/cue selectors for integration workflows.</p>
 */
@Slf4j
@Component
public class MediaAssetMcpTools {

    private static final Set<String> LEGACY_ASSET_TYPES = Set.of(
            "PROFILE_PICTURE", "MAP", "ICON", "TOKEN", "OTHER");

    @Autowired
    private MediaCatalogPort mediaAssetCatalogService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(listMediaAssetsTool());
    }

    private McpServerFeatures.SyncToolSpecification listMediaAssetsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "type": {
                            "type": "string",
                            "enum": ["PROFILE_PICTURE", "MAP", "ICON", "TOKEN", "OTHER"],
                            "description": "Optional legacy content asset type."
                        },
                        "query": {
                            "type": "string",
                            "description": "Optional free-text search across reusable media."
                        },
                        "scene_id": {
                            "type": "string",
                            "description": "Optional generated-media scene selector."
                        },
                        "cue_id": {
                            "type": "string",
                            "description": "Optional generated-media cue selector."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "list_media_assets",
                "List provider-neutral media references. Use scene_id and cue_id for exact generated assets associated with a playable scene cue.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String type = optionalAssetType(args);
                String query = optionalString(args, "query");
                String sceneId = optionalString(args, "scene_id");
                String cueId = optionalString(args, "cue_id");
                List<MediaAsset> assets = mediaAssetCatalogService.list(type, query, sceneId, cueId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("count", assets.size());
                result.put("assets", assets);
                Map<String, String> filters = new LinkedHashMap<>();
                if (hasText(type)) {
                    filters.put("type", type.trim().toUpperCase(Locale.ROOT));
                }
                if (hasText(query)) {
                    filters.put("query", query.trim());
                }
                if (hasText(sceneId)) {
                    filters.put("sceneId", sceneId.trim());
                }
                if (hasText(cueId)) {
                    filters.put("cueId", cueId.trim());
                }
                result.put("filters", filters);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                log.warn("Failed to list media assets through MCP", e);
                return McpToolRegistry.errorResult("Failed to list media assets: " + safeMessage(e));
            }
        });
    }

    private static String optionalAssetType(Map<String, Object> args) {
        String value = optionalString(args, "type");
        if (!hasText(value)) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!LEGACY_ASSET_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("Unknown media asset type: " + value);
        }
        return normalized;
    }

    private static String optionalString(Map<String, Object> args, String key) {
        if (args == null) {
            return null;
        }
        Object value = args.get(key);
        return value == null ? null : value.toString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String safeMessage(Exception exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName()
                : exception.getMessage();
    }
}
