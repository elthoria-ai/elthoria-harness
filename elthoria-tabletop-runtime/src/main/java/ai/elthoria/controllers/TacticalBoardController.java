package ai.elthoria.controllers;

import ai.elthoria.contracts.board.*;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.services.board.TacticalBoardService;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;

/** Trusted-local GM host only. Ownership checks are not authentication. */
@RestController
@RequestMapping("/api/tactical-boards")
@CrossOrigin(origins = {"${elthoria.tactical-board.localhost-origin:http://localhost:8090}",
        "${elthoria.tactical-board.loopback-origin:http://127.0.0.1:8090}"},
        methods = {RequestMethod.GET, RequestMethod.POST}, maxAge = 600)
public class TacticalBoardController {
    private final TacticalBoardService boards;
    private static final ObjectMapper COMMANDS = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION).build();
    static {
        COMMANDS.coercionConfigFor(LogicalType.Textual).setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail).setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
    }
    public TacticalBoardController(TacticalBoardService boards) { this.boards = boards; }
    @GetMapping("/{savedGridId}")
    public TacticalBoardSnapshot get(@PathVariable("savedGridId") long savedGridId, @RequestParam("campaignId") Long campaignId) {
        return boards.get(savedGridId, campaignId);
    }
    @PostMapping(value = "/{savedGridId}/commands", consumes = "application/json")
    public TacticalBoardResult applyRequest(@PathVariable("savedGridId") long savedGridId, HttpServletRequest request) throws IOException {
        // Read bounded raw JSON regardless of application message-converter order.
        byte[] body = request.getInputStream().readNBytes(150_001);
        if (body.length > 150_000) throw TacticalBoardService.invalid("Command exceeds size limit");
        try { return apply(savedGridId, StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body)).toString()); }
        catch (CharacterCodingException error) { throw TacticalBoardService.invalid("Invalid tactical-board command UTF-8"); }
    }
    public TacticalBoardResult apply(long savedGridId, String body) {
        return boards.apply(savedGridId, parseCommand(body));
    }
    /** Shared strict transport decoder. Never changes global application JSON settings. */
    public static TacticalBoardCommand parseCommand(String body) {
        try {
            if (body == null || body.length() > 150_000 || body.getBytes(StandardCharsets.UTF_8).length > 150_000)
                throw new IllegalArgumentException();
            JsonNode node = COMMANDS.readTree(body);
            if (node == null || !node.isObject()) throw new IllegalArgumentException();
            for (String[] alias : new String[][] {{"campaignId", "campaign_id"}, {"expectedRevision", "expected_revision"},
                    {"commandId", "command_id"}, {"baseCells", "base_cells"}, {"subjectId", "subject_id"}}) {
                if (node.has(alias[0]) && node.has(alias[1])) throw new IllegalArgumentException();
            }
            return COMMANDS.treeToValue(node, TacticalBoardCommand.class);
        } catch (Exception e) { throw TacticalBoardService.invalid("Invalid tactical-board command JSON"); }
    }
    @ExceptionHandler(TacticalBoardException.class)
    public ResponseEntity<Map<String, String>> failure(TacticalBoardException error) {
        return ResponseEntity.status(error.status()).body(Map.of("code", error.code(), "message", error.getMessage()));
    }
}
