package ai.elthoria.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.JsonSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Lazy;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Tools for Tool Discovery and Documentation.
 *
 * Provides tools for:
 * - Listing all available tools
 * - Searching tools by name or description
 * - Getting detailed tool documentation
 * - Listing tools by category/domain
 */
@Component
public class ToolDiscoveryMcpTools {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CharacterMcpTools characterTools;

    @Autowired
    private BonusCalculationMcpTools bonusTools;

    @Autowired
    private CombatMcpTools combatTools;

    @Autowired
    private EquipmentMcpTools equipmentTools;

    @Autowired
    private SpellMcpTools spellTools;

    @Autowired
    private NpcMcpTools npcTools;

    @Autowired
    private DiceMcpTools diceTools;

    @Autowired
    private GridMcpTools gridTools;

    @Autowired
    private TableRollerMcpTools tableRollerTools;

    @Autowired
    private SearchMcpTools searchTools;

    @Autowired
    private MapMcpTools mapTools;

    @Autowired
    private BuffMcpTools buffTools;

    @Autowired
    private GameMechanicsMcpTools gameMechanicsTools;

    @Autowired
    private CombatActionMcpTools combatActionTools;

    @Autowired
    private KompileRagMcpTools kompileRagTools;

    @Autowired
    private ContentWorkbenchMcpTools contentWorkbenchTools;

    @Autowired
    private ObsidianMcpTools obsidianTools;

    @Autowired(required = false)
    @Lazy
    private McpToolRegistry liveToolRegistry;

