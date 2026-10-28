package ai.elthoria.campaign.action;

import ai.elthoria.contracts.chat.ChatActionDefinition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Objects;

/**
 * Validates provider-neutral action payloads before a host executes them.
 */
public final class ActionPayloadValidator {

    private final ObjectMapper objectMapper;

    public ActionPayloadValidator(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    public ActionValidationResult validate(ChatActionDefinition action) {
        if (action == null) {
            return ActionValidationResult.rejected("Action is required");
        }
        return validate(action.actionType(), action.actionPayload());
    }

    public ActionValidationResult validate(String actionType, String payload) {
        if (actionType == null || actionType.isBlank()) {
            return ActionValidationResult.rejected("Action type is required");
        }
        if (payload == null || payload.isBlank()) {
            return ActionValidationResult.rejected("Action payload is required");
        }

        try {
            JsonNode node = objectMapper.readTree(payload);
            return switch (actionType) {
                case "UPDATE_GRID" -> validateGridUpdate(node);
                case "PLACE_ENTITY" -> require(node, "PLACE_ENTITY", "name", "x", "y");
                case "UPDATE_HP" -> require(node, "UPDATE_HP", "targetId", "change");
                case "ROLL_DICE" -> require(node, "ROLL_DICE", "dice");
                case "ADD_JOURNAL_ENTRY" -> require(node, "ADD_JOURNAL_ENTRY", "title");
                default -> ActionValidationResult.accepted();
            };
        } catch (Exception exception) {
            return ActionValidationResult.rejected("Invalid JSON: " + exception.getMessage());
        }
    }

    private ActionValidationResult validateGridUpdate(JsonNode node) {
        if (!node.has("cells") || !node.get("cells").isArray()) {
            return ActionValidationResult.rejected("UPDATE_GRID requires 'cells' array");
        }
        for (JsonNode cell : node.get("cells")) {
            if (!cell.has("x") || !cell.has("y")) {
                return ActionValidationResult.rejected(
                        "Each UPDATE_GRID cell requires 'x' and 'y' coordinates");
            }
        }
        return ActionValidationResult.accepted();
    }

    private ActionValidationResult require(JsonNode node, String actionType, String... fields) {
        for (String field : fields) {
            if (!node.has(field)) {
                return ActionValidationResult.rejected(
                        actionType + " requires '" + field + "'");
            }
        }
        return ActionValidationResult.accepted();
    }
}
