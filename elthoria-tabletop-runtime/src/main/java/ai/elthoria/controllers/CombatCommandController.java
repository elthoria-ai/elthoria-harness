package ai.elthoria.controllers;

import ai.elthoria.services.combat.CombatCommandService;
import ai.elthoria.services.combat.CombatCommands.Command;
import ai.elthoria.services.combat.CombatCommands.Failure;
import ai.elthoria.services.combat.CombatCommands.Result;
import ai.elthoria.services.combat.CombatCommands.State;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Trusted-local GM host only. Campaign ownership checks are not player authentication. */
@RestController
@RequestMapping("/api/combat-runtime")
@CrossOrigin(origins = {"${elthoria.combat-runtime.localhost-origin:http://localhost:8090}",
        "${elthoria.combat-runtime.loopback-origin:http://127.0.0.1:8090}"},
        methods = {RequestMethod.GET, RequestMethod.POST}, maxAge = 600)
public class CombatCommandController {
    private static final int MAX_COMMAND_BYTES = 32 * 1024;
    private static final ObjectMapper COMMANDS = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION).build();
    private final CombatCommandService commands;

    public CombatCommandController(CombatCommandService commands) { this.commands = commands; }

    @GetMapping("/{trackerId}")
    public State get(@PathVariable("trackerId") long trackerId, @RequestParam("campaignId") Long campaignId) {
        return commands.get(trackerId, campaignId);
    }

    @PostMapping(value = "/{trackerId}/commands", consumes = "application/json")
    public Result executeRequest(@PathVariable("trackerId") long trackerId, HttpServletRequest request) throws IOException {
        // Bound the raw bytes before any application message converter can coerce the command.
        byte[] body = request.getInputStream().readNBytes(MAX_COMMAND_BYTES + 1);
        if (body.length > MAX_COMMAND_BYTES) throw invalid("Command exceeds size limit");
        String text;
        try { text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body)).toString(); }
        catch (CharacterCodingException error) { throw invalid("Invalid combat command UTF-8"); }
        return execute(trackerId, text);
    }

    public Result execute(long trackerId, String body) {
        return commands.execute(trackerId, parseCommand(body));
    }

    /** Shared strict HTTP/MCP decoder; does not change global application JSON settings. */
    public static Command parseCommand(String body) {
        try {
            if (body == null || body.length() > MAX_COMMAND_BYTES
                    || body.getBytes(StandardCharsets.UTF_8).length > MAX_COMMAND_BYTES) throw new IllegalArgumentException();
            JsonNode node = COMMANDS.readTree(body);
            if (node == null || !node.isObject()) throw new IllegalArgumentException();
            // Jackson may otherwise coerce numbers/booleans to strings even with scalar coercion disabled.
            for (String field : List.of("schemaVersion", "commandId", "expectedRevision", "type", "actionType")) {
                JsonNode value = node.get(field);
                if (value != null && !value.isNull() && !value.isTextual()) throw new IllegalArgumentException();
            }
            // Command-specific bounds and costs stay in the service; transport enforces the Java numeric ranges.
            for (String field : List.of("campaignId", "actorEntryId", "targetEntryId", "amount", "preparedSpellId", "meleeAttackIndex")) {
                JsonNode value = node.get(field);
                if (value != null && !value.isNull() && (!value.isIntegralNumber()
                        || ((field.equals("amount") || field.equals("meleeAttackIndex"))
                        ? !value.canConvertToInt() : !value.canConvertToLong())))
                    throw new IllegalArgumentException();
            }
            JsonNode movement = node.get("movement");
            if (movement != null && !movement.isNull()) {
                if (!movement.isObject()) throw new IllegalArgumentException();
                for (String field : List.of("boardRevision", "subjectId")) {
                    JsonNode value = movement.get(field);
                    if (value != null && !value.isNull() && !value.isTextual()) throw new IllegalArgumentException();
                }
                JsonNode savedGridId = movement.get("savedGridId");
                if (savedGridId != null && !savedGridId.isNull()
                        && (!savedGridId.isIntegralNumber() || !savedGridId.canConvertToLong()))
                    throw new IllegalArgumentException();
                JsonNode path = movement.get("path");
                if (path != null && !path.isNull()) {
                    if (!path.isArray()) throw new IllegalArgumentException();
                    for (JsonNode position : path) {
                        if (!position.isObject()) throw new IllegalArgumentException();
                        for (String field : List.of("x", "y")) {
                            JsonNode value = position.get(field);
                            if (value != null && !value.isNull()
                                    && (!value.isIntegralNumber() || !value.canConvertToInt()))
                                throw new IllegalArgumentException();
                        }
                    }
                }
            }
            return COMMANDS.treeToValue(node, Command.class);
        } catch (JsonProcessingException | IllegalArgumentException error) {
            throw invalid("Invalid combat command JSON");
        }
    }

    @ExceptionHandler(Failure.class)
    public ResponseEntity<Map<String, Object>> failure(Failure error) {
        return ResponseEntity.status(error.status()).body(Map.of(
                "status", error.status(), "code", error.code(), "message", error.getMessage()));
    }

    private static Failure invalid(String message) { return new Failure(400, "invalid_combat_command", message); }
}
