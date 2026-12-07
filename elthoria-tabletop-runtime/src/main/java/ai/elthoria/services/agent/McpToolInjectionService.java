package ai.elthoria.services.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.JsonSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.mcp.*;
import ai.elthoria.mcp.UndoMcpTools;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for injecting MCP tool definitions into agent prompts.
 *
 * When an agent is started, this service provides tool documentation
 * that can be prepended to the prompt, enabling the agent to understand
 * and use the available Campaign Builder tools.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpToolInjectionService {

    private final ObjectMapper objectMapper;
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
    private final JournalMcpTools journalTools;
    private final WorldSimMcpTools worldSimTools;
    private final WorldNarrativeMcpTools worldNarrativeTools;
    private final LorebookMcpTools lorebookTools;
    private final NpcAgentMcpTools npcAgentTools;
    private final ContentWorkbenchMcpTools contentWorkbenchTools;

    // Category metadata
    private static final Map<String, CategoryInfo> CATEGORIES = new LinkedHashMap<>();
    static {
        CATEGORIES.put("character", new CategoryInfo("Character Management",
            "Create, update, delete, and query player characters"));
        CATEGORIES.put("bonus", new CategoryInfo("Bonus Calculations",
            "Compute attack bonuses, saving throws, skill bonuses, AC, and other derived stats"));
        CATEGORIES.put("combat", new CategoryInfo("Combat & Initiative",
            "Manage combat encounters, initiative order, and turn tracking"));
        CATEGORIES.put("combat_action", new CategoryInfo("Combat Actions",
            "Roll attacks with weapons, cast spells, use class resources like ki or rage"));
        CATEGORIES.put("equipment", new CategoryInfo("Equipment & Inventory",
            "Manage items, weapons, armor, accessories, and character inventories"));
        CATEGORIES.put("spell", new CategoryInfo("Spells",
            "Look up spells, spell lists, and spell details"));
        CATEGORIES.put("npc", new CategoryInfo("NPCs & Encounters",
            "Create and manage NPCs, monsters, and encounter groups"));
        CATEGORIES.put("dice", new CategoryInfo("Dice Rolling",
            "Roll dice with various modifiers, advantage/disadvantage"));
        CATEGORIES.put("grid", new CategoryInfo("Grid & Maps",
            "Manage tactical grids, place entities, and handle map operations"));
        CATEGORIES.put("table", new CategoryInfo("Random Tables",
            "Roll on random tables for adjectives, events, treasures, etc."));
        CATEGORIES.put("search", new CategoryInfo("Search",
            "Global and entity-specific search across the campaign"));
        CATEGORIES.put("map", new CategoryInfo("Saved Maps",
            "Manage saved map configurations and ANTLR content"));
        CATEGORIES.put("buff", new CategoryInfo("Buff Management",
            "Create, apply, and manage character buffs and their effects"));
        CATEGORIES.put("game_mechanics", new CategoryInfo("Game Mechanics Data",
            "Manage races, classes, feats, and spells database"));
        CATEGORIES.put("discovery", new CategoryInfo("Tool Discovery",
            "List and search available tools"));
        CATEGORIES.put("undo", new CategoryInfo("Undo & Action History",
            "View action log, undo recent actions, and track changes"));
        CATEGORIES.put("journal", new CategoryInfo("Journal & Campaign Notes",
            "Create, update, search, and manage journal entries, session notes, quest logs, and character/NPC backgrounds"));
        CATEGORIES.put("worldsim", new CategoryInfo("World Simulation",
            "Read and shape the living world: overview, NPC context, rumors, predicaments, oracle, "
                + "advance weeks, build entities (factions, regions, people), and ingest pasted lore"));
        CATEGORIES.put("world_narrative", new CategoryInfo("World Story Candidates",
            "Read deterministic possible events, quests, story threads, and bounded secondary-LLM realization envelopes"));
        CATEGORIES.put("lorebook", new CategoryInfo("Lorebooks",
            "Create and manage keyword-triggered lore entries injected into the GM context"));
        CATEGORIES.put("content", new CategoryInfo("Content Workbench",
            "Inspect source PDFs, pin parsing profiles, review evidence and publish library revisions"));
    }

    private Map<String, List<ToolInfo>> toolsByCategory;
    private String cachedFullDocumentation;
    private String cachedSummaryDocumentation;

    @PostConstruct
    public void initialize() {
        buildToolCache();
        log.info("MCP Tool Injection Service initialized with {} tools across {} categories",
                getTotalToolCount(), toolsByCategory.size());
    }

    /**
     * Build the tool cache from all registered tool providers
     */
    private void buildToolCache() {
        toolsByCategory = new LinkedHashMap<>();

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
        toolsByCategory.put("discovery", extractToolInfos(toolDiscoveryTools.getToolSpecifications()));
        toolsByCategory.put("undo", extractToolInfos(undoTools.getToolSpecifications()));
        toolsByCategory.put("journal", extractToolInfos(journalTools.getToolSpecifications()));
        List<McpServerFeatures.SyncToolSpecification> worldSimSpecs =
                new ArrayList<>(worldSimTools.getToolSpecifications());
        worldSimSpecs.addAll(npcAgentTools.getToolSpecifications());
        toolsByCategory.put("worldsim", extractToolInfos(worldSimSpecs));
        toolsByCategory.put("world_narrative", extractToolInfos(worldNarrativeTools.getToolSpecifications()));
        toolsByCategory.put("lorebook", extractToolInfos(lorebookTools.getToolSpecifications()));
        toolsByCategory.put("content", extractToolInfos(contentWorkbenchTools.getToolSpecifications()));

        // Pre-generate documentation
        cachedFullDocumentation = generateFullDocumentation();
        cachedSummaryDocumentation = generateSummaryDocumentation();
    }

    private List<ToolInfo> extractToolInfos(List<McpServerFeatures.SyncToolSpecification> specs) {
        return specs.stream()
                .map(spec -> {
                    Tool tool = spec.tool();
                    return new ToolInfo(tool.name(), tool.description(), tool.inputSchema());
                })
                .collect(Collectors.toList());
    }

    /**
     * Get the total number of registered tools
     */
    public int getTotalToolCount() {
        return toolsByCategory.values().stream()
                .mapToInt(List::size)
                .sum();
    }

    /**
     * Get tool documentation for injection into agent prompts.
     *
     * @param mode The injection mode: "full", "summary", "categories", or specific category names
     * @return Formatted tool documentation string
     */
    public String getToolDocumentation(String mode) {
        if (mode == null || mode.isEmpty() || "full".equalsIgnoreCase(mode)) {
            return cachedFullDocumentation;
        } else if ("summary".equalsIgnoreCase(mode)) {
            return cachedSummaryDocumentation;
        } else if ("categories".equalsIgnoreCase(mode)) {
            return generateCategoriesOnly();
        } else {
            // Treat as comma-separated list of category names
            return generateDocumentationForCategories(Arrays.asList(mode.split(",")));
        }
    }

    /**
     * Get tool documentation for specific categories
     */
    public String getToolDocumentationForCategories(List<String> categories) {
        return generateDocumentationForCategories(categories);
    }

    /**
     * Generate the injection prefix with tool documentation
     */
    public String generateInjectionPrefix(String mode) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n\n");
        sb.append("=".repeat(80)).append("\n");
        sb.append("CAMPAIGN BUILDER MCP TOOLS\n");
        sb.append("=".repeat(80)).append("\n\n");
        sb.append("The following tools are available for interacting with Campaign Builder.\n");
        sb.append("Use these tools to manage characters, combat, spells, items, and more.\n\n");
        sb.append(getToolDocumentation(mode));
        sb.append("\n");
        sb.append("=".repeat(80)).append("\n\n");
        return sb.toString();
    }

    /**
     * Generate full documentation with all tools and their schemas
     */
    private String generateFullDocumentation() {
        StringBuilder sb = new StringBuilder();

        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
            String category = entry.getKey();
            List<ToolInfo> tools = entry.getValue();
            CategoryInfo categoryInfo = CATEGORIES.getOrDefault(category,
                    new CategoryInfo(category, ""));

            sb.append("## ").append(categoryInfo.displayName).append("\n");
            sb.append(categoryInfo.description).append("\n\n");

            for (ToolInfo tool : tools) {
                sb.append("### ").append(tool.name).append("\n");
                sb.append(tool.description != null ? tool.description : "No description").append("\n\n");

                if (tool.schema != null) {
                    sb.append("**Parameters:**\n");
                    sb.append("```json\n");
                    try {
                        String schemaJson = objectMapper.writerWithDefaultPrettyPrinter()
                                .writeValueAsString(tool.schema);
                        sb.append(schemaJson);
                    } catch (Exception e) {
                        sb.append(tool.schema.toString());
                    }
                    sb.append("\n```\n\n");
                }
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Generate summary documentation with just tool names and descriptions
     */
    private String generateSummaryDocumentation() {
        StringBuilder sb = new StringBuilder();

        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
            String category = entry.getKey();
            List<ToolInfo> tools = entry.getValue();
            CategoryInfo categoryInfo = CATEGORIES.getOrDefault(category,
                    new CategoryInfo(category, ""));

            sb.append("## ").append(categoryInfo.displayName);
            sb.append(" (").append(tools.size()).append(" tools)\n");
            sb.append(categoryInfo.description).append("\n\n");

            for (ToolInfo tool : tools) {
                sb.append("- **").append(tool.name).append("**: ");
                sb.append(tool.description != null ? tool.description : "No description");
                sb.append("\n");
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Generate categories-only documentation
     */
    private String generateCategoriesOnly() {
        StringBuilder sb = new StringBuilder();
        sb.append("Available tool categories:\n\n");

        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
            String category = entry.getKey();
            List<ToolInfo> tools = entry.getValue();
            CategoryInfo categoryInfo = CATEGORIES.getOrDefault(category,
                    new CategoryInfo(category, ""));

            sb.append("- **").append(category).append("** (").append(categoryInfo.displayName).append("): ");
            sb.append(tools.size()).append(" tools - ").append(categoryInfo.description).append("\n");
        }

        sb.append("\nUse `list_tools_by_category` or `search_tools` to explore specific tools.\n");

        return sb.toString();
    }

    /**
     * Generate documentation for specific categories
     */
    private String generateDocumentationForCategories(List<String> categoryNames) {
        StringBuilder sb = new StringBuilder();

        for (String categoryName : categoryNames) {
            String normalized = categoryName.trim().toLowerCase();
            List<ToolInfo> tools = toolsByCategory.get(normalized);

            if (tools == null) {
                sb.append("Unknown category: ").append(categoryName).append("\n");
                continue;
            }

            CategoryInfo categoryInfo = CATEGORIES.getOrDefault(normalized,
                    new CategoryInfo(normalized, ""));

            sb.append("## ").append(categoryInfo.displayName).append("\n");
            sb.append(categoryInfo.description).append("\n\n");

            for (ToolInfo tool : tools) {
                sb.append("### ").append(tool.name).append("\n");
                sb.append(tool.description != null ? tool.description : "No description").append("\n\n");

                if (tool.schema != null) {
                    sb.append("**Parameters:**\n");
                    sb.append("```json\n");
                    try {
                        String schemaJson = objectMapper.writerWithDefaultPrettyPrinter()
                                .writeValueAsString(tool.schema);
                        sb.append(schemaJson);
                    } catch (Exception e) {
                        sb.append(tool.schema.toString());
                    }
                    sb.append("\n```\n\n");
                }
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Get all available category names
     */
    public Set<String> getAvailableCategories() {
        return toolsByCategory.keySet();
    }

    /**
     * Get tool count by category
     */
    public Map<String, Integer> getToolCountByCategory() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<String, List<ToolInfo>> entry : toolsByCategory.entrySet()) {
            counts.put(entry.getKey(), entry.getValue().size());
        }
        return counts;
    }

    /**
     * Search for tools matching a query
     */
    public List<ToolInfo> searchTools(String query) {
        String lowerQuery = query.toLowerCase();
        List<ToolInfo> matches = new ArrayList<>();

        for (List<ToolInfo> tools : toolsByCategory.values()) {
            for (ToolInfo tool : tools) {
                if (tool.name.toLowerCase().contains(lowerQuery) ||
                    (tool.description != null && tool.description.toLowerCase().contains(lowerQuery))) {
                    matches.add(tool);
                }
            }
        }

        return matches;
    }

    /**
     * Get a specific tool by name
     */
    public Optional<ToolInfo> getToolByName(String name) {
        for (List<ToolInfo> tools : toolsByCategory.values()) {
            for (ToolInfo tool : tools) {
                if (tool.name.equals(name)) {
                    return Optional.of(tool);
                }
            }
        }
        return Optional.empty();
    }

    // Inner classes
    private record CategoryInfo(String displayName, String description) {}

    public record ToolInfo(String name, String description, JsonSchema schema) {}
}
