package ai.elthoria.controllers;

import ai.elthoria.mcp.*;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.mcp.*;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import ai.elthoria.application.port.McpToolCatalogPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * REST Controller for MCP Tool Testing.
 *
 * Provides endpoints for:
 * - Listing all available tools by category
 * - Getting tool details and schema
 * - Executing tools with provided arguments
 * - Viewing action log and undo operations
 */
@Slf4j
@RestController
@RequestMapping("/api/mcp")
@RequiredArgsConstructor
public class McpTestingController {

    private final ObjectMapper objectMapper;
    private final McpToolCatalogPort toolInjectionService;
    private final McpActionLogService actionLogService;
    private final McpUndoService undoService;

    // Repositories for entity lookup
    private final CharacterRepository characterRepository;
    private final NPCRepository npcRepository;
    private final ItemRepository itemRepository;
    private final SpellRepository spellRepository;
    private final FeatRepository featRepository;
    private final RaceRepository raceRepository;
    private final RPGClassRepository rpgClassRepository;
    private final BuffRepository buffRepository;

    // Individual tool providers
    private final CharacterMcpTools characterTools;
    private final BonusCalculationMcpTools bonusTools;
    private final CombatMcpTools combatTools;
    private final EquipmentMcpTools equipmentTools;
    private final SpellMcpTools spellTools;
    private final NpcMcpTools npcTools;
    private final DiceMcpTools diceTools;
    private final GridMcpTools gridTools;
    private final TableRollerMcpTools tableRollerTools;
    private final SearchMcpTools searchTools;
    private final MapMcpTools mapTools;
    private final BuffMcpTools buffTools;
    private final GameMechanicsMcpTools gameMechanicsTools;
    private final CombatActionMcpTools combatActionTools;
    private final ToolDiscoveryMcpTools toolDiscoveryTools;
    private final UndoMcpTools undoTools;
    private final SceneExperienceMcpTools sceneExperienceTools;

    /**
     * Get all available tools organized by category
     */
    @GetMapping("/tools")
    public ResponseEntity<Map<String, Object>> getAllTools() {
        Map<String, Object> result = new LinkedHashMap<>();

        Map<String, List<ToolSummary>> toolsByCategory = new LinkedHashMap<>();

        toolsByCategory.put("character", extractToolSummaries(characterTools.getToolSpecifications()));
        toolsByCategory.put("bonus", extractToolSummaries(bonusTools.getToolSpecifications()));
        toolsByCategory.put("combat", extractToolSummaries(combatTools.getToolSpecifications()));
        toolsByCategory.put("combat_action", extractToolSummaries(combatActionTools.getToolSpecifications()));
        toolsByCategory.put("equipment", extractToolSummaries(equipmentTools.getToolSpecifications()));
        toolsByCategory.put("spell", extractToolSummaries(spellTools.getToolSpecifications()));
        toolsByCategory.put("npc", extractToolSummaries(npcTools.getToolSpecifications()));
        toolsByCategory.put("dice", extractToolSummaries(diceTools.getToolSpecifications()));
        toolsByCategory.put("grid", extractToolSummaries(gridTools.getToolSpecifications()));
        toolsByCategory.put("table", extractToolSummaries(tableRollerTools.getToolSpecifications()));
        toolsByCategory.put("search", extractToolSummaries(searchTools.getToolSpecifications()));
        toolsByCategory.put("map", extractToolSummaries(mapTools.getToolSpecifications()));
        toolsByCategory.put("buff", extractToolSummaries(buffTools.getToolSpecifications()));
        toolsByCategory.put("game_mechanics", extractToolSummaries(gameMechanicsTools.getToolSpecifications()));
        toolsByCategory.put("discovery", extractToolSummaries(toolDiscoveryTools.getToolSpecifications()));
        toolsByCategory.put("undo", extractToolSummaries(undoTools.getToolSpecifications()));
        toolsByCategory.put("scene_experience", extractToolSummaries(sceneExperienceTools.getToolSpecifications()));

        int totalCount = toolsByCategory.values().stream()
                .mapToInt(List::size)
                .sum();

        result.put("categories", toolsByCategory);
        result.put("totalCount", totalCount);

        return ResponseEntity.ok(result);
    }

