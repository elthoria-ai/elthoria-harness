package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for logging all MCP tool actions.
 *
 * Provides:
 * - Automatic logging of all tool invocations
 * - Action history with timestamps
 * - Filtering by tool name, category, or time range
 * - Integration with undo system for reversible actions
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpActionLogService {

    private final ObjectMapper objectMapper;

    // Maximum number of actions to keep in memory
    private static final int MAX_LOG_SIZE = 1000;

    // Thread-safe action log
    private final Deque<ActionLogEntry> actionLog = new ConcurrentLinkedDeque<>();

    // Unique ID generator for actions
    private final AtomicLong actionIdGenerator = new AtomicLong(0);

    // Category mapping for tools
    private static final Map<String, String> TOOL_CATEGORIES = new HashMap<>();

    @PostConstruct
    public void initialize() {
        initializeToolCategories();
        log.info("MCP Action Log Service initialized");
    }

    private void initializeToolCategories() {
        // Character tools
        TOOL_CATEGORIES.put("create_character", "character");
        TOOL_CATEGORIES.put("get_character", "character");
        TOOL_CATEGORIES.put("list_characters", "character");
        TOOL_CATEGORIES.put("update_character", "character");
        TOOL_CATEGORIES.put("delete_character", "character");
        TOOL_CATEGORIES.put("add_class_level", "character");
        TOOL_CATEGORIES.put("get_character_summary", "character");
        TOOL_CATEGORIES.put("update_ability_scores", "character");
        TOOL_CATEGORIES.put("add_feat", "character");
        TOOL_CATEGORIES.put("remove_feat", "character");
        TOOL_CATEGORIES.put("add_item_to_inventory", "character");
        TOOL_CATEGORIES.put("update_hit_points", "character");

        // Equipment tools
        TOOL_CATEGORIES.put("create_weapon", "equipment");
        TOOL_CATEGORIES.put("create_armor", "equipment");
        TOOL_CATEGORIES.put("create_accessory", "equipment");
        TOOL_CATEGORIES.put("get_item", "equipment");
        TOOL_CATEGORIES.put("list_items", "equipment");
        TOOL_CATEGORIES.put("delete_item", "equipment");
        TOOL_CATEGORIES.put("equip_item", "equipment");
        TOOL_CATEGORIES.put("unequip_item", "equipment");
        TOOL_CATEGORIES.put("update_item", "equipment");

        // Campaign tools
        TOOL_CATEGORIES.put("create_campaign", "campaign");
        TOOL_CATEGORIES.put("get_campaign", "campaign");
        TOOL_CATEGORIES.put("list_campaigns", "campaign");
        TOOL_CATEGORIES.put("update_campaign", "campaign");
        TOOL_CATEGORIES.put("delete_campaign", "campaign");
        TOOL_CATEGORIES.put("create_act", "campaign");
        TOOL_CATEGORIES.put("create_scene", "campaign");
        TOOL_CATEGORIES.put("create_journal_entry", "campaign");

        // Combat tools
        TOOL_CATEGORIES.put("start_combat", "combat");
        TOOL_CATEGORIES.put("end_combat", "combat");
        TOOL_CATEGORIES.put("add_combatant", "combat");
        TOOL_CATEGORIES.put("remove_combatant", "combat");
        TOOL_CATEGORIES.put("next_turn", "combat");
        TOOL_CATEGORIES.put("roll_initiative", "combat");

        // NPC tools
        TOOL_CATEGORIES.put("create_npc", "npc");
        TOOL_CATEGORIES.put("get_npc", "npc");
        TOOL_CATEGORIES.put("list_npcs", "npc");
        TOOL_CATEGORIES.put("update_npc", "npc");
        TOOL_CATEGORIES.put("delete_npc", "npc");

        // Buff tools
        TOOL_CATEGORIES.put("create_buff", "buff");
        TOOL_CATEGORIES.put("apply_buff", "buff");
        TOOL_CATEGORIES.put("remove_buff", "buff");
        TOOL_CATEGORIES.put("list_buffs", "buff");
        TOOL_CATEGORIES.put("get_buff", "buff");

        // Grid tools
        TOOL_CATEGORIES.put("create_grid", "grid");
        TOOL_CATEGORIES.put("place_entity", "grid");
        TOOL_CATEGORIES.put("move_entity", "grid");
        TOOL_CATEGORIES.put("remove_entity", "grid");

        // Dice tools
        TOOL_CATEGORIES.put("roll_dice", "dice");
        TOOL_CATEGORIES.put("roll_attack", "dice");
        TOOL_CATEGORIES.put("roll_damage", "dice");
        TOOL_CATEGORIES.put("roll_saving_throw", "dice");

        // Spell tools
        TOOL_CATEGORIES.put("cast_spell", "spell");
        TOOL_CATEGORIES.put("get_spell", "spell");
        TOOL_CATEGORIES.put("list_spells", "spell");

        // Search tools
        TOOL_CATEGORIES.put("search", "search");
        TOOL_CATEGORIES.put("search_characters", "search");
        TOOL_CATEGORIES.put("search_items", "search");

        // Map tools
        TOOL_CATEGORIES.put("save_map", "map");
        TOOL_CATEGORIES.put("load_map", "map");
        TOOL_CATEGORIES.put("delete_map", "map");

        // Game mechanics tools
        TOOL_CATEGORIES.put("create_race", "game_mechanics");
        TOOL_CATEGORIES.put("create_class", "game_mechanics");
        TOOL_CATEGORIES.put("create_feat", "game_mechanics");
        TOOL_CATEGORIES.put("create_spell", "game_mechanics");

        // Discovery tools
        TOOL_CATEGORIES.put("list_all_tools", "discovery");
        TOOL_CATEGORIES.put("list_tool_categories", "discovery");
        TOOL_CATEGORIES.put("list_tools_by_category", "discovery");
        TOOL_CATEGORIES.put("search_tools", "discovery");
        TOOL_CATEGORIES.put("get_tool_details", "discovery");

        // Undo tools
        TOOL_CATEGORIES.put("undo_action", "undo");
        TOOL_CATEGORIES.put("list_undo_history", "undo");
        TOOL_CATEGORIES.put("get_action_log", "undo");
    }

    /**
     * Log a tool action before execution
     */
    public ActionLogEntry logActionStart(String toolName, Map<String, Object> arguments) {
        ActionLogEntry entry = ActionLogEntry.builder()
                .id(actionIdGenerator.incrementAndGet())
                .toolName(toolName)
                .category(TOOL_CATEGORIES.getOrDefault(toolName, "unknown"))
                .arguments(new HashMap<>(arguments))
                .timestamp(Instant.now())
                .status(ActionStatus.STARTED)
                .build();

        addToLog(entry);
        log.debug("MCP Action Started: {} with args: {}", toolName, arguments);
        return entry;
    }

    /**
     * Update action log entry on success
     */
    public void logActionSuccess(long actionId, Object result, UndoInfo undoInfo) {
        findAction(actionId).ifPresent(entry -> {
            entry.setStatus(ActionStatus.SUCCESS);
            entry.setCompletedAt(Instant.now());
            entry.setUndoInfo(undoInfo);
            try {
                if (result != null) {
                    entry.setResultSummary(summarizeResult(result));
                }
            } catch (Exception e) {
                log.warn("Failed to summarize result for action {}", actionId, e);
            }
            log.info("MCP Action Success: {} (id={}) - {}", entry.getToolName(), actionId,
                    undoInfo != null ? "Undoable" : "Not undoable");
        });
    }

    /**
     * Update action log entry on failure
     */
    public void logActionFailure(long actionId, String errorMessage) {
        findAction(actionId).ifPresent(entry -> {
            entry.setStatus(ActionStatus.FAILED);
            entry.setCompletedAt(Instant.now());
            entry.setErrorMessage(errorMessage);
            log.warn("MCP Action Failed: {} (id={}) - {}", entry.getToolName(), actionId, errorMessage);
        });
    }

    /**
     * Get recent actions from the log
     */
    public List<ActionLogEntry> getRecentActions(int limit) {
        List<ActionLogEntry> result = new ArrayList<>();
        Iterator<ActionLogEntry> iter = actionLog.descendingIterator();
        while (iter.hasNext() && result.size() < limit) {
            result.add(iter.next());
        }
        return result;
    }

    /**
     * Get actions by category
     */
    public List<ActionLogEntry> getActionsByCategory(String category, int limit) {
        List<ActionLogEntry> result = new ArrayList<>();
        Iterator<ActionLogEntry> iter = actionLog.descendingIterator();
        while (iter.hasNext() && result.size() < limit) {
            ActionLogEntry entry = iter.next();
            if (category.equalsIgnoreCase(entry.getCategory())) {
                result.add(entry);
            }
        }
        return result;
    }

    /**
     * Get actions by tool name
     */
    public List<ActionLogEntry> getActionsByToolName(String toolName, int limit) {
        List<ActionLogEntry> result = new ArrayList<>();
        Iterator<ActionLogEntry> iter = actionLog.descendingIterator();
        while (iter.hasNext() && result.size() < limit) {
            ActionLogEntry entry = iter.next();
            if (toolName.equalsIgnoreCase(entry.getToolName())) {
                result.add(entry);
            }
        }
        return result;
    }

    /**
     * Get undoable actions only
     */
    public List<ActionLogEntry> getUndoableActions(int limit) {
        List<ActionLogEntry> result = new ArrayList<>();
        Iterator<ActionLogEntry> iter = actionLog.descendingIterator();
        while (iter.hasNext() && result.size() < limit) {
            ActionLogEntry entry = iter.next();
            if (entry.getStatus() == ActionStatus.SUCCESS &&
                entry.getUndoInfo() != null &&
                !entry.getUndoInfo().isUndone()) {
                result.add(entry);
            }
        }
        return result;
    }

    /**
     * Get a specific action by ID
     */
    public Optional<ActionLogEntry> getAction(long actionId) {
        return findAction(actionId);
    }

    /**
     * Mark an action as undone
     */
    public void markAsUndone(long actionId) {
        findAction(actionId).ifPresent(entry -> {
            if (entry.getUndoInfo() != null) {
                entry.getUndoInfo().setUndone(true);
                entry.getUndoInfo().setUndoneAt(Instant.now());
                log.info("MCP Action Undone: {} (id={})", entry.getToolName(), actionId);
            }
        });
    }

    /**
     * Get action statistics
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new LinkedHashMap<>();

        long totalActions = actionLog.size();
        long successfulActions = actionLog.stream().filter(a -> a.getStatus() == ActionStatus.SUCCESS).count();
        long failedActions = actionLog.stream().filter(a -> a.getStatus() == ActionStatus.FAILED).count();
        long undoableActions = actionLog.stream()
                .filter(a -> a.getUndoInfo() != null && !a.getUndoInfo().isUndone())
                .count();
        long undoneActions = actionLog.stream()
                .filter(a -> a.getUndoInfo() != null && a.getUndoInfo().isUndone())
                .count();

        stats.put("total_actions", totalActions);
        stats.put("successful_actions", successfulActions);
        stats.put("failed_actions", failedActions);
        stats.put("undoable_actions", undoableActions);
        stats.put("undone_actions", undoneActions);

        // Actions by category
        Map<String, Long> byCategory = new HashMap<>();
        for (ActionLogEntry entry : actionLog) {
            byCategory.merge(entry.getCategory(), 1L, Long::sum);
        }
        stats.put("actions_by_category", byCategory);

        return stats;
    }

    /**
     * Clear the action log (for testing or reset)
     */
    public void clearLog() {
        actionLog.clear();
        log.info("MCP Action Log cleared");
    }

    private void addToLog(ActionLogEntry entry) {
        actionLog.addLast(entry);
        // Trim if over size limit
        while (actionLog.size() > MAX_LOG_SIZE) {
            actionLog.pollFirst();
        }
    }

    private Optional<ActionLogEntry> findAction(long actionId) {
        return actionLog.stream()
                .filter(a -> a.getId() == actionId)
                .findFirst();
    }

    private String summarizeResult(Object result) {
        if (result == null) return null;

        try {
            String json = objectMapper.writeValueAsString(result);
            // Truncate long results
            if (json.length() > 500) {
                return json.substring(0, 497) + "...";
            }
            return json;
        } catch (Exception e) {
            return result.toString();
        }
    }

    /**
     * Action log entry
     */
    @Data
    @Builder
    public static class ActionLogEntry {
        private long id;
        private String toolName;
        private String category;
        private Map<String, Object> arguments;
        private Instant timestamp;
        private Instant completedAt;
        private ActionStatus status;
        private String resultSummary;
        private String errorMessage;
        private UndoInfo undoInfo;

        /**
         * Get duration in milliseconds (if completed)
         */
        public Long getDurationMs() {
            if (completedAt == null || timestamp == null) return null;
            return completedAt.toEpochMilli() - timestamp.toEpochMilli();
        }

        /**
         * Check if this action can be undone
         */
        public boolean isUndoable() {
            return undoInfo != null && !undoInfo.isUndone() && status == ActionStatus.SUCCESS;
        }
    }

    /**
     * Information needed to undo an action
     */
    @Data
    @Builder
    public static class UndoInfo {
        private UndoType undoType;
        private String entityType;
        private Long entityId;
        private Object previousState;
        private Map<String, Object> undoParameters;
        private boolean undone;
        private Instant undoneAt;
    }

    /**
     * Types of undo operations
     */
    public enum UndoType {
        DELETE,           // Undo create by deleting
        RESTORE,          // Undo delete by restoring
        REVERT,           // Undo update by reverting to previous state
        REMOVE_RELATION,  // Undo add by removing relation
        ADD_RELATION      // Undo remove by adding relation back
    }

    /**
     * Action status
     */
    public enum ActionStatus {
        STARTED,
        SUCCESS,
        FAILED
    }
}
