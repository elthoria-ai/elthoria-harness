package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ai.elthoria.mcp.McpToolRegistry.errorResult;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalLong;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalString;
import static ai.elthoria.mcp.McpToolRegistry.successResult;

/**
 * Session-context tools: let MCP clients pin the active campaign so campaign-scoped
 * tools (world sim, lorebooks, maps) resolve without passing campaign_id every call.
 * Chat requests populate a per-request context that always takes precedence; these
 * tools set the process-wide fallback used by a per-client stdio server. Shared
 * transports intentionally require an explicit campaign_id on each call.
 */
@Component
public class SessionContextMcpTools {

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                setSessionContextTool(),
                getSessionContextTool(),
                clearSessionContextTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification setSessionContextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID that campaign-scoped tools should default to."
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Optional active character ID."
                    },
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "Optional active campaign hex map ID."
                    },
                    "grid_id": {
                        "type": "string",
                        "description": "Optional active tactical grid ID."
                    }
                },
                "required": ["campaign_id"]
            }
            """;
        Tool tool = new Tool(
                "set_session_context",
                "Pin the active campaign (and optionally character/map/grid) for this per-client stdio server so "
                        + "campaign-scoped tools resolve without an explicit campaign_id on every call. "
                        + "Shared transports require campaign_id per call; chat sessions use per-request context.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                if (!activeSessionContext.supportsPinnedDefault()) {
                    return errorResult("Pinned session context is unavailable on shared MCP transports; "
                            + "pass campaign_id explicitly.");
                }
                Long campaignId = getOptionalLong(args, "campaign_id");
                if (campaignId == null) {
                    return errorResult("campaign_id is required.");
                }
                ActiveSessionContext.SessionState state = new ActiveSessionContext.SessionState();
                state.setCampaignId(campaignId);
                state.characterId = getOptionalLong(args, "character_id");
                state.setActiveCampaignMapId(getOptionalLong(args, "campaign_map_id"));
                state.setActiveGridId(getOptionalString(args, "grid_id"));
                activeSessionContext.setDefault(state);
                return successResult(describe(state), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to set session context: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getSessionContextTool() {
        Tool tool = new Tool(
                "get_session_context",
                "Show the session context campaign-scoped tools currently resolve against "
                        + "(per-request chat context when present, otherwise the pinned default).",
                "{\"type\": \"object\", \"properties\": {}, \"required\": []}");
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                ActiveSessionContext.SessionState state = activeSessionContext.get();
                if (state == null) {
                    return successResult(Map.of(
                            "active", false,
                            "note", activeSessionContext.supportsPinnedDefault()
                                    ? "No session context. Use set_session_context or pass campaign_id per call."
                                    : "Shared MCP transport: pass campaign_id explicitly per call."),
                            objectMapper);
                }
                return successResult(describe(state), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to read session context: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification clearSessionContextTool() {
        Tool tool = new Tool(
                "clear_session_context",
                "Clear the pinned default session context (per-request chat context is unaffected).",
                "{\"type\": \"object\", \"properties\": {}, \"required\": []}");
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                activeSessionContext.setDefault(null);
                return successResult(Map.of("cleared", true), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to clear session context: " + e.getMessage());
            }
        });
    }

    private Map<String, Object> describe(ActiveSessionContext.SessionState state) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("active", true);
        result.put("campaignId", state.getCampaignId());
        result.put("characterId", state.characterId);
        result.put("activeCampaignMapId", state.getActiveCampaignMapId());
        result.put("activeGridId", state.getActiveGridId());
        if (state.getHexX() != null && state.getHexY() != null) {
            result.put("hex", state.getHexX() + "," + state.getHexY());
        }
        return result;
    }
}