    // Tool category definitions
    private static final Map<String, String> CATEGORY_DESCRIPTIONS = new LinkedHashMap<>();
    static {
        CATEGORY_DESCRIPTIONS.put("character", "Character management - create, update, delete, and query characters");
        CATEGORY_DESCRIPTIONS.put("bonus", "Bonus calculations - compute attack bonuses, saving throws, skill bonuses, etc.");
        CATEGORY_DESCRIPTIONS.put("combat", "Combat and initiative - manage combat encounters and initiative order");
        CATEGORY_DESCRIPTIONS.put("combat_action", "Combat actions - roll attacks, cast spells, use resources");
        CATEGORY_DESCRIPTIONS.put("equipment", "Equipment and inventory - manage items, weapons, armor, accessories");
        CATEGORY_DESCRIPTIONS.put("spell", "Spells - spell lookup and management");
        CATEGORY_DESCRIPTIONS.put("npc", "NPCs and encounters - create and manage NPCs and encounters");
        CATEGORY_DESCRIPTIONS.put("dice", "Dice rolling - roll dice with various modifiers");
        CATEGORY_DESCRIPTIONS.put("grid", "Grid/Map operations - manage tactical grids and maps");
        CATEGORY_DESCRIPTIONS.put("table", "Table rolling - roll on random tables for adjectives, events, etc.");
        CATEGORY_DESCRIPTIONS.put("search", "Search - global and entity-specific search");
        CATEGORY_DESCRIPTIONS.put("map", "Saved maps - manage saved map configurations");
        CATEGORY_DESCRIPTIONS.put("buff", "Buffs - manage character buffs and their effects");
        CATEGORY_DESCRIPTIONS.put("game_mechanics", "Game mechanics - races, classes, feats, spells data management");
        CATEGORY_DESCRIPTIONS.put("discovery", "Tool discovery - list and search available tools");
        CATEGORY_DESCRIPTIONS.put("rag", "RAG Knowledge Base - search indexed RPG rulebooks, bestiaries, and campaign documents via Kompile");
        CATEGORY_DESCRIPTIONS.put("content", "Content workbench - inspect PDFs, pin parsing models, review evidence and publish safe library content");
        CATEGORY_DESCRIPTIONS.put("obsidian", "Obsidian vault import - inspect vaults and import Fantasy Statblocks and Markdown pipe roll tables");
        CATEGORY_DESCRIPTIONS.put("additional", "Other live registered capabilities, including world simulation, scenes and persisted hex boards");
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listAllToolsTool(),
                listToolCategoriesTool(),
                listToolsByCategoryTool(),
                searchToolsTool(),
                getToolDetailsTool()
        );
    }

    /**
     * Get all tools organized by category
     */
    private Map<String, List<ToolInfo>> getAllToolsByCategory() {
        Map<String, List<ToolInfo>> toolsByCategory = new LinkedHashMap<>();

        toolsByCategory.put("character", extractToolInfos(characterTools.getToolSpecifications()));
        toolsByCategory.put("bonus", extractToolInfos(bonusTools.getToolSpecifications()));
        toolsByCategory.put("combat", extractToolInfos(combatTools.getToolSpecifications()));
        toolsByCategory.put("combat_action", extractToolInfos(combatActionTools.getToolSpecifications()));
        toolsByCategory.put("equipment", extractToolInfos(equipmentTools.getToolSpecifications()));
        toolsByCategory.put("spell", extractToolInfos(spellTools.getToolSpecifications()));
        toolsByCategory.put("npc", extractToolInfos(npcTools.getToolSpecifications()));
        toolsByCategory.put("dice", extractToolInfos(diceTools.getToolSpecifications()));
        toolsByCategory.put("grid", extractToolInfos(gridTools.getToolSpecifications()));
        toolsByCategory.put("table", extractToolInfos(tableRollerTools.getToolSpecifications()));
        toolsByCategory.put("search", extractToolInfos(searchTools.getToolSpecifications()));
        toolsByCategory.put("map", extractToolInfos(mapTools.getToolSpecifications()));
        toolsByCategory.put("buff", extractToolInfos(buffTools.getToolSpecifications()));
        toolsByCategory.put("game_mechanics", extractToolInfos(gameMechanicsTools.getToolSpecifications()));
        toolsByCategory.put("discovery", extractToolInfos(getToolSpecifications()));
        toolsByCategory.put("rag", extractToolInfos(kompileRagTools.getToolSpecifications()));
        toolsByCategory.put("content", extractToolInfos(contentWorkbenchTools.getToolSpecifications()));
        toolsByCategory.put("obsidian", extractToolInfos(obsidianTools.getToolSpecifications()));
        if (liveToolRegistry != null) {
            includeRegisteredTools(toolsByCategory, liveToolRegistry.aggregateSpecifications());
        }

        return toolsByCategory;
    }

    /** Keep legacy categories while making discovery complete for new provider contributions. */
    static void includeRegisteredTools(Map<String, List<ToolInfo>> categories,
            List<McpServerFeatures.SyncToolSpecification> registered) {
        Set<String> known = categories.values().stream().flatMap(List::stream)
                .map(ToolInfo::name).collect(Collectors.toSet());
        List<ToolInfo> additional = new ArrayList<>();
        for (McpServerFeatures.SyncToolSpecification spec : registered) {
            Tool tool = spec.tool();
            if (known.add(tool.name())) {
                additional.add(new ToolInfo(tool.name(), tool.description(), tool.inputSchema()));
            }
        }
        if (!additional.isEmpty()) categories.put("additional", additional);
    }

    /**
     * Extract tool info from specifications
     */
    private List<ToolInfo> extractToolInfos(List<McpServerFeatures.SyncToolSpecification> specs) {
        return specs.stream()
                .map(spec -> {
                    Tool tool = spec.tool();
                    return new ToolInfo(tool.name(), tool.description(), tool.inputSchema());
                })
                .collect(Collectors.toList());
    }

    /**
     * Get all tools as a flat list
     */
    private List<ToolInfo> getAllToolsFlat() {
        return getAllToolsByCategory().values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    private McpServerFeatures.SyncToolSpecification listAllToolsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "include_schema": {
                        "type": "boolean",
                        "description": "Include JSON schema for each tool (default false)",
                        "default": false
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_all_tools",
                "List all available MCP tools with their names and descriptions, organized by category",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        boolean includeSchema = McpToolRegistry.getBoolean(args, "include_schema", false);

                        Map<String, List<ToolInfo>> toolsByCategory = getAllToolsByCategory();

                        Map<String, Object> result = new LinkedHashMap<>();
                        int totalCount = 0;

                        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
                            String category = entry.getKey();
                            List<ToolInfo> tools = entry.getValue();
                            totalCount += tools.size();

                            List<Map<String, Object>> toolList = new ArrayList<>();
                            for (ToolInfo ti : tools) {
                                Map<String, Object> toolMap = new LinkedHashMap<>();
                                toolMap.put("name", ti.name);
                                toolMap.put("description", ti.description);
                                if (includeSchema) {
                                    toolMap.put("schema", ti.inputSchema);
                                }
                                toolList.add(toolMap);
                            }

                            Map<String, Object> categoryInfo = new LinkedHashMap<>();
                            categoryInfo.put("description", CATEGORY_DESCRIPTIONS.getOrDefault(category, category));
                            categoryInfo.put("tool_count", tools.size());
                            categoryInfo.put("tools", toolList);

                            result.put(category, categoryInfo);
                        }

                        result.put("total_tool_count", totalCount);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listToolCategoriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_tool_categories",
                "List all tool categories with descriptions and tool counts",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Map<String, List<ToolInfo>> toolsByCategory = getAllToolsByCategory();

                        List<Map<String, Object>> categories = new ArrayList<>();
                        int totalTools = 0;

                        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
                            String category = entry.getKey();
                            int count = entry.getValue().size();
                            totalTools += count;

                            Map<String, Object> categoryInfo = new LinkedHashMap<>();
                            categoryInfo.put("name", category);
                            categoryInfo.put("description", CATEGORY_DESCRIPTIONS.getOrDefault(category, category));
                            categoryInfo.put("tool_count", count);
                            categories.add(categoryInfo);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("categories", categories);
                        result.put("total_categories", categories.size());
                        result.put("total_tools", totalTools);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listToolsByCategoryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "category": {
                        "type": "string",
                        "description": "Category name (e.g., 'character', 'combat', 'spell')"
                    },
                    "include_schema": {
                        "type": "boolean",
                        "description": "Include JSON schema for each tool",
                        "default": false
                    }
                },
                "required": ["category"]
            }
            """;

        Tool tool = new Tool(
                "list_tools_by_category",
                "List all tools in a specific category",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String category = McpToolRegistry.getRequiredString(args, "category").toLowerCase();
                        boolean includeSchema = McpToolRegistry.getBoolean(args, "include_schema", false);

                        Map<String, List<ToolInfo>> toolsByCategory = getAllToolsByCategory();

                        if (!toolsByCategory.containsKey(category)) {
                            return McpToolRegistry.errorResult("Unknown category: " + category +
                                    ". Available categories: " + String.join(", ", toolsByCategory.keySet()));
                        }

                        List<ToolInfo> tools = toolsByCategory.get(category);

                        List<Map<String, Object>> toolList = new ArrayList<>();
                        for (ToolInfo ti : tools) {
                            Map<String, Object> toolMap = new LinkedHashMap<>();
                            toolMap.put("name", ti.name);
                            toolMap.put("description", ti.description);
                            if (includeSchema) {
                                toolMap.put("schema", ti.inputSchema);
                            }
                            toolList.add(toolMap);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("category", category);
                        result.put("category_description", CATEGORY_DESCRIPTIONS.getOrDefault(category, category));
                        result.put("tool_count", tools.size());
                        result.put("tools", toolList);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchToolsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search query to match against tool names and descriptions"
                    },
                    "include_schema": {
                        "type": "boolean",
                        "description": "Include JSON schema for matching tools",
                        "default": false
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool(
                "search_tools",
                "Search for tools by name or description",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getRequiredString(args, "query").toLowerCase();
                        boolean includeSchema = McpToolRegistry.getBoolean(args, "include_schema", false);

                        Map<String, List<ToolInfo>> toolsByCategory = getAllToolsByCategory();

                        List<Map<String, Object>> matches = new ArrayList<>();

                        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
                            String category = entry.getKey();
                            for (ToolInfo ti : entry.getValue()) {
                                boolean nameMatch = ti.name.toLowerCase().contains(query);
                                boolean descMatch = ti.description != null &&
                                        ti.description.toLowerCase().contains(query);

                                if (nameMatch || descMatch) {
                                    Map<String, Object> match = new LinkedHashMap<>();
                                    match.put("name", ti.name);
                                    match.put("description", ti.description);
                                    match.put("category", category);
                                    match.put("match_type", nameMatch ? "name" : "description");
                                    if (includeSchema) {
                                        match.put("schema", ti.inputSchema);
                                    }
                                    matches.add(match);
                                }
                            }
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("query", query);
                        result.put("match_count", matches.size());
                        result.put("matches", matches);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getToolDetailsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "tool_name": {
                        "type": "string",
                        "description": "Exact name of the tool to get details for"
                    }
                },
                "required": ["tool_name"]
            }
            """;

        Tool tool = new Tool(
                "get_tool_details",
                "Get detailed information about a specific tool including its full JSON schema",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String toolName = McpToolRegistry.getRequiredString(args, "tool_name");

                        Map<String, List<ToolInfo>> toolsByCategory = getAllToolsByCategory();

                        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
                            String category = entry.getKey();
                            for (ToolInfo ti : entry.getValue()) {
                                if (ti.name.equals(toolName)) {
                                    Map<String, Object> result = new LinkedHashMap<>();
                                    result.put("name", ti.name);
                                    result.put("description", ti.description);
                                    result.put("category", category);
                                    result.put("category_description",
                                            CATEGORY_DESCRIPTIONS.getOrDefault(category, category));
                                    result.put("input_schema", ti.inputSchema);

                                    return McpToolRegistry.successResult(result, objectMapper);
                                }
                            }
                        }

                        // Tool not found - suggest similar tools
                        List<String> allToolNames = getAllToolsFlat().stream()
                                .map(ti -> ti.name)
                                .collect(Collectors.toList());

                        List<String> suggestions = allToolNames.stream()
                                .filter(name -> name.contains(toolName) || toolName.contains(name) ||
                                        levenshteinDistance(name, toolName) < 5)
                                .limit(5)
                                .collect(Collectors.toList());

                        String errorMsg = "Tool not found: " + toolName;
                        if (!suggestions.isEmpty()) {
                            errorMsg += ". Did you mean: " + String.join(", ", suggestions) + "?";
                        }

                        return McpToolRegistry.errorResult(errorMsg);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    /**
     * Simple Levenshtein distance for fuzzy matching
     */
    private int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            for (int j = 0; j <= s2.length(); j++) {
                if (i == 0) {
                    dp[i][j] = j;
                } else if (j == 0) {
                    dp[i][j] = i;
                } else {
                    int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                    dp[i][j] = Math.min(
                            Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                            dp[i - 1][j - 1] + cost
                    );
                }
            }
        }

        return dp[s1.length()][s2.length()];
    }

    /**
     * Simple record to hold tool information
     */
    record ToolInfo(String name, String description, JsonSchema inputSchema) {}
}
