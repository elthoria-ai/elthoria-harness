package ai.elthoria.mcp;

import ai.elthoria.contracts.board.HexBoardCommand;
import ai.elthoria.services.board.HexBoardException;
import ai.elthoria.services.board.HexBoardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** Same service/envelopes as REST. The parent MCP provider registers these specifications. */
@Component
public class HexBoardMcpTools {
    private final HexBoardService boards;
    private final ObjectMapper json;

    public HexBoardMcpTools(HexBoardService boards, ObjectMapper json) {
        this.boards = boards;
        this.json = json;
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        Tool get = new Tool("get_hex_board", "Read a player-safe persisted campaign hex board. Trusted local GM host only.", """
            {"type":"object","additionalProperties":false,"properties":{
              "map_id":{"type":"integer","minimum":1},"campaign_id":{"type":"integer","minimum":1}},
             "required":["map_id","campaign_id"]}
            """);
        Tool apply = new Tool("apply_hex_board_command", "Apply a revision-checked GM terrain edit, NOT rules-validated movement. Trusted local GM host only.", """
            {"type":"object","additionalProperties":false,"properties":{
              "map_id":{"type":"integer","minimum":1},"campaign_id":{"type":"integer","minimum":1},
              "expected_revision":{"type":"string","minLength":1,"maxLength":200},
              "command_id":{"type":"string","minLength":1,"maxLength":128},
              "type":{"type":"string","enum":["set_terrain"]},
              "coordinate":{"type":"string"},"terrain":{"type":"string","minLength":1,"maxLength":64}},
             "required":["map_id","campaign_id","expected_revision","command_id","type","coordinate","terrain"]}
            """);
        return List.of(
                new McpServerFeatures.SyncToolSpecification(get, (exchange, args) -> invoke(() -> {
                    keys(args, Set.of("map_id", "campaign_id"));
                    return boards.get(id(args, "map_id"), id(args, "campaign_id"));
                })),
                new McpServerFeatures.SyncToolSpecification(apply, (exchange, args) -> invoke(() -> {
                    keys(args, Set.of("map_id", "campaign_id", "expected_revision", "command_id", "type", "coordinate", "terrain"));
                    return boards.apply(id(args, "map_id"), new HexBoardCommand(HexBoardCommand.SCHEMA_VERSION,
                            id(args, "campaign_id"), text(args, "expected_revision"), text(args, "command_id"),
                            text(args, "type"), text(args, "coordinate"), text(args, "terrain")));
                })));
    }

    private CallToolResult invoke(Supplier<Object> operation) {
        try { return McpToolRegistry.successResult(operation.get(), json); }
        catch (HexBoardException e) {
            // Match REST's safe error payload, carried in MCP's standard error result.
            CallToolResult payload = McpToolRegistry.successResult(Map.of("code", e.code(), "message", e.getMessage()), json);
            return new CallToolResult(payload.content(), true);
        } catch (IllegalArgumentException e) {
            return McpToolRegistry.errorResult("Invalid hex-board arguments");
        } catch (Exception e) {
            return McpToolRegistry.errorResult("Hex-board operation failed");
        }
    }

    private static void keys(Map<String, Object> args, Set<String> allowed) {
        if (args == null || !allowed.containsAll(args.keySet())) throw new IllegalArgumentException();
    }

    private static Long id(Map<String, Object> args, String key) {
        if (!(args.get(key) instanceof Number number)) throw new IllegalArgumentException();
        try { return new BigDecimal(number.toString()).longValueExact(); }
        catch (ArithmeticException | NumberFormatException e) { throw new IllegalArgumentException(); }
    }

    private static String text(Map<String, Object> args, String key) {
        if (!(args.get(key) instanceof String value)) throw new IllegalArgumentException();
        return value;
    }
}