    /**
     * Get details for a specific tool including its full schema
     */
    @GetMapping("/tools/{toolName}")
    public ResponseEntity<?> getToolDetails(@PathVariable String toolName) {
        Optional<ToolDetail> toolDetail = findToolByName(toolName);

        if (toolDetail.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(toolDetail.get());
    }

    /**
     * Execute a tool with provided arguments
     */
    @PostMapping("/tools/{toolName}/execute")
    public ResponseEntity<Map<String, Object>> executeTool(
            @PathVariable String toolName,
            @RequestBody(required = false) Map<String, Object> args) {

        log.info("Executing MCP tool: {} with args: {}", toolName, args);

        try {
            Optional<McpServerFeatures.SyncToolSpecification> toolSpec = findToolSpecByName(toolName);

            if (toolSpec.isEmpty()) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("success", false);
                error.put("error", "Tool not found: " + toolName);
                return ResponseEntity.badRequest().body(error);
            }

            Map<String, Object> toolArgs = args != null ? args : new HashMap<>();

            // Execute the tool - call() returns a BiFunction which we need to apply()
            CallToolResult callResult = toolSpec.get().call().apply(null, toolArgs);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", !callResult.isError());
            result.put("toolName", toolName);

            // Extract content from result
            List<String> contents = new ArrayList<>();
            if (callResult.content() != null) {
                for (var content : callResult.content()) {
                    if (content instanceof TextContent textContent) {
                        contents.add(textContent.text());
                    }
                }
            }

            if (!contents.isEmpty()) {
                // Try to parse first content as JSON
                String firstContent = contents.get(0);
                try {
                    Object parsed = objectMapper.readValue(firstContent, Object.class);
                    result.put("result", parsed);
                } catch (Exception e) {
                    // Not JSON, return as string
                    result.put("result", firstContent);
                }
            }

            if (callResult.isError()) {
                result.put("error", contents.isEmpty() ? "Unknown error" : contents.get(0));
            }

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            log.error("Error executing tool {}: {}", toolName, e.getMessage(), e);
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.ok(error);
        }
    }

    /**
     * Get action log history
     */
    @GetMapping("/actions")
    public ResponseEntity<Map<String, Object>> getActionLog(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String toolName,
            @RequestParam(required = false) String status) {

        List<McpActionLogService.ActionLogEntry> actions;

        if (category != null && !category.isEmpty()) {
            actions = actionLogService.getActionsByCategory(category, limit);
        } else if (toolName != null && !toolName.isEmpty()) {
            actions = actionLogService.getActionsByToolName(toolName, limit);
        } else {
            actions = actionLogService.getRecentActions(limit);
        }

        // Filter by status if provided
        if (status != null && !status.isEmpty()) {
            McpActionLogService.ActionStatus statusEnum = McpActionLogService.ActionStatus.valueOf(status.toUpperCase());
            actions = actions.stream()
                    .filter(a -> a.getStatus() == statusEnum)
                    .collect(Collectors.toList());
        }

        List<Map<String, Object>> actionList = actions.stream()
                .map(this::formatActionEntry)
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", actionList.size());
        result.put("actions", actionList);

        return ResponseEntity.ok(result);
    }

    /**
     * Get undoable actions
     */
    @GetMapping("/actions/undoable")
    public ResponseEntity<Map<String, Object>> getUndoableActions(
            @RequestParam(defaultValue = "20") int limit) {

        List<McpActionLogService.ActionLogEntry> actions = actionLogService.getUndoableActions(limit);

        List<Map<String, Object>> actionList = actions.stream()
                .map(this::formatUndoableEntry)
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", actionList.size());
        result.put("undoableActions", actionList);

        return ResponseEntity.ok(result);
    }

