package ai.elthoria.mcp;

import ai.elthoria.gameplay.stealth.StealthRuntime.PerceptionResult;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import ai.elthoria.services.StealthNpcAiService;
import ai.elthoria.util.ExactPositiveIdDeserializer;
import java.math.BigInteger;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GM tools for AI stealth NPC control, backed by the shared stealth runtime and
 * campaign-scoped persisted state. Agents can initialize stealth sessions, plan
 * moves, execute them, set visibility, run perception checks, and read state.
 * Only list/read operations are exposed without an active session context;
 * mutations require an explicit campaign_id exactly like the combat tools.
 */
@Component
public class StealthNpcMcpTools {

    private final StealthNpcAiService stealthNpcAiService;
    private final ObjectMapper objectMapper;
    private final McpToolWrapper toolWrapper;

    @Autowired
    public StealthNpcMcpTools(StealthNpcAiService stealthNpcAiService,
                              ObjectMapper objectMapper,
                              McpToolWrapper toolWrapper) {
        this.stealthNpcAiService = stealthNpcAiService;
        this.objectMapper = objectMapper;
        this.toolWrapper = toolWrapper;
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                initializeStealthNpcTool(),
                planStealthMovesTool(),
                executeStealthMoveTool(),
                getStealthStateTool(),
                setStealthVisibilityTool(),
                stealthPerceptionCheckTool(),
                dismissStealthNpcTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification initializeStealthNpcTool() {
        Tool tool = new Tool(
                "initialize_stealth_npc",
                "Initialize an AI-controlled stealthed NPC for a campaign and generate its opening "
                        + "tactical plan. Campaign scoped; fails closed on unknown campaigns.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"},
                    "npc_name": {"type": "string", "minLength": 1, "description": "Display name"},
                    "visibility": {"type": "string", "description": "hidden|invisible|greater_invis|visible (default hidden)"},
                    "stealth_bonus": {"type": "integer", "description": "NPC stealth skill bonus"},
                    "perception_bonus": {"type": "integer", "description": "NPC perception bonus"},
                    "stat_block_text": {"type": "string", "description": "Optional stat block text for AI context"},
                    "party_context": {"type": "string", "description": "Optional party description for the AI"},
                    "grid_context": {"type": "string", "description": "Optional map/grid description for the AI"}
                },
                "required": ["campaign_id", "npc_id", "npc_name"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                String npcName = McpToolRegistry.getRequiredString(args, "npc_name");
                String visibility = McpToolRegistry.getOptionalString(args, "visibility");
                Integer stealthBonus = McpToolRegistry.getOptionalInt(args, "stealth_bonus");
                StealthNpcStateDTO state = stealthNpcAiService.initializeStealthSession(
                        campaignId, npcId, npcName,
                        McpToolRegistry.getOptionalString(args, "stat_block_text"),
                        visibility,
                        stealthBonus == null ? 0 : stealthBonus,
                        McpToolRegistry.getOptionalString(args, "party_context"),
                        McpToolRegistry.getOptionalString(args, "grid_context"));
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(stateEnvelope(campaignId, state), objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification planStealthMovesTool() {
        Tool tool = new Tool(
                "plan_stealth_moves",
                "Ask the NPC's AI for more tactical moves (queued only; nothing executes). "
                        + "Hardcoded fallback plans when the AI is unavailable.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"},
                    "current_round": {"type": "integer", "minimum": 1, "description": "Round being planned for"},
                    "party_context": {"type": "string", "description": "Optional party description"},
                    "grid_context": {"type": "string", "description": "Optional map/grid description"}
                },
                "required": ["campaign_id", "npc_id", "current_round"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                Integer round = McpToolRegistry.getOptionalInt(args, "current_round");
                var moves = stealthNpcAiService.requestMoreMoves(campaignId, npcId,
                        McpToolRegistry.getOptionalString(args, "party_context"),
                        McpToolRegistry.getOptionalString(args, "grid_context"),
                        round == null ? 1 : round);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("campaignId", campaignId);
                data.put("npcId", npcId);
                data.put("queued", moves.size());
                data.put("moves", moves);
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(data, objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification executeStealthMoveTool() {
        Tool tool = new Tool(
                "execute_stealth_move",
                "Execute the NPC's next queued move; applies Pathfinder 1e stealth posture effects "
                        + "(moving +20, stationary +40, attack breaks normal invisibility) and persists.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"}
                },
                "required": ["campaign_id", "npc_id"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                StealthNpcStateDTO state = stealthNpcAiService.executeNextMove(campaignId, npcId);
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(stateEnvelope(campaignId, state), objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getStealthStateTool() {
        Tool tool = new Tool(
                "get_stealth_npc",
                "Read one stealthed NPC's persisted state: visibility, current stealth result, "
                        + "queued/executed moves, and which characters have detected it. Read-only.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"}
                },
                "required": ["campaign_id", "npc_id"]
            }
            """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                StealthNpcStateDTO state = stealthNpcAiService.getStealthState(campaignId, npcId);
                if (state == null) {
                    return McpToolRegistry.errorResult("No stealth state for NPC " + npcId);
                }
                return McpToolRegistry.successResult(stateEnvelope(campaignId, state), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification setStealthVisibilityTool() {
        Tool tool = new Tool(
                "set_stealth_visibility",
                "Set physical visibility (hidden|visible|invisible|greater_invis), or use rehide:true "
                        + "for a new stationary hide attempt without cancelling invisibility. Provide "
                        + "exactly one of visibility or rehide:true. Detection remains per observer.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"},
                    "visibility": {"type": "string", "enum": ["hidden", "visible", "invisible", "greater_invis"],
                        "description": "New physical visibility (omit when rehide is true)"},
                    "rehide": {"type": "boolean", "description": "Start a new hide attempt, preserving active invisibility"}
                },
                "required": ["campaign_id", "npc_id"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                boolean rehide = Boolean.TRUE.equals(args.get("rehide"));
                if (rehide && args.containsKey("visibility")) {
                    throw new IllegalArgumentException("Provide visibility or rehide:true, not both");
                }
                StealthNpcStateDTO state = rehide
                        ? stealthNpcAiService.rehide(campaignId, npcId)
                        : stealthNpcAiService.updateVisibility(campaignId, npcId,
                            McpToolRegistry.getRequiredString(args, "visibility"));
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(stateEnvelope(campaignId, state), objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification stealthPerceptionCheckTool() {
        Tool tool = new Tool(
                "stealth_perception_check",
                "Run a character's Perception check against the NPC's active stealth result "
                        + "(distance penalty -1 per 10ft). On success the character is recorded "
                        + "as having detected the NPC.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"},
                    "character_id": {"type": "integer", "minimum": 1, "description": "Perceiving character ID"},
                    "perception_bonus": {"type": "integer", "description": "Character Perception bonus"},
                    "distance_feet": {"type": "integer", "minimum": 0, "description": "Explicit manual-GM distance, mutually exclusive with a saved board"},
                    "saved_grid_id": {"type": "integer", "minimum": 1, "description": "Configured campaign board for visual perception"},
                    "expected_revision": {"type": "string", "description": "Required with saved_grid_id; must match the current board"}
                },
                "required": ["campaign_id", "npc_id", "character_id", "perception_bonus"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                Long characterId = requiredSafeId(args, "character_id");
                Integer bonus = McpToolRegistry.getOptionalInt(args, "perception_bonus");
                Integer distance = McpToolRegistry.getOptionalInt(args, "distance_feet");
                Long savedGridId = args.containsKey("saved_grid_id") ? requiredSafeId(args, "saved_grid_id") : null;
                if (savedGridId != null) {
                    if (distance != null) throw new IllegalArgumentException("Use either manual distance_feet or saved_grid_id");
                    var checked = stealthNpcAiService.makeBoardPerceptionCheck(campaignId, npcId, characterId,
                            bonus == null ? 0 : bonus, savedGridId,
                            McpToolRegistry.getRequiredString(args, "expected_revision"));
                    Map<String, Object> data = stateEnvelope(campaignId, checked.state());
                    data.put("checkPerformed", checked.checkPerformed());
                    data.put("reason", checked.reason());
                    data.put("board", checked.board());
                    var roll = checked.perception();
                    data.put("detected", roll != null && roll.detected());
                    data.put("roll", roll == null ? null : roll.roll());
                    data.put("total", roll == null ? null : roll.total());
                    data.put("adjusted", roll == null ? null : roll.adjusted());
                    data.put("distancePenalty", roll == null ? null : roll.distancePenalty());
                    return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(data, objectMapper), null);
                }
                if (args.containsKey("expected_revision")) throw new IllegalArgumentException("expected_revision requires saved_grid_id");
                if (distance == null) throw new IllegalArgumentException("Provide manual distance_feet or saved_grid_id and expected_revision");
                PerceptionResult result = stealthNpcAiService.makePerceptionCheck(
                        campaignId, npcId, characterId,
                        bonus == null ? 0 : bonus, distance);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("campaignId", campaignId);
                data.put("npcId", npcId);
                data.put("detected", result.detected());
                data.put("roll", result.roll());
                data.put("total", result.total());
                data.put("adjusted", result.adjusted());
                data.put("detectionDC", result.dc());
                data.put("distancePenalty", result.distancePenalty());
                data.put("visibility", result.state().getVisibility());
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(data, objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification dismissStealthNpcTool() {
        Tool tool = new Tool(
                "dismiss_stealth_npc",
                "Remove a stealthed NPC's AI state (combat ended or the GM dismissed it). "
                        + "Campaign scoped; deleting the campaign cascades.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {"type": "integer", "minimum": 1, "description": "Campaign/game ID"},
                    "npc_id": {"type": "string", "minLength": 1, "description": "Host NPC identifier"}
                },
                "required": ["campaign_id", "npc_id"]
            }
            """);
        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requiredSafeId(args, "campaign_id");
                String npcId = McpToolRegistry.getRequiredString(args, "npc_id");
                stealthNpcAiService.removeStealthNpc(campaignId, npcId);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("campaignId", campaignId);
                data.put("npcId", npcId);
                data.put("dismissed", true);
                return McpToolWrapper.UndoableResult.of(
                        McpToolRegistry.successResult(data, objectMapper), null);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private static long requiredSafeId(Map<String, Object> args, String name) {
        Object value = args.get(name);
        if (!(value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long
                || value instanceof BigInteger)) throw new IllegalArgumentException(name + " must be a positive safe integer");
        long id;
        try { id = new BigInteger(value.toString()).longValueExact(); }
        catch (ArithmeticException exception) { throw new IllegalArgumentException(name + " is outside the identity range"); }
        if (id < 1 || id > ExactPositiveIdDeserializer.MAX_SAFE_ID) throw new IllegalArgumentException(name + " is outside the identity range");
        return id;
    }

    private Map<String, Object> stateEnvelope(Long campaignId, StealthNpcStateDTO state) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("campaignId", campaignId);
        data.put("npcId", state.getNpcId());
        data.put("npcName", state.getNpcName());
        data.put("visibility", state.getVisibility());
        data.put("stealthBonus", state.getStealthBonus());
        data.put("currentStealthCheck", state.getCurrentStealthCheck());
        data.put("moving", state.isMoving());
        data.put("detectionDC", state.getDetectionDC());
        data.put("missChance", state.getMissChance());
        data.put("invisibilityStealthModifier", state.getInvisibilityStealthModifier());
        data.put("partyDetectionStatus", new LinkedHashMap<>(state.getPartyDetectionStatus()));
        data.put("queuedMoves", new ArrayList<>(state.getQueuedMoves()));
        data.put("executedMoves", new ArrayList<>(state.getExecutedMoves()));
        data.put("detectedByCharacterIds", new ArrayList<>(state.getDetectedByCharacterIds()));
        data.put("totalMovesGenerated", state.getTotalMovesGenerated());
        data.put("totalPerceptionChecks", state.getTotalPerceptionChecks());
        return data;
    }
}
