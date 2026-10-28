package ai.elthoria.campaign.action;

import ai.elthoria.application.port.ActionParsingPort;
import ai.elthoria.application.port.NarrativeExtractionPort;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts model output into narrative text and provider-neutral structured actions.
 */
public final class ActionResponseInterpreter implements ActionParsingPort, NarrativeExtractionPort {

    private static final Pattern ACTION_BLOCK =
            Pattern.compile("```action\\s*\\R([\\s\\S]*?)\\R```", Pattern.MULTILINE);

    private static final Set<String> KNOWN_ACTION_TYPES = Set.of(
            "UPDATE_GRID", "PLACE_ENTITY", "REMOVE_ENTITY", "MOVE_TOKEN", "REVEAL_AREA",
            "UPDATE_ENTITY_STATS", "SPAWN_ENTITY", "UPDATE_CHARACTER", "UPDATE_HP",
            "APPLY_BUFF", "REMOVE_BUFF", "SET_CONDITION", "UPDATE_RESOURCES", "ROLL_DICE",
            "UPDATE_INITIATIVE", "TRIGGER_TRAP", "START_COMBAT", "END_COMBAT",
            "ADD_JOURNAL_ENTRY", "REVEAL_SECRET", "SPAWN_LOOT", "UPDATE_QUEST",
            "GENERATE_ENCOUNTER", "GENERATE_NPC", "GENERATE_ROOM", "GENERATE_LOOT",
            "REQUEST_CLARIFICATION", "SUGGEST_OPTIONS");

    private static final Set<String> APPROVAL_REQUIRED = Set.of(
            "REMOVE_ENTITY", "UPDATE_CHARACTER", "UPDATE_HP",
            "GENERATE_ENCOUNTER", "START_COMBAT", "END_COMBAT");

    private final ObjectMapper objectMapper;

    public ActionResponseInterpreter(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public List<ChatActionDefinition> parse(String response) {
        if (response == null || response.isBlank()) {
            return List.of();
        }

        List<ChatActionDefinition> actions = new ArrayList<>();
        Matcher matcher = ACTION_BLOCK.matcher(response);
        int orderIndex = 0;
        while (matcher.find()) {
            ChatActionDefinition action = parseBlock(matcher.group(1).trim(), orderIndex);
            if (action != null) {
                actions.add(action);
                orderIndex++;
            }
        }
        return List.copyOf(actions);
    }

    @Override
    public String extractNarrative(String response) {
        if (response == null) {
            return "";
        }
        return ACTION_BLOCK.matcher(response)
                .replaceAll("")
                .trim()
                .replaceAll("\\n{3,}", "\n\n");
    }

    private ChatActionDefinition parseBlock(String payload, int orderIndex) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            if (!node.hasNonNull("type")) {
                return null;
            }

            String type = node.get("type").asText();
            if (!KNOWN_ACTION_TYPES.contains(type)) {
                return null;
            }

            return new ChatActionDefinition(
                    type,
                    payload,
                    "PENDING",
                    orderIndex,
                    APPROVAL_REQUIRED.contains(type));
        } catch (Exception ignored) {
            return null;
        }
    }
}
