package ai.elthoria.mcp;

import ai.elthoria.contracts.board.TacticalBoardCommand;
import ai.elthoria.controllers.TacticalBoardController;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.services.board.TacticalBoardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;

/** Parent provider registers getToolSpecifications(); identical persisted service to REST. */
@Component
public class TacticalBoardMcpTools {
    private final TacticalBoardService boards;
    private final ObjectMapper json;
    private final PlayConnectionMcpTools connections;

    /** Retained for callers that only use the original board tools; show fails closed without runtime binding. */
    public TacticalBoardMcpTools(TacticalBoardService boards, ObjectMapper json) { this(boards, json, null); }
    @Autowired
    public TacticalBoardMcpTools(TacticalBoardService boards, ObjectMapper json, PlayConnectionMcpTools connections) {
        this.boards = boards; this.json = json; this.connections = connections;
    }
    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        Tool get = new Tool("get_tactical_board", "Read a persisted trusted-local GM tactical board. NOT player safe.", """
            {"type":"object","additionalProperties":false,"properties":{
              "saved_grid_id":{"type":"integer","minimum":1},"campaign_id":{"type":"integer","minimum":1}},
             "required":["saved_grid_id","campaign_id"]}
            """);
        Tool apply = new Tool("apply_tactical_board_command", "Activate a GM board, edit a subject position, or configure explicit square perception/movement profiles. configure-movement explicitly declares square-single-cell-ground.v1 or square-single-cell-ground.v2, feetPerCell 5, identity bindings and traversableCells; all subjects occupy one cell and only ordinary ground is supported. v1 requires difficultCells omitted or null; v2 requires an explicit difficultCells array (can be empty), with unique in-bounds cells that are a subset of traversableCells. Entering a difficult cell costs a fixed 10 feet orthogonally or 15 feet diagonally; no terrain immunity is inferred. Configuration and editor move are NOT combat/rules-validated movement; use execute_combat_command with adjudicate_npc_move or adjudicate_pc_move for NPC or PC combat movement. NOT player safe.", """
            {"type":"object","additionalProperties":false,"properties":{
              "saved_grid_id":{"type":"integer","minimum":1},"campaign_id":{"type":"integer","minimum":1},
              "schemaVersion":{"type":"string","const":"elthoria.tactical-board-command.v1"},
              "expected_revision":{"type":"string","minLength":1,"maxLength":200},
              "command_id":{"type":"string","minLength":1,"maxLength":128},
              "type":{"type":"string","enum":["activate","move","configure-perception","configure-movement"]},
              "layout":{"type":"object","additionalProperties":false,"properties":{
                "gridType":{"type":"string","enum":["square","hex-pointy","hex-flat"]},
                "offsetType":{"type":"string","enum":["odd-r","even-r","odd-q","even-q"]}},"required":["gridType"]},
              "perceptionProfile":{"type":"object","additionalProperties":false,"properties":{
                "sightModel":{"type":"string","enum":["square-point-supercover.v1"]},
                "feetPerCell":{"type":"integer","minimum":1,"maximum":100},
                "bindings":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{
                  "subjectId":{"type":"string"},"characterId":{"type":"integer","minimum":1},"stealthNpcId":{"type":"string"}},"required":["subjectId"]}},
                "opaqueCells":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{"x":{"type":"integer"},"y":{"type":"integer"}},"required":["x","y"]}}},
                "required":["sightModel","feetPerCell","bindings","opaqueCells"]},
              "movementProfile":{"type":"object","additionalProperties":false,"properties":{
                "movementModel":{"type":"string","enum":["square-single-cell-ground.v1","square-single-cell-ground.v2"]},
                "feetPerCell":{"type":"integer","const":5},
                "bindings":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{
                  "subjectId":{"type":"string","minLength":1,"maxLength":256},
                  "characterId":{"type":"integer","minimum":1,"maximum":9007199254740991},
                  "encounterEntryId":{"type":"integer","minimum":1,"maximum":9007199254740991}},
                  "required":["subjectId"],"oneOf":[{"required":["characterId"]},{"required":["encounterEntryId"]}]}},
                "traversableCells":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{
                  "x":{"type":"integer","minimum":0,"maximum":2147483647},
                  "y":{"type":"integer","minimum":0,"maximum":2147483647}},"required":["x","y"]}},
                "difficultCells":{"type":["array","null"],"uniqueItems":true,"items":{"type":"object","additionalProperties":false,"properties":{
                  "x":{"type":"integer","minimum":0,"maximum":2147483647},
                  "y":{"type":"integer","minimum":0,"maximum":2147483647}},"required":["x","y"]}}},
                "required":["movementModel","feetPerCell","bindings","traversableCells"],
                "oneOf":[
                  {"properties":{"movementModel":{"const":"square-single-cell-ground.v1"},"difficultCells":{"type":"null"}}},
                  {"properties":{"movementModel":{"const":"square-single-cell-ground.v2"},"difficultCells":{"type":"array"}},"required":["difficultCells"]}]},
              "base_cells":{"type":"string"},"subject_id":{"type":"string"},
              "from":{"type":"object","additionalProperties":false,"properties":{"x":{"type":"integer"},"y":{"type":"integer"}},"required":["x","y"]},
              "to":{"type":"object","additionalProperties":false,"properties":{"x":{"type":"integer"},"y":{"type":"integer"}},"required":["x","y"]}},
             "required":["saved_grid_id","campaign_id","expected_revision","command_id","type"]}
            """);
        Tool show = new Tool("show_tactical_board", "Read-only inline display request for an activated persisted GM tactical board. NOT player safe. No save, generation, activation or movement.", """
            {"type":"object","additionalProperties":false,"properties":{
              "saved_grid_id":{"type":"integer","minimum":1,"maximum":9007199254740991},
              "campaign_id":{"type":"integer","minimum":1,"maximum":9007199254740991}},
             "required":["saved_grid_id","campaign_id"]}
            """);
        return List.of(new McpServerFeatures.SyncToolSpecification(get, (exchange, args) -> invoke(() -> {
            if (args == null || !Set.of("saved_grid_id", "savedGridId", "campaign_id", "campaignId").containsAll(args.keySet())) throw TacticalBoardService.invalid("Invalid tactical-board arguments");
            return boards.get(id(args, "saved_grid_id", "savedGridId"), id(args, "campaign_id", "campaignId"));
        })), new McpServerFeatures.SyncToolSpecification(apply, (exchange, args) -> invoke(() -> {
            long savedGridId = id(args, "saved_grid_id", "savedGridId");
            Map<String, Object> command = new LinkedHashMap<>(args);
            command.remove("saved_grid_id"); command.remove("savedGridId");
            command.putIfAbsent("schemaVersion", TacticalBoardCommand.SCHEMA_VERSION);
            try { return boards.apply(savedGridId, TacticalBoardController.parseCommand(json.writeValueAsString(command))); }
            catch (TacticalBoardException e) { throw e; }
            catch (Exception e) { throw TacticalBoardService.invalid("Invalid tactical-board arguments"); }
        })), new McpServerFeatures.SyncToolSpecification(show, (exchange, args) -> invoke(() -> show(args))));
    }
    private Object show(Map<String, Object> args) {
        if (args == null || !args.keySet().equals(Set.of("saved_grid_id", "campaign_id")))
            throw TacticalBoardService.invalid("Explicit saved_grid_id and campaign_id only are required");
        long savedGridId = safeId(args, "saved_grid_id"), campaignId = safeId(args, "campaign_id");
        // This is the same persisted ownership/activation check as get_tactical_board, never a draft lookup or activation.
        var snapshot = boards.get(savedGridId, campaignId);
        String runtimeId = connections == null ? null : connections.runtimeId();
        if (runtimeId == null || !runtimeId.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
            throw new TacticalBoardException(503, "NOT_READY", "Current play runtime identity is unavailable");
        return Map.of("presentation", Map.of("version", 1, "kind", "elthoria.tactical-board", "data", Map.of(
                "campaignId", campaignId, "savedGridId", savedGridId, "runtimeId", runtimeId,
                "observedRevision", snapshot.revision())));
    }
    private static long safeId(Map<String, Object> args, String name) {
        long value = id(args, name, name.equals("campaign_id") ? "campaignId" : "savedGridId");
        if (value <= 0 || value > 9_007_199_254_740_991L)
            throw TacticalBoardService.invalid("Positive safe-integer board and campaign ids are required");
        return value;
    }
    private CallToolResult invoke(Supplier<Object> operation) {
        try { return McpToolRegistry.successResult(operation.get(), json); }
        catch (TacticalBoardException e) {
            CallToolResult payload = McpToolRegistry.successResult(Map.of("code", e.code(), "message", e.getMessage()), json);
            return new CallToolResult(payload.content(), true);
        } catch (Exception e) { return McpToolRegistry.errorResult("Tactical-board operation failed"); }
    }
    private static long id(Map<String, Object> args, String snake, String camel) {
        if (args == null || args.containsKey(snake) && args.containsKey(camel)) throw TacticalBoardService.invalid("Invalid board id");
        Object value = args.containsKey(snake) ? args.get(snake) : args.get(camel);
        if (!(value instanceof Number n)) throw TacticalBoardService.invalid("Integer board id is required");
        try { return new BigDecimal(n.toString()).longValueExact(); }
        catch (Exception e) { throw TacticalBoardService.invalid("Integer board id is required"); }
    }
}