    /**
     * Undo a specific action
     */
    @PostMapping("/actions/{actionId}/undo")
    public ResponseEntity<Map<String, Object>> undoAction(@PathVariable Long actionId) {
        try {
            McpUndoService.UndoResult undoResult = undoService.undoAction(actionId);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", undoResult.success());
            result.put("message", undoResult.message());
            if (undoResult.affectedEntityId() != null) {
                result.put("affectedEntityId", undoResult.affectedEntityId());
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.ok(error);
        }
    }

    /**
     * Undo the last action
     */
    @PostMapping("/actions/undo-last")
    public ResponseEntity<Map<String, Object>> undoLastAction() {
        try {
            McpUndoService.UndoResult undoResult = undoService.undoLastAction();

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", undoResult.success());
            result.put("message", undoResult.message());
            if (undoResult.affectedEntityId() != null) {
                result.put("affectedEntityId", undoResult.affectedEntityId());
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.ok(error);
        }
    }

    /**
     * Get action statistics
     */
    @GetMapping("/actions/stats")
    public ResponseEntity<Map<String, Object>> getActionStats() {
        return ResponseEntity.ok(actionLogService.getStatistics());
    }

    /**
     * Quick entity lookup by name - searches across all entity types
     * Returns id and name for use when filling in tool parameters
     */
    @GetMapping("/entities/lookup")
    public ResponseEntity<Map<String, Object>> lookupEntities(
            @RequestParam String query,
            @RequestParam(required = false) String entityType,
            @RequestParam(defaultValue = "10") int limit) {

        String lowerQuery = query.toLowerCase();
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> entities = new ArrayList<>();

        // Determine which types to search
        Set<String> typesToSearch = new HashSet<>();
        if (entityType == null || entityType.isEmpty() || entityType.equals("all")) {
            typesToSearch.addAll(List.of("character", "npc", "item", "spell", "feat", "race", "class", "buff"));
        } else {
            typesToSearch.add(entityType.toLowerCase());
        }

        // Search characters
        if (typesToSearch.contains("character")) {
            characterRepository.findAll().stream()
                    .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(c -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", c.getId());
                        entry.put("name", c.getName());
                        entry.put("type", "character");
                        entry.put("description", formatCharacterDescription(c));
                        entities.add(entry);
                    });
        }

        // Search NPCs
        if (typesToSearch.contains("npc")) {
            npcRepository.findAll().stream()
                    .filter(n -> n.getName() != null && n.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(n -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", n.getId());
                        entry.put("name", n.getName());
                        entry.put("type", "npc");
                        entry.put("description", "CR " + (n.getChallengeRating() != null ? n.getChallengeRating() : "?") +
                                (n.getCreatureType() != null ? " " + n.getCreatureType() : ""));
                        entities.add(entry);
                    });
        }

        // Search Items
        if (typesToSearch.contains("item")) {
            itemRepository.findAll().stream()
                    .filter(i -> i.getName() != null && i.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(i -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", i.getId());
                        entry.put("name", i.getName());
                        entry.put("type", "item");
                        entry.put("subtype", i.getClass().getSimpleName());
                        entry.put("description", i.getClass().getSimpleName() +
                                (i.getBonuses() != null && !i.getBonuses().isEmpty() ? " (magical)" : ""));
                        entities.add(entry);
                    });
        }

        // Search Spells
        if (typesToSearch.contains("spell")) {
            spellRepository.findAll().stream()
                    .filter(s -> s.getName() != null && s.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(s -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", s.getId());
                        entry.put("name", s.getName());
                        entry.put("type", "spell");
                        entry.put("description", "Level " + s.getLevel() +
                                (s.getSchool() != null ? " " + s.getSchool().name() : ""));
                        entities.add(entry);
                    });
        }

        // Search Feats
        if (typesToSearch.contains("feat")) {
            featRepository.findAll().stream()
                    .filter(f -> f.getName() != null && f.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(f -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", f.getId());
                        entry.put("name", f.getName());
                        entry.put("type", "feat");
                        entry.put("description", f.getType() != null ? f.getType().name() : "General");
                        entities.add(entry);
                    });
        }

        // Search Races
        if (typesToSearch.contains("race")) {
            raceRepository.findAll().stream()
                    .filter(r -> r.getName() != null && r.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(r -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", r.getId());
                        entry.put("name", r.getName());
                        entry.put("type", "race");
                        entry.put("description", "Speed " + r.getSpeed());
                        entities.add(entry);
                    });
        }

        // Search Classes
        if (typesToSearch.contains("class")) {
            rpgClassRepository.findAll().stream()
                    .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(c -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", c.getId());
                        entry.put("name", c.getName());
                        entry.put("type", "class");
                        entry.put("description", c.getHitDice() != null ?
                                "d" + c.getHitDice().getType().getSides() + " HD" : "");
                        entities.add(entry);
                    });
        }

        // Search Buffs
        if (typesToSearch.contains("buff")) {
            buffRepository.findAll().stream()
                    .filter(b -> b.getName() != null && b.getName().toLowerCase().contains(lowerQuery))
                    .limit(limit)
                    .forEach(b -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", b.getId());
                        entry.put("name", b.getName());
                        entry.put("type", "buff");
                        entry.put("description", b.getDuration() > 0 ? b.getDuration() + " rounds" : "");
                        entities.add(entry);
                    });
        }

