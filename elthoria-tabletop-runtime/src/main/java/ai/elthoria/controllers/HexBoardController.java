package ai.elthoria.controllers;

import ai.elthoria.contracts.board.HexBoardCommand;
import ai.elthoria.contracts.board.HexBoardResult;
import ai.elthoria.contracts.board.HexBoardSnapshot;
import ai.elthoria.services.board.HexBoardException;
import ai.elthoria.services.board.HexBoardService;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Trusted local GM-host endpoints, not an authenticated remote multiplayer service. */
@RestController
@RequestMapping("/api/hex-boards")
@CrossOrigin(origins = {"${elthoria.hex-board.localhost-origin:http://localhost:8090}",
        "${elthoria.hex-board.loopback-origin:http://127.0.0.1:8090}"},
        methods = {RequestMethod.GET, RequestMethod.POST}, maxAge = 600)
public class HexBoardController {
    private final HexBoardService boards;
    // Local command-only parser: do not weaken or change the application's global JSON policy.
    private final ObjectReader commands = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .build().readerFor(HexBoardCommand.class);

    public HexBoardController(HexBoardService boards) { this.boards = boards; }

    @GetMapping("/{mapId}")
    public HexBoardSnapshot get(@PathVariable("mapId") long mapId, @RequestParam("campaignId") Long campaignId) {
        return boards.get(mapId, campaignId);
    }

    @PostMapping(value = "/{mapId}/commands", consumes = "application/json")
    public HexBoardResult applyRequest(@PathVariable("mapId") long mapId, HttpServletRequest request) throws IOException {
        // Do not let application-wide Jackson-first converters deserialize a raw
        // JSON object as String before the isolated strict command parser runs.
        byte[] body = request.getInputStream().readNBytes(4097);
        if (body.length > 4096) throw new HexBoardException(400, "invalid_board", "Command exceeds size limit");
        return apply(mapId, new String(body, StandardCharsets.UTF_8));
    }

    public HexBoardResult apply(long mapId, String body) {
        if (body.length() > 4096) throw new HexBoardException(400, "invalid_board", "Command exceeds size limit");
        final HexBoardCommand command;
        try { command = commands.readValue(body); }
        catch (JsonProcessingException e) {
            throw new HexBoardException(400, "invalid_board", "Invalid command JSON");
        }
        return boards.apply(mapId, command);
    }

    @ExceptionHandler(HexBoardException.class)
    public ResponseEntity<Map<String, String>> failure(HexBoardException error) {
        return ResponseEntity.status(error.status()).body(Map.of("code", error.code(), "message", error.getMessage()));
    }
}
