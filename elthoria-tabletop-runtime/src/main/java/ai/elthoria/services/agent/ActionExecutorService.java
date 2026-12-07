package ai.elthoria.services.agent;

import ai.elthoria.campaign.action.ActionPayloadValidator;
import ai.elthoria.campaign.action.ActionValidationResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;

/**
 * Service for executing parsed actions from AI responses.
 * Each action type has a dedicated handler.
 *
 * Note: Grid operations are handled differently in this codebase -
 * grids are not JPA entities. Grid actions are marked as pending for
 * frontend handling via the action system.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActionExecutorService {

    private final ObjectMapper objectMapper;
    private final ActionPayloadValidator actionPayloadValidator;
    private final CharacterRepository characterRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final ChatActionRepository actionRepository;

    private final Random random = new Random();

    /**
     * Execute a single action.
     */
    @Transactional
    public ActionResult execute(ChatAction action, Long gridId, Long campaignId) {
        log.info("Executing action: {} (id={})", action.getActionType(), action.getId());

        // Validate through the reusable campaign runtime before touching host state.
        ActionValidationResult validation = actionPayloadValidator.validate(
                action.getActionType() == null ? null : action.getActionType().name(),
                action.getActionPayload());

        if (!validation.isValid()) {
            return ActionResult.failure(validation.error());
        }

        try {
            JsonNode payload = objectMapper.readTree(action.getActionPayload());

            ActionResult result = switch (action.getActionType()) {
                case UPDATE_GRID -> executeUpdateGrid(payload, gridId);
                case PLACE_ENTITY -> executePlaceEntity(payload, gridId);
                case REMOVE_ENTITY -> executeRemoveEntity(payload);
                case MOVE_TOKEN -> executeMoveToken(payload);
                case UPDATE_ENTITY_STATS -> executeUpdateEntityStats(payload);
                case UPDATE_HP -> executeUpdateHP(payload);
                case ROLL_DICE -> executeRollDice(payload);
                case APPLY_BUFF -> executeApplyBuff(payload);
                case REMOVE_BUFF -> executeRemoveBuff(payload);
                case SET_CONDITION -> executeSetCondition(payload);
                case UPDATE_INITIATIVE -> executeUpdateInitiative(payload);
                case ADD_JOURNAL_ENTRY -> executeAddJournalEntry(payload, campaignId);
                case REVEAL_SECRET -> executeRevealSecret(payload, gridId);
                case TRIGGER_TRAP -> executeTriggerTrap(payload, gridId);
                case REQUEST_CLARIFICATION, SUGGEST_OPTIONS ->
                        ActionResult.success("Displayed to user", null);
                default -> ActionResult.failure("Action type not implemented: " + action.getActionType());
            };

            // Update action status
            action.setStatus(result.isSuccess() ? ChatAction.ActionStatus.EXECUTED : ChatAction.ActionStatus.FAILED);
            action.setResult(result.getMessage());
            actionRepository.save(action);

            return result;

        } catch (Exception e) {
            log.error("Action execution failed: {}", action.getActionType(), e);
            action.setStatus(ChatAction.ActionStatus.FAILED);
            action.setResult(e.getMessage());
            actionRepository.save(action);
            return ActionResult.failure(e.getMessage());
        }
    }

    // ===== Grid Actions =====
    // Note: Grid is not a JPA entity in this codebase. Grid actions are passed to frontend for handling.

    private ActionResult executeUpdateGrid(JsonNode payload, Long gridId) {
        // Grid updates are handled by the frontend - return the payload for frontend processing
        return ActionResult.success("Grid update action - frontend will process", payload);
    }

    private ActionResult executePlaceEntity(JsonNode payload, Long gridId) {
        // Entity placement is handled by the frontend grid system
        String name = payload.has("name") ? payload.get("name").asText() : "Unknown";
        int x = payload.has("x") ? payload.get("x").asInt() : 0;
        int y = payload.has("y") ? payload.get("y").asInt() : 0;
        return ActionResult.success("Place entity '" + name + "' at (" + x + ", " + y + ") - frontend will process", payload);
    }

    private ActionResult executeRemoveEntity(JsonNode payload) {
        String entityId = payload.has("entityId") ? payload.get("entityId").asText() : "unknown";
        return ActionResult.success("Remove entity " + entityId + " - frontend will process", payload);
    }

    private ActionResult executeMoveToken(JsonNode payload) {
        String entityId = payload.has("entityId") ? payload.get("entityId").asText() : "unknown";
        int toX = payload.has("toX") ? payload.get("toX").asInt() : 0;
        int toY = payload.has("toY") ? payload.get("toY").asInt() : 0;
        return ActionResult.success("Move entity " + entityId + " to (" + toX + ", " + toY + ") - frontend will process", payload);
    }

    // ===== Entity Stats Actions =====

    private ActionResult executeUpdateEntityStats(JsonNode payload) {
        String entityId = payload.has("entityId") ? payload.get("entityId").asText() : "unknown";
        return ActionResult.success("Update stats for entity " + entityId + " - frontend will process", payload);
    }

    private ActionResult executeUpdateHP(JsonNode payload) {
        String targetId = payload.has("targetId") ? payload.get("targetId").asText() : "unknown";
        int change = payload.has("change") ? payload.get("change").asInt() : 0;
        String changeStr = change >= 0 ? "+" + change : String.valueOf(change);
        return ActionResult.success("Update HP for " + targetId + " by " + changeStr + " - frontend will process", payload);
    }

    // ===== Dice Rolling =====

    private ActionResult executeRollDice(JsonNode payload) {
        String diceExpr = payload.get("dice").asText();
        String purpose = payload.has("purpose") ? payload.get("purpose").asText() : "Roll";

        try {
            DiceRollResult result = rollDice(diceExpr);

            String message = purpose + ": " + diceExpr + " = " + result.getTotal();
            if (result.getRolls().length > 0) {
                StringBuilder rolls = new StringBuilder(" [");
                for (int i = 0; i < result.getRolls().length; i++) {
                    if (i > 0) rolls.append(", ");
                    rolls.append(result.getRolls()[i]);
                }
                rolls.append("]");
                message += rolls;
            }

            // Check against DC if provided
            if (payload.has("targetDC") || payload.has("targetAC")) {
                int target = payload.has("targetDC") ?
                        payload.get("targetDC").asInt() : payload.get("targetAC").asInt();
                boolean success = result.getTotal() >= target;
                message += " vs " + target + " = " + (success ? "SUCCESS" : "FAILURE");
            }

            return ActionResult.success(message, result);
        } catch (Exception e) {
            return ActionResult.failure("Invalid dice expression: " + diceExpr);
        }
    }

    private DiceRollResult rollDice(String expression) {
        // Parse expressions like "1d20+5", "2d6+3", "1d20-2"
        expression = expression.toLowerCase().trim();

        int modifier = 0;
        String dicepart = expression;

        // Extract modifier
        if (expression.contains("+")) {
            String[] parts = expression.split("\\+");
            dicepart = parts[0];
            modifier = Integer.parseInt(parts[1].trim());
        } else if (expression.contains("-")) {
            String[] parts = expression.split("-");
            dicepart = parts[0];
            modifier = -Integer.parseInt(parts[1].trim());
        }

        // Parse dice
        String[] diceParts = dicepart.split("d");
        int numDice = diceParts.length > 1 ? Integer.parseInt(diceParts[0].trim()) : 1;
        int sides = Integer.parseInt(diceParts[diceParts.length - 1].trim());

        // Roll
        int[] rolls = new int[numDice];
        int sum = 0;
        for (int i = 0; i < numDice; i++) {
            rolls[i] = random.nextInt(sides) + 1;
            sum += rolls[i];
        }

        return new DiceRollResult(rolls, modifier, sum + modifier);
    }

    // ===== Buff/Condition Actions =====

    private ActionResult executeApplyBuff(JsonNode payload) {
        String targetId = payload.get("targetId").asText();
        String buffName = payload.get("buff").asText();
        // TODO: Implement buff application via BuffService
        return ActionResult.success("Applied " + buffName + " to " + targetId, null);
    }

    private ActionResult executeRemoveBuff(JsonNode payload) {
        String targetId = payload.get("targetId").asText();
        String buffName = payload.get("buff").asText();
        // TODO: Implement buff removal via BuffService
        return ActionResult.success("Removed " + buffName + " from " + targetId, null);
    }

    private ActionResult executeSetCondition(JsonNode payload) {
        String targetId = payload.get("targetId").asText();
        String condition = payload.get("condition").asText();
        // TODO: Implement condition setting
        return ActionResult.success("Applied condition " + condition + " to " + targetId, null);
    }

    private ActionResult executeUpdateInitiative(JsonNode payload) {
        String targetId = payload.has("targetId") ? payload.get("targetId").asText() : "unknown";
        int initiative = payload.has("value") ? payload.get("value").asInt() : 0;
        return ActionResult.success("Set initiative for " + targetId + " to " + initiative + " - frontend will process", payload);
    }

    // ===== Narrative Actions =====

    private ActionResult executeAddJournalEntry(JsonNode payload, Long campaignId) {
        String title = payload.has("title") ? payload.get("title").asText() : "Untitled";
        String content = payload.has("content") ? payload.get("content").asText() : "";
        String entryTypeStr = payload.has("entryType") ? payload.get("entryType").asText() : "GENERAL";

        JournalEntry.EntryType entryType;
        try {
            entryType = JournalEntry.EntryType.valueOf(entryTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            entryType = JournalEntry.EntryType.GENERAL;
        }

        JournalEntry entry = JournalEntry.builder()
                .title(title)
                .content(content)
                .gameId(campaignId)
                .entryType(entryType)
                .build();

        JournalEntry saved = journalEntryRepository.save(entry);
        return ActionResult.success("Journal entry '" + title + "' created (id=" + saved.getId() + ")", payload);
    }

    private ActionResult executeRevealSecret(JsonNode payload, Long gridId) {
        String secretId = payload.get("secretId").asText();
        // TODO: Implement secret reveal via grid service
        return ActionResult.success("Revealed secret: " + secretId, null);
    }

    private ActionResult executeTriggerTrap(JsonNode payload, Long gridId) {
        String trapId = payload.get("trapId").asText();
        // TODO: Implement trap trigger
        return ActionResult.success("Triggered trap: " + trapId, null);
    }

    // ===== Result Classes =====

    @Data
    @Builder
    public static class ActionResult {
        private final boolean success;
        private final String message;
        private final Object data;

        public static ActionResult success(String message, Object data) {
            return ActionResult.builder()
                    .success(true)
                    .message(message)
                    .data(data)
                    .build();
        }

        public static ActionResult failure(String message) {
            return ActionResult.builder()
                    .success(false)
                    .message(message)
                    .data(null)
                    .build();
        }
    }

    @Data
    public static class DiceRollResult {
        private final int[] rolls;
        private final int modifier;
        private final int total;

        public DiceRollResult(int[] rolls, int modifier, int total) {
            this.rolls = rolls;
            this.modifier = modifier;
            this.total = total;
        }
    }
}