        result.put("query", query);
        result.put("count", entities.size());
        result.put("entities", entities);

        return ResponseEntity.ok(result);
    }

    /**
     * Get all entities of a specific type for dropdown/autocomplete
     */
    @GetMapping("/entities/{entityType}")
    public ResponseEntity<Map<String, Object>> getAllEntitiesOfType(
            @PathVariable String entityType,
            @RequestParam(defaultValue = "100") int limit) {

        List<Map<String, Object>> entities = new ArrayList<>();

        switch (entityType.toLowerCase()) {
            case "character" -> characterRepository.findAll().stream()
                    .limit(limit)
                    .forEach(c -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", c.getId());
                        entry.put("name", c.getName());
                        entry.put("description", formatCharacterDescription(c));
                        entities.add(entry);
                    });
            case "npc" -> npcRepository.findAll().stream()
                    .limit(limit)
                    .forEach(n -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", n.getId());
                        entry.put("name", n.getName());
                        entry.put("description", "CR " + n.getChallengeRating());
                        entities.add(entry);
                    });
            case "item" -> itemRepository.findAll().stream()
                    .limit(limit)
                    .forEach(i -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", i.getId());
                        entry.put("name", i.getName());
                        entry.put("subtype", i.getClass().getSimpleName());
                        entities.add(entry);
                    });
            case "spell" -> spellRepository.findAll().stream()
                    .limit(limit)
                    .forEach(s -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", s.getId());
                        entry.put("name", s.getName());
                        entry.put("level", s.getLevel());
                        entities.add(entry);
                    });
            case "feat" -> featRepository.findAll().stream()
                    .limit(limit)
                    .forEach(f -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", f.getId());
                        entry.put("name", f.getName());
                        entry.put("type", f.getType() != null ? f.getType().name() : null);
                        entities.add(entry);
                    });
            case "race" -> raceRepository.findAll().stream()
                    .limit(limit)
                    .forEach(r -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", r.getId());
                        entry.put("name", r.getName());
                        entities.add(entry);
                    });
            case "class" -> rpgClassRepository.findAll().stream()
                    .limit(limit)
                    .forEach(c -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", c.getId());
                        entry.put("name", c.getName());
                        entities.add(entry);
                    });
            case "buff" -> buffRepository.findAll().stream()
                    .limit(limit)
                    .forEach(b -> {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("id", b.getId());
                        entry.put("name", b.getName());
                        entities.add(entry);
                    });
            default -> {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Unknown entity type: " + entityType,
                        "validTypes", List.of("character", "npc", "item", "spell", "feat", "race", "class", "buff")
                ));
            }
        }

        return ResponseEntity.ok(Map.of(
                "entityType", entityType,
                "count", entities.size(),
                "entities", entities
        ));
    }

    private String formatCharacterDescription(RPGCharacter c) {
        StringBuilder sb = new StringBuilder();
        if (c.getRace() != null) {
            sb.append(c.getRace().getName());
        }
        if (c.getCharacterClasses() != null && !c.getCharacterClasses().isEmpty()) {
            c.getCharacterClasses().forEach(cc -> {
                if (cc.getRpgClass() != null) {
                    if (sb.length() > 0) sb.append(" ");
                    sb.append(cc.getRpgClass().getName()).append(" ").append(cc.getLevel());
                }
            });
        }
        return sb.toString();
    }

    // Helper methods

    private List<ToolSummary> extractToolSummaries(List<McpServerFeatures.SyncToolSpecification> specs) {
        return specs.stream()
                .map(spec -> new ToolSummary(
                        spec.tool().name(),
                        spec.tool().description()
                ))
                .collect(Collectors.toList());
    }

    private Optional<ToolDetail> findToolByName(String toolName) {
        return getAllToolSpecs().stream()
                .filter(entry -> entry.spec.tool().name().equals(toolName))
                .findFirst()
                .map(entry -> new ToolDetail(
                        entry.spec.tool().name(),
                        entry.spec.tool().description(),
                        entry.category,
                        entry.spec.tool().inputSchema()
                ));
    }

    private Optional<McpServerFeatures.SyncToolSpecification> findToolSpecByName(String toolName) {
        return getAllToolSpecs().stream()
                .filter(entry -> entry.spec.tool().name().equals(toolName))
                .findFirst()
                .map(entry -> entry.spec);
    }

    private List<ToolEntry> getAllToolSpecs() {
        List<ToolEntry> allTools = new ArrayList<>();

        addToolsFromCategory(allTools, "character", characterTools.getToolSpecifications());
        addToolsFromCategory(allTools, "bonus", bonusTools.getToolSpecifications());
        addToolsFromCategory(allTools, "combat", combatTools.getToolSpecifications());
        addToolsFromCategory(allTools, "combat_action", combatActionTools.getToolSpecifications());
        addToolsFromCategory(allTools, "equipment", equipmentTools.getToolSpecifications());
        addToolsFromCategory(allTools, "spell", spellTools.getToolSpecifications());
        addToolsFromCategory(allTools, "npc", npcTools.getToolSpecifications());
        addToolsFromCategory(allTools, "dice", diceTools.getToolSpecifications());
        addToolsFromCategory(allTools, "grid", gridTools.getToolSpecifications());
        addToolsFromCategory(allTools, "table", tableRollerTools.getToolSpecifications());
        addToolsFromCategory(allTools, "search", searchTools.getToolSpecifications());
        addToolsFromCategory(allTools, "map", mapTools.getToolSpecifications());
        addToolsFromCategory(allTools, "buff", buffTools.getToolSpecifications());
        addToolsFromCategory(allTools, "game_mechanics", gameMechanicsTools.getToolSpecifications());
        addToolsFromCategory(allTools, "discovery", toolDiscoveryTools.getToolSpecifications());
        addToolsFromCategory(allTools, "undo", undoTools.getToolSpecifications());
        addToolsFromCategory(allTools, "scene_experience", sceneExperienceTools.getToolSpecifications());

        return allTools;
    }

    private void addToolsFromCategory(List<ToolEntry> allTools, String category,
                                       List<McpServerFeatures.SyncToolSpecification> specs) {
        for (McpServerFeatures.SyncToolSpecification spec : specs) {
            allTools.add(new ToolEntry(category, spec));
        }
    }

    private Map<String, Object> formatActionEntry(McpActionLogService.ActionLogEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("tool", entry.getToolName());
        map.put("category", entry.getCategory());
        map.put("status", entry.getStatus().name());
        map.put("timestamp", entry.getTimestamp().toString());
        if (entry.getDurationMs() != null) {
            map.put("durationMs", entry.getDurationMs());
        }
        map.put("undoable", entry.isUndoable());
        if (entry.getErrorMessage() != null) {
            map.put("error", entry.getErrorMessage());
        }
        map.put("arguments", entry.getArguments());
        return map;
    }

    private Map<String, Object> formatUndoableEntry(McpActionLogService.ActionLogEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("actionId", entry.getId());
        map.put("tool", entry.getToolName());
        map.put("category", entry.getCategory());
        map.put("timestamp", entry.getTimestamp().toString());
        if (entry.getUndoInfo() != null) {
            map.put("undoType", entry.getUndoInfo().getUndoType().name());
            if (entry.getUndoInfo().getEntityType() != null) {
                map.put("entityType", entry.getUndoInfo().getEntityType());
            }
            if (entry.getUndoInfo().getEntityId() != null) {
                map.put("entityId", entry.getUndoInfo().getEntityId());
            }
        }
        map.put("arguments", entry.getArguments());
        return map;
    }

    // Inner records
    private record ToolSummary(String name, String description) {}
    private record ToolDetail(String name, String description, String category, Object inputSchema) {}
    private record ToolEntry(String category, McpServerFeatures.SyncToolSpecification spec) {}
}
