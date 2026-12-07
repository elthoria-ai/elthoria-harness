package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.mcp.McpActionLogService.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for action logging and undo operations.
 *
 * Provides tools for:
 * - Viewing action history
 * - Undoing recent actions
 * - Getting action statistics
 */
@Component
public class UndoMcpTools {

    @Autowired
    private McpActionLogService actionLogService;

    @Autowired
    private McpUndoService undoService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_INSTANT;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                undoActionTool(),
                undoLastActionTool(),
                getActionLogTool(),
                getUndoableActionsTool(),
                getActionStatsTool(),
                getActionDetailsTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification undoActionTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "action_id": {
                        "type": "integer",
                        "description": "The ID of the action to undo"
                    }
                },
                "required": ["action_id"]
            }
            """;

        Tool tool = new Tool(
                "undo_action",
                "Undo a specific action by its ID. Only successful, undoable actions can be undone.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long actionId = getRequiredLong(args, "action_id");
                        McpUndoService.UndoResult result = undoService.undoAction(actionId);

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", result.success());
                        response.put("message", result.message());
                        if (result.affectedEntityId() != null) {
                            response.put("affected_entity_id", result.affectedEntityId());
                        }

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification undoLastActionTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "undo_last_action",
                "Undo the most recent undoable action. Convenient shortcut for quick undo.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        McpUndoService.UndoResult result = undoService.undoLastAction();

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("success", result.success());
                        response.put("message", result.message());
                        if (result.affectedEntityId() != null) {
                            response.put("affected_entity_id", result.affectedEntityId());
                        }

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getActionLogTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "limit": {
                        "type": "integer",
                        "description": "Maximum number of actions to return (default 20, max 100)"
                    },
                    "category": {
                        "type": "string",
                        "description": "Filter by tool category (e.g., character, equipment, campaign)"
                    },
                    "tool_name": {
                        "type": "string",
                        "description": "Filter by specific tool name"
                    },
                    "status": {
                        "type": "string",
                        "enum": ["SUCCESS", "FAILED", "STARTED"],
                        "description": "Filter by action status"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_action_log",
                "Get recent MCP tool actions. Can filter by category, tool name, or status.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        int limit = getOptionalInt(args, "limit") != null ?
                                Math.min(getOptionalInt(args, "limit"), 100) : 20;
                        String category = getOptionalString(args, "category");
                        String toolName = getOptionalString(args, "tool_name");
                        String statusStr = getOptionalString(args, "status");

                        List<ActionLogEntry> actions;

                        if (category != null) {
                            actions = actionLogService.getActionsByCategory(category, limit);
                        } else if (toolName != null) {
                            actions = actionLogService.getActionsByToolName(toolName, limit);
                        } else {
                            actions = actionLogService.getRecentActions(limit);
                        }

                        // Filter by status if specified
                        if (statusStr != null) {
                            ActionStatus status = ActionStatus.valueOf(statusStr.toUpperCase());
                            actions = actions.stream()
                                    .filter(a -> a.getStatus() == status)
                                    .collect(Collectors.toList());
                        }

                        List<Map<String, Object>> actionList = actions.stream()
                                .map(this::formatActionEntry)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", actionList.size());
                        response.put("actions", actionList);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getUndoableActionsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "limit": {
                        "type": "integer",
                        "description": "Maximum number of actions to return (default 10)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_undoable_actions",
                "Get a list of recent actions that can still be undone.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        int limit = getOptionalInt(args, "limit") != null ?
                                getOptionalInt(args, "limit") : 10;

                        List<ActionLogEntry> actions = actionLogService.getUndoableActions(limit);

                        List<Map<String, Object>> actionList = actions.stream()
                                .map(this::formatUndoableEntry)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", actionList.size());
                        response.put("undoable_actions", actionList);
                        response.put("hint", "Use undo_action with the action_id to undo, or undo_last_action for quick undo");

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getActionStatsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "get_action_stats",
                "Get statistics about MCP tool usage including counts by category and status.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Map<String, Object> stats = actionLogService.getStatistics();
                        return successResult(stats, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getActionDetailsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "action_id": {
                        "type": "integer",
                        "description": "The ID of the action to get details for"
                    }
                },
                "required": ["action_id"]
            }
            """;

        Tool tool = new Tool(
                "get_action_details",
                "Get full details of a specific action including arguments and result.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long actionId = getRequiredLong(args, "action_id");
                        Optional<ActionLogEntry> actionOpt = actionLogService.getAction(actionId);

                        if (actionOpt.isEmpty()) {
                            return errorResult("Action not found: " + actionId);
                        }

                        ActionLogEntry action = actionOpt.get();
                        Map<String, Object> details = formatActionDetails(action);

                        return successResult(details, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods for formatting

    private Map<String, Object> formatActionEntry(ActionLogEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("tool", entry.getToolName());
        map.put("category", entry.getCategory());
        map.put("status", entry.getStatus().name());
        map.put("timestamp", entry.getTimestamp().toString());
        if (entry.getDurationMs() != null) {
            map.put("duration_ms", entry.getDurationMs());
        }
        map.put("undoable", entry.isUndoable());
        if (entry.getErrorMessage() != null) {
            map.put("error", entry.getErrorMessage());
        }
        return map;
    }

    private Map<String, Object> formatUndoableEntry(ActionLogEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("action_id", entry.getId());
        map.put("tool", entry.getToolName());
        map.put("category", entry.getCategory());
        map.put("timestamp", entry.getTimestamp().toString());
        if (entry.getUndoInfo() != null) {
            map.put("undo_type", entry.getUndoInfo().getUndoType().name());
            if (entry.getUndoInfo().getEntityType() != null) {
                map.put("entity_type", entry.getUndoInfo().getEntityType());
            }
            if (entry.getUndoInfo().getEntityId() != null) {
                map.put("entity_id", entry.getUndoInfo().getEntityId());
            }
        }
        // Include key arguments for context
        if (entry.getArguments() != null && !entry.getArguments().isEmpty()) {
            Map<String, Object> keyArgs = new LinkedHashMap<>();
            for (String key : List.of("name", "character_id", "item_id", "campaign_id")) {
                if (entry.getArguments().containsKey(key)) {
                    keyArgs.put(key, entry.getArguments().get(key));
                }
            }
            if (!keyArgs.isEmpty()) {
                map.put("key_arguments", keyArgs);
            }
        }
        return map;
    }

    private Map<String, Object> formatActionDetails(ActionLogEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("tool", entry.getToolName());
        map.put("category", entry.getCategory());
        map.put("status", entry.getStatus().name());
        map.put("timestamp", entry.getTimestamp().toString());
        if (entry.getCompletedAt() != null) {
            map.put("completed_at", entry.getCompletedAt().toString());
        }
        if (entry.getDurationMs() != null) {
            map.put("duration_ms", entry.getDurationMs());
        }
        map.put("arguments", entry.getArguments());
        if (entry.getResultSummary() != null) {
            map.put("result_summary", entry.getResultSummary());
        }
        if (entry.getErrorMessage() != null) {
            map.put("error", entry.getErrorMessage());
        }
        map.put("undoable", entry.isUndoable());
        if (entry.getUndoInfo() != null) {
            Map<String, Object> undoInfo = new LinkedHashMap<>();
            undoInfo.put("undo_type", entry.getUndoInfo().getUndoType().name());
            if (entry.getUndoInfo().getEntityType() != null) {
                undoInfo.put("entity_type", entry.getUndoInfo().getEntityType());
            }
            if (entry.getUndoInfo().getEntityId() != null) {
                undoInfo.put("entity_id", entry.getUndoInfo().getEntityId());
            }
            undoInfo.put("already_undone", entry.getUndoInfo().isUndone());
            if (entry.getUndoInfo().getUndoneAt() != null) {
                undoInfo.put("undone_at", entry.getUndoInfo().getUndoneAt().toString());
            }
            map.put("undo_info", undoInfo);
        }
        return map;
    }
}
