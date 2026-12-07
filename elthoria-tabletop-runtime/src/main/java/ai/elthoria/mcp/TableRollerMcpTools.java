package ai.elthoria.mcp;

import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerEntry;
import ai.elthoria.roller.TableRollerRepository;
import ai.elthoria.roller.TableRollerService;
import ai.elthoria.services.TableLookupService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for Table Rolling and Adjective Lookups.
 *
 * Provides high-level abstractions for:
 * - Rolling on custom weighted tables
 * - Creating/managing custom tables
 * - Looking up adjectives and descriptors from neutral defaults or caller-imported tables
 * - Generating random character traits, location descriptors, etc.
 */
@Component
public class TableRollerMcpTools {

    @Autowired
    private TableRollerService tableRollerService;

    @Autowired
    private TableRollerRepository tableRollerRepository;

    @Autowired
    private TableLookupService tableLookupService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * All available descriptor/adjective table types from neutral defaults or caller-imported tables
     */
    private static final Map<String, String> ADJECTIVE_TABLES = Map.ofEntries(
            // Character-related
            Map.entry("CHARACTER_APPEARANCE", "Physical appearance descriptors"),
            Map.entry("CHARACTER_PERSONALITY", "Personality traits"),
            Map.entry("CHARACTER_BACKGROUND", "Background elements"),
            Map.entry("CHARACTER_MOTIVATIONS", "Goals and motivations"),
            Map.entry("CHARACTER_TRAITS_FLAWS", "Character flaws and quirks"),
            Map.entry("CHARACTER_IDENTITY", "Identity and roles"),
            Map.entry("CHARACTER_SKILLS", "Notable skills and abilities"),
            Map.entry("CHARACTER_CONVERSATIONS", "Conversation topics or styles"),
            Map.entry("CHARACTER_DESCRIPTORS", "General character descriptors"),
            Map.entry("CHARACTER_ACTIONS_COMBAT", "Combat behavior descriptors"),
            Map.entry("CHARACTER_ACTIONS_GENERAL", "General action descriptors"),

            // Location-related
            Map.entry("TERRAIN_DESCRIPTORS", "Outdoor terrain features"),
            Map.entry("FOREST_DESCRIPTORS", "Forest environment details"),
            Map.entry("CAVERN_DESCRIPTORS", "Underground cave features"),
            Map.entry("DUNGEON_DESCRIPTORS", "Dungeon environment details"),
            Map.entry("CITY_DESCRIPTORS", "Urban location features"),
            Map.entry("DOMICILE_DESCRIPTORS", "Interior/home details"),
            Map.entry("CIVILIZATION_DESCRIPTORS", "Society and culture details"),
            Map.entry("LOCATIONS", "General location types"),

            // Creature/Entity-related
            Map.entry("CREATURE_DESCRIPTORS", "Monster/creature traits"),
            Map.entry("UNDEAD_DESCRIPTORS", "Undead creature traits"),
            Map.entry("MUTATION_DESCRIPTORS", "Mutation/deformity traits"),

            // Object-related
            Map.entry("MAGIC_ITEM_DESCRIPTORS", "Magic item properties"),
            Map.entry("OBJECTS", "General object types"),

            // Sensory
            Map.entry("SMELLS", "Smell/scent descriptors"),
            Map.entry("SOUNDS", "Sound/noise descriptors"),
            Map.entry("DESCRIPTIONS", "General sensory descriptions"),
            Map.entry("DESCRIPTIONS_2", "Additional sensory descriptions"),

            // Story/Plot-related
            Map.entry("PLOT_TWISTS", "Unexpected plot developments"),
            Map.entry("CRYPTIC_MESSAGE", "Mysterious messages or clues"),
            Map.entry("VISIONS_DREAMS", "Vision or dream content"),
            Map.entry("LEGENDS", "Legendary tales or rumors"),

            // Misc
            Map.entry("ARMY_DESCRIPTORS", "Military force descriptors"),
            Map.entry("NOBLE_HOUSE", "Noble family traits"),
            Map.entry("GODS", "Deity descriptors"),
            Map.entry("POWERS", "Supernatural power types"),
            Map.entry("CURSES", "Curse effects"),
            Map.entry("SPELL_EFFECTS", "Magical effect descriptors"),
            Map.entry("DUNGEON_TRAPS", "Trap types"),
            Map.entry("SCAVENGING_RESULTS", "Scavenging finds"),
            Map.entry("STARSHIP_DESCRIPTORS", "Sci-fi ship traits"),
            Map.entry("NAMES", "Random names"),

            // Core neutral defaults
            Map.entry("ACTION", "Action verbs"),
            Map.entry("ACTION_2", "Extended action verbs"),
            Map.entry("SUBJECT", "Subject/topic words"),
            Map.entry("MEANING", "Event meaning words"),
            Map.entry("EVENT_FOCUS", "Event focus types"),
            Map.entry("RANDOM_EVENT", "Random event types"),
            Map.entry("SCENE_ALTERATION", "Scene alteration types")
    );

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // High-level adjective/descriptor tools
                rollAdjectiveTool(),
                bulkRollTablesTool(),  // Roll multiple tables at once
                listAdjectiveTablesTool(),
                generateCharacterTraitsTool(),
                generateLocationDescriptionTool(),
                generateCreatureTraitsTool(),
                generateExplorationSetTool(),  // Complete set for exploration

                // Custom table management
                createTableTool(),
                addTableEntryTool(),
                rollCustomTableTool(),
                listCustomTablesTool(),
                getTableTool(),
                deleteTableTool(),

                // Neutral event-table tools
                rollEventMeaningTool(),
                rollRandomEventTool()
        );
    }

    // ==================== High-Level Adjective Tools ====================

    private McpServerFeatures.SyncToolSpecification rollAdjectiveTool() {
        // Immutable-map iteration varies across JVMs; metadata must remain deterministic.
        String tableEnumList = String.join("\", \"", ADJECTIVE_TABLES.keySet().stream().sorted().toList());

        String schema = String.format("""
            {
                "type": "object",
                "properties": {
                    "table_type": {
                        "type": "string",
                        "enum": ["%s"],
                        "description": "Type of adjective/descriptor table to roll on"
                    },
                    "count": {
                        "type": "integer",
                        "description": "Number of results to return (default 1, max 10)",
                        "minimum": 1,
                        "maximum": 10
                    }
                },
                "required": ["table_type"]
            }
            """, tableEnumList);

        Tool tool = new Tool(
                "roll_adjective",
                "Roll on an adjective/descriptor table to get random descriptive words. Use list_adjective_tables to see all available tables.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String tableType = McpToolRegistry.getRequiredString(args, "table_type").toUpperCase();
                        int count = McpToolRegistry.getOptionalInt(args, "count") != null ? McpToolRegistry.getOptionalInt(args, "count") : 1;
                        count = Math.min(count, 10);

                        if (!ADJECTIVE_TABLES.containsKey(tableType)) {
                            return McpToolRegistry.errorResult("Unknown table type: " + tableType + ". Use list_adjective_tables to see available tables.");
                        }

                        List<String> results = new ArrayList<>();
                        for (int i = 0; i < count; i++) {
                            String result = lookupByTableType(tableType);
                            if (result != null) {
                                results.add(result);
                            }
                        }

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("table_type", tableType);
                        response.put("description", ADJECTIVE_TABLES.get(tableType));
                        response.put("count", results.size());
                        if (results.size() == 1) {
                            response.put("result", results.get(0));
                        } else {
                            response.put("results", results);
                        }

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    /**
     * Bulk roll on multiple tables at once - supports BOTH database-backed custom tables
     * AND bundled neutral tables. More efficient than multiple individual calls.
     */
    private McpServerFeatures.SyncToolSpecification bulkRollTablesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "tables": {
                        "type": "array",
                        "items": {
                            "type": "string"
                        },
                        "description": "List of table names to roll on. Can be built-in table names (CHARACTER_APPEARANCE, TERRAIN_DESCRIPTORS, etc.) OR custom database table names."
                    },
                    "rolls_per_table": {
                        "type": "integer",
                        "description": "Number of rolls per table (default 1, max 3)",
                        "minimum": 1,
                        "maximum": 3
                    }
                },
                "required": ["tables"]
            }
            """;

        Tool tool = new Tool(
                "bulk_roll_tables",
                "Roll on multiple tables at once. Supports bundled neutral tables (CHARACTER_APPEARANCE, TERRAIN_DESCRIPTORS, SOUNDS, etc.) and caller-imported database-backed tables. More efficient than calling roll_adjective multiple times.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        @SuppressWarnings("unchecked")
                        List<String> tables = (List<String>) args.get("tables");
                        int rollsPerTable = McpToolRegistry.getOptionalInt(args, "rolls_per_table") != null ?
                                Math.min(McpToolRegistry.getOptionalInt(args, "rolls_per_table"), 3) : 1;

                        List<Map<String, Object>> allRolls = new ArrayList<>();

                        for (String tableName : tables) {
                            String tableNameUpper = tableName.toUpperCase();

                            for (int i = 0; i < rollsPerTable; i++) {
                                String result = null;
                                String source = null;
                                String category = null;

                                // First try bundled neutral tables
                                if (ADJECTIVE_TABLES.containsKey(tableNameUpper)) {
                                    result = lookupByTableType(tableNameUpper);
                                    source = "builtin";
                                    category = getCategoryForTable(tableNameUpper);
                                } else {
                                    // Try database-backed custom table
                                    Optional<TableRoller> customTable = tableRollerRepository.findAll().stream()
                                            .filter(t -> t.getName().equalsIgnoreCase(tableName))
                                            .findFirst();

                                    if (customTable.isPresent() && !customTable.get().getEntries().isEmpty()) {
                                        TableRollerEntry entry = tableRollerService.roll(customTable.get());
                                        if (entry != null) {
                                            result = entry.getEntryValue();
                                            source = "custom";
                                            category = "CUSTOM";
                                        }
                                    }
                                }

                                if (result != null) {
                                    Map<String, Object> roll = new LinkedHashMap<>();
                                    roll.put("table", tableName);
                                    roll.put("source", source);
                                    roll.put("category", category);
                                    roll.put("result", result);
                                    allRolls.add(roll);
                                }
                            }
                        }

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("total_rolls", allRolls.size());
                        response.put("rolls", allRolls);

                        // Also provide a summary by category
                        Map<String, List<String>> byCategory = new LinkedHashMap<>();
                        for (Map<String, Object> roll : allRolls) {
                            String category = (String) roll.get("category");
                            byCategory.computeIfAbsent(category, k -> new ArrayList<>())
                                    .add((String) roll.get("result"));
                        }
                        response.put("by_category", byCategory);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    /**
     * Generate a complete set of rolls for exploration/encounter generation.
     * Supports both built-in tables AND custom database-backed tables.
     */
    private McpServerFeatures.SyncToolSpecification generateExplorationSetTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "location_type": {
                        "type": "string",
                        "enum": ["DUNGEON", "FOREST", "CAVERN", "CITY", "TERRAIN", "DOMICILE"],
                        "description": "Type of location (affects which location tables are used)"
                    },
                    "include_npcs": {
                        "type": "boolean",
                        "description": "Include NPC character rolls (default true)"
                    },
                    "include_creatures": {
                        "type": "boolean",
                        "description": "Include creature trait rolls (default true)"
                    },
                    "include_plot": {
                        "type": "boolean",
                        "description": "Include plot/story rolls (default true)"
                    },
                    "npc_count": {
                        "type": "integer",
                        "description": "Number of NPCs to generate traits for (default 2, max 5)",
                        "minimum": 1,
                        "maximum": 5
                    },
                    "custom_tables": {
                        "type": "array",
                        "items": {
                            "type": "string"
                        },
                        "description": "Additional custom database table names to include in the roll set"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "generate_exploration_set",
                "Generate a complete set of random table rolls for exploration/encounter generation. Includes location details, sensory atmosphere, NPC traits, creature behaviors, and plot hooks. Also supports adding rolls from custom database-backed tables.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String locationType = McpToolRegistry.getOptionalString(args, "location_type");
                        if (locationType == null) locationType = "DUNGEON";
                        locationType = locationType.toUpperCase();

                        boolean includeNpcs = McpToolRegistry.getBoolean(args, "include_npcs", true);
                        boolean includeCreatures = McpToolRegistry.getBoolean(args, "include_creatures", true);
                        boolean includePlot = McpToolRegistry.getBoolean(args, "include_plot", true);
                        int npcCount = McpToolRegistry.getOptionalInt(args, "npc_count") != null ?
                                Math.min(McpToolRegistry.getOptionalInt(args, "npc_count"), 5) : 2;

                        Map<String, Object> result = new LinkedHashMap<>();
                        List<Map<String, String>> allRolls = new ArrayList<>();

                        // Location rolls based on type
                        result.put("location", generateLocationRolls(locationType, allRolls));

                        // Sensory atmosphere
                        result.put("atmosphere", generateAtmosphereRolls(allRolls));

                        // NPC traits
                        if (includeNpcs) {
                            List<Map<String, String>> npcs = new ArrayList<>();
                            for (int i = 0; i < npcCount; i++) {
                                npcs.add(generateNpcRolls(allRolls));
                            }
                            result.put("npcs", npcs);
                        }

                        // Creature traits
                        if (includeCreatures) {
                            result.put("creatures", generateCreatureRolls(allRolls));
                        }

                        // Plot hooks
                        if (includePlot) {
                            result.put("plot", generatePlotRolls(allRolls));
                        }

                        // Custom database-backed tables
                        @SuppressWarnings("unchecked")
                        List<String> customTables = (List<String>) args.get("custom_tables");
                        if (customTables != null && !customTables.isEmpty()) {
                            Map<String, String> customRolls = new LinkedHashMap<>();
                            for (String tableName : customTables) {
                                Optional<TableRoller> customTable = tableRollerRepository.findAll().stream()
                                        .filter(t -> t.getName().equalsIgnoreCase(tableName))
                                        .findFirst();

                                if (customTable.isPresent() && !customTable.get().getEntries().isEmpty()) {
                                    TableRollerEntry entry = tableRollerService.roll(customTable.get());
                                    if (entry != null) {
                                        customRolls.put(tableName, entry.getEntryValue());
                                        Map<String, String> rollRecord = new LinkedHashMap<>();
                                        rollRecord.put("table", tableName);
                                        rollRecord.put("result", entry.getEntryValue());
                                        rollRecord.put("source", "custom");
                                        allRolls.add(rollRecord);
                                    }
                                }
                            }
                            if (!customRolls.isEmpty()) {
                                result.put("custom", customRolls);
                            }
                        }

                        result.put("all_rolls", allRolls);
                        result.put("total_rolls", allRolls.size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods for generateExplorationSetTool
    private Map<String, String> generateLocationRolls(String locationType, List<Map<String, String>> allRolls) {
        Map<String, String> location = new LinkedHashMap<>();

        String descriptor1 = switch (locationType) {
            case "FOREST" -> tableLookupService.lookupForestDescriptors();
            case "CAVERN" -> tableLookupService.lookupCavernDescriptor();
            case "CITY" -> tableLookupService.lookupCityDescriptors();
            case "TERRAIN" -> tableLookupService.lookupTerrainDescriptors();
            case "DOMICILE" -> tableLookupService.lookupDomicileDescriptors();
            default -> tableLookupService.lookupDungeonDescriptors();
        };
        location.put("primary_feature", descriptor1);
        allRolls.add(createRollRecord(locationType + "_DESCRIPTORS", descriptor1));

        String descriptor2 = tableLookupService.lookupDescriptions();
        location.put("detail", descriptor2);
        allRolls.add(createRollRecord("DESCRIPTIONS", descriptor2));

        return location;
    }

    private Map<String, String> generateAtmosphereRolls(List<Map<String, String>> allRolls) {
        Map<String, String> atmosphere = new LinkedHashMap<>();

        String sound = tableLookupService.lookupSounds();
        atmosphere.put("sound", sound);
        allRolls.add(createRollRecord("SOUNDS", sound));

        String smell = tableLookupService.lookupSmells();
        atmosphere.put("smell", smell);
        allRolls.add(createRollRecord("SMELLS", smell));

        String visual = tableLookupService.lookupDescriptions2();
        atmosphere.put("visual", visual);
        allRolls.add(createRollRecord("DESCRIPTIONS_2", visual));

        return atmosphere;
    }

    private Map<String, String> generateNpcRolls(List<Map<String, String>> allRolls) {
        Map<String, String> npc = new LinkedHashMap<>();

        String appearance = tableLookupService.lookupCharacterAppearance();
        npc.put("appearance", appearance);
        allRolls.add(createRollRecord("CHARACTER_APPEARANCE", appearance));

        String personality = tableLookupService.lookupCharacterPersonality();
        npc.put("personality", personality);
        allRolls.add(createRollRecord("CHARACTER_PERSONALITY", personality));

        String motivation = tableLookupService.lookupCharacterMotivations();
        npc.put("motivation", motivation);
        allRolls.add(createRollRecord("CHARACTER_MOTIVATIONS", motivation));

        String flaw = tableLookupService.lookupCharacterTraitsFlaws();
        npc.put("flaw", flaw);
        allRolls.add(createRollRecord("CHARACTER_TRAITS_FLAWS", flaw));

        return npc;
    }

    private Map<String, String> generateCreatureRolls(List<Map<String, String>> allRolls) {
        Map<String, String> creature = new LinkedHashMap<>();

        String trait1 = tableLookupService.lookupCreatureDescriptors();
        creature.put("trait_1", trait1);
        allRolls.add(createRollRecord("CREATURE_DESCRIPTORS", trait1));

        String trait2 = tableLookupService.lookupCreatureDescriptors();
        creature.put("trait_2", trait2);
        allRolls.add(createRollRecord("CREATURE_DESCRIPTORS", trait2));

        String behavior = tableLookupService.lookupCharacterActionsCombat();
        creature.put("combat_behavior", behavior);
        allRolls.add(createRollRecord("CHARACTER_ACTIONS_COMBAT", behavior));

        return creature;
    }

    private Map<String, String> generatePlotRolls(List<Map<String, String>> allRolls) {
        Map<String, String> plot = new LinkedHashMap<>();

        String twist = tableLookupService.lookupPlotTwists();
        plot.put("twist", twist);
        allRolls.add(createRollRecord("PLOT_TWISTS", twist));

        String action = tableLookupService.lookupAction();
        String subject = tableLookupService.lookupSubject();
        plot.put("event_action", action);
        plot.put("event_subject", subject);
        plot.put("event_meaning", action + " " + subject);
        allRolls.add(createRollRecord("ACTION", action));
        allRolls.add(createRollRecord("SUBJECT", subject));

        return plot;
    }

    private Map<String, String> createRollRecord(String table, String result) {
        Map<String, String> roll = new LinkedHashMap<>();
        roll.put("table", table);
        roll.put("result", result);
        return roll;
    }

    private String getCategoryForTable(String tableType) {
        if (tableType.startsWith("CHARACTER")) return "CHARACTER";
        if (tableType.contains("TERRAIN") || tableType.contains("FOREST") || tableType.contains("CAVERN") ||
            tableType.contains("DUNGEON") || tableType.contains("CITY") || tableType.contains("DOMICILE") ||
            tableType.contains("CIVILIZATION") || tableType.equals("LOCATIONS")) return "LOCATION";
        if (tableType.contains("CREATURE") || tableType.contains("UNDEAD") || tableType.contains("MUTATION")) return "CREATURE";
        if (tableType.contains("MAGIC_ITEM") || tableType.equals("OBJECTS")) return "OBJECT";
        if (tableType.contains("SMELL") || tableType.contains("SOUND") || tableType.contains("DESCRIPTION")) return "SENSORY";
        if (tableType.contains("PLOT") || tableType.contains("CRYPTIC") || tableType.contains("VISION") ||
            tableType.contains("LEGEND")) return "STORY";
        return "CORE";
    }

    private McpServerFeatures.SyncToolSpecification listAdjectiveTablesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "category": {
                        "type": "string",
                        "enum": ["CHARACTER", "LOCATION", "CREATURE", "OBJECT", "SENSORY", "STORY", "ALL"],
                        "description": "Filter tables by category (optional, defaults to ALL)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_adjective_tables",
                "List all available adjective/descriptor tables for random generation",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String category = McpToolRegistry.getOptionalString(args, "category");
                        if (category == null) category = "ALL";
                        category = category.toUpperCase();

                        Map<String, List<Map<String, String>>> categorizedTables = new LinkedHashMap<>();

                        // Categorize tables
                        Map<String, String> characterTables = new LinkedHashMap<>();
                        Map<String, String> locationTables = new LinkedHashMap<>();
                        Map<String, String> creatureTables = new LinkedHashMap<>();
                        Map<String, String> objectTables = new LinkedHashMap<>();
                        Map<String, String> sensoryTables = new LinkedHashMap<>();
                        Map<String, String> storyTables = new LinkedHashMap<>();
                        Map<String, String> coreTables = new LinkedHashMap<>();

                        for (Map.Entry<String, String> entry : ADJECTIVE_TABLES.entrySet()) {
                            String key = entry.getKey();
                            if (key.startsWith("CHARACTER")) {
                                characterTables.put(key, entry.getValue());
                            } else if (key.contains("TERRAIN") || key.contains("FOREST") || key.contains("CAVERN") ||
                                       key.contains("DUNGEON") || key.contains("CITY") || key.contains("DOMICILE") ||
                                       key.contains("CIVILIZATION") || key.equals("LOCATIONS")) {
                                locationTables.put(key, entry.getValue());
                            } else if (key.contains("CREATURE") || key.contains("UNDEAD") || key.contains("MUTATION")) {
                                creatureTables.put(key, entry.getValue());
                            } else if (key.contains("MAGIC_ITEM") || key.equals("OBJECTS")) {
                                objectTables.put(key, entry.getValue());
                            } else if (key.contains("SMELL") || key.contains("SOUND") || key.contains("DESCRIPTION")) {
                                sensoryTables.put(key, entry.getValue());
                            } else if (key.contains("PLOT") || key.contains("CRYPTIC") || key.contains("VISION") ||
                                       key.contains("LEGEND") || key.contains("EVENT") || key.contains("SCENE")) {
                                storyTables.put(key, entry.getValue());
                            } else {
                                coreTables.put(key, entry.getValue());
                            }
                        }

                        Map<String, Object> result = new LinkedHashMap<>();

                        if (category.equals("ALL") || category.equals("CHARACTER")) {
                            result.put("CHARACTER", mapToList(characterTables));
                        }
                        if (category.equals("ALL") || category.equals("LOCATION")) {
                            result.put("LOCATION", mapToList(locationTables));
                        }
                        if (category.equals("ALL") || category.equals("CREATURE")) {
                            result.put("CREATURE", mapToList(creatureTables));
                        }
                        if (category.equals("ALL") || category.equals("OBJECT")) {
                            result.put("OBJECT", mapToList(objectTables));
                        }
                        if (category.equals("ALL") || category.equals("SENSORY")) {
                            result.put("SENSORY", mapToList(sensoryTables));
                        }
                        if (category.equals("ALL") || category.equals("STORY")) {
                            result.put("STORY", mapToList(storyTables));
                        }
                        if (category.equals("ALL")) {
                            result.put("CORE", mapToList(coreTables));
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateCharacterTraitsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "include_appearance": {
                        "type": "boolean",
                        "description": "Include physical appearance (default true)"
                    },
                    "include_personality": {
                        "type": "boolean",
                        "description": "Include personality traits (default true)"
                    },
                    "include_background": {
                        "type": "boolean",
                        "description": "Include background element (default true)"
                    },
                    "include_motivation": {
                        "type": "boolean",
                        "description": "Include motivation (default true)"
                    },
                    "include_flaw": {
                        "type": "boolean",
                        "description": "Include flaw or quirk (default true)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "generate_character_traits",
                "Generate a set of random character traits for NPC creation",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        boolean appearance = McpToolRegistry.getBoolean(args, "include_appearance", true);
                        boolean personality = McpToolRegistry.getBoolean(args, "include_personality", true);
                        boolean background = McpToolRegistry.getBoolean(args, "include_background", true);
                        boolean motivation = McpToolRegistry.getBoolean(args, "include_motivation", true);
                        boolean flaw = McpToolRegistry.getBoolean(args, "include_flaw", true);

                        Map<String, Object> traits = new LinkedHashMap<>();

                        if (appearance) {
                            traits.put("appearance", tableLookupService.lookupCharacterAppearance());
                        }
                        if (personality) {
                            traits.put("personality", tableLookupService.lookupCharacterPersonality());
                        }
                        if (background) {
                            traits.put("background", tableLookupService.lookupCharacterBackground());
                        }
                        if (motivation) {
                            traits.put("motivation", tableLookupService.lookupCharacterMotivations());
                        }
                        if (flaw) {
                            traits.put("flaw", tableLookupService.lookupCharacterTraitsFlaws());
                        }

                        return McpToolRegistry.successResult(traits, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateLocationDescriptionTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "location_type": {
                        "type": "string",
                        "enum": ["TERRAIN", "FOREST", "CAVERN", "DUNGEON", "CITY", "DOMICILE"],
                        "description": "Type of location to describe"
                    },
                    "include_sounds": {
                        "type": "boolean",
                        "description": "Include ambient sounds (default true)"
                    },
                    "include_smells": {
                        "type": "boolean",
                        "description": "Include ambient smells (default true)"
                    },
                    "descriptor_count": {
                        "type": "integer",
                        "description": "Number of location descriptors (default 2, max 5)",
                        "minimum": 1,
                        "maximum": 5
                    }
                },
                "required": ["location_type"]
            }
            """;

        Tool tool = new Tool(
                "generate_location_description",
                "Generate random descriptive elements for a location",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String locationType = McpToolRegistry.getRequiredString(args, "location_type").toUpperCase();
                        boolean includeSounds = McpToolRegistry.getBoolean(args, "include_sounds", true);
                        boolean includeSmells = McpToolRegistry.getBoolean(args, "include_smells", true);
                        int descriptorCount = McpToolRegistry.getOptionalInt(args, "descriptor_count") != null ?
                                McpToolRegistry.getOptionalInt(args, "descriptor_count") : 2;
                        descriptorCount = Math.min(descriptorCount, 5);

                        Map<String, Object> description = new LinkedHashMap<>();
                        description.put("location_type", locationType);

                        // Get location-specific descriptors
                        List<String> descriptors = new ArrayList<>();
                        for (int i = 0; i < descriptorCount; i++) {
                            String descriptor = switch (locationType) {
                                case "TERRAIN" -> tableLookupService.lookupTerrainDescriptors();
                                case "FOREST" -> tableLookupService.lookupForestDescriptors();
                                case "CAVERN" -> tableLookupService.lookupCavernDescriptor();
                                case "DUNGEON" -> tableLookupService.lookupDungeonDescriptors();
                                case "CITY" -> tableLookupService.lookupCityDescriptors();
                                case "DOMICILE" -> tableLookupService.lookupDomicileDescriptors();
                                default -> tableLookupService.lookupDescriptions();
                            };
                            descriptors.add(descriptor);
                        }
                        description.put("descriptors", descriptors);

                        if (includeSounds) {
                            description.put("ambient_sound", tableLookupService.lookupSounds());
                        }
                        if (includeSmells) {
                            description.put("ambient_smell", tableLookupService.lookupSmells());
                        }

                        return McpToolRegistry.successResult(description, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification generateCreatureTraitsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "creature_type": {
                        "type": "string",
                        "enum": ["GENERAL", "UNDEAD", "MUTANT"],
                        "description": "Type of creature (default GENERAL)"
                    },
                    "trait_count": {
                        "type": "integer",
                        "description": "Number of traits to generate (default 3, max 5)",
                        "minimum": 1,
                        "maximum": 5
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "generate_creature_traits",
                "Generate random traits for a monster or creature",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String creatureType = McpToolRegistry.getOptionalString(args, "creature_type");
                        if (creatureType == null) creatureType = "GENERAL";
                        creatureType = creatureType.toUpperCase();

                        int traitCount = McpToolRegistry.getOptionalInt(args, "trait_count") != null ?
                                McpToolRegistry.getOptionalInt(args, "trait_count") : 3;
                        traitCount = Math.min(traitCount, 5);

                        Map<String, Object> traits = new LinkedHashMap<>();
                        traits.put("creature_type", creatureType);

                        List<String> traitList = new ArrayList<>();
                        for (int i = 0; i < traitCount; i++) {
                            String trait = switch (creatureType) {
                                case "UNDEAD" -> tableLookupService.lookupUndeadDescriptors();
                                case "MUTANT" -> tableLookupService.lookupMutationDescriptors();
                                default -> tableLookupService.lookupCreatureDescriptors();
                            };
                            traitList.add(trait);
                        }
                        traits.put("traits", traitList);

                        return McpToolRegistry.successResult(traits, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Custom Table Management ====================

    private McpServerFeatures.SyncToolSpecification createTableTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Name of the table"
                    },
                    "description": {
                        "type": "string",
                        "description": "Description of what this table is for"
                    },
                    "entries": {
                        "type": "array",
                        "description": "Initial entries for the table",
                        "items": {
                            "type": "object",
                            "properties": {
                                "value": {
                                    "type": "string",
                                    "description": "The entry value/text"
                                },
                                "weight": {
                                    "type": "integer",
                                    "description": "Weight for weighted random selection (default 1)",
                                    "minimum": 1
                                }
                            },
                            "required": ["value"]
                        }
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_table",
                "Create a new custom random table for rolling",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        String description = McpToolRegistry.getOptionalString(args, "description");

                        TableRoller table = TableRoller.builder()
                                .name(name)
                                .description(description != null ? description : "")
                                .entries(new ArrayList<>())
                                .build();

                        // Add initial entries if provided
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> entries = (List<Map<String, Object>>) args.get("entries");
                        if (entries != null) {
                            for (Map<String, Object> entry : entries) {
                                String value = (String) entry.get("value");
                                Integer weight = entry.get("weight") != null ?
                                        ((Number) entry.get("weight")).intValue() : 1;

                                TableRollerEntry tableEntry = TableRollerEntry.builder()
                                        .entryValue(value)
                                        .weight(weight)
                                        .tableRoller(table)
                                        .build();
                                table.getEntries().add(tableEntry);
                            }
                        }

                        table = tableRollerRepository.save(table);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("table_id", table.getId());
                        result.put("name", table.getName());
                        result.put("description", table.getDescription());
                        result.put("entry_count", table.getEntries().size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addTableEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "table_id": {
                        "type": "integer",
                        "description": "ID of the table to add entry to"
                    },
                    "value": {
                        "type": "string",
                        "description": "The entry value/text"
                    },
                    "weight": {
                        "type": "integer",
                        "description": "Weight for weighted random selection (default 1)",
                        "minimum": 1
                    }
                },
                "required": ["table_id", "value"]
            }
            """;

        Tool tool = new Tool(
                "add_table_entry",
                "Add an entry to an existing custom table",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long tableId = McpToolRegistry.getRequiredLong(args, "table_id");
                        String value = McpToolRegistry.getRequiredString(args, "value");
                        int weight = McpToolRegistry.getOptionalInt(args, "weight") != null ? McpToolRegistry.getOptionalInt(args, "weight") : 1;

                        TableRoller table = tableRollerRepository.findById(tableId)
                                .orElseThrow(() -> new RuntimeException("Table not found: " + tableId));

                        TableRollerEntry entry = TableRollerEntry.builder()
                                .entryValue(value)
                                .weight(weight)
                                .tableRoller(table)
                                .build();
                        table.getEntries().add(entry);

                        table = tableRollerRepository.save(table);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("table_id", table.getId());
                        result.put("entry_added", value);
                        result.put("weight", weight);
                        result.put("total_entries", table.getEntries().size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollCustomTableTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "table_id": {
                        "type": "integer",
                        "description": "ID of the table to roll on"
                    },
                    "table_name": {
                        "type": "string",
                        "description": "Name of the table to roll on (alternative to table_id)"
                    },
                    "count": {
                        "type": "integer",
                        "description": "Number of times to roll (default 1, max 10)",
                        "minimum": 1,
                        "maximum": 10
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "roll_custom_table",
                "Roll on a custom weighted table",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long tableId = McpToolRegistry.getOptionalLong(args, "table_id");
                        String tableName = McpToolRegistry.getOptionalString(args, "table_name");
                        int count = McpToolRegistry.getOptionalInt(args, "count") != null ? McpToolRegistry.getOptionalInt(args, "count") : 1;
                        count = Math.min(count, 10);

                        TableRoller table;
                        if (tableId != null) {
                            table = tableRollerRepository.findById(tableId)
                                    .orElseThrow(() -> new RuntimeException("Table not found: " + tableId));
                        } else if (tableName != null) {
                            List<TableRoller> tables = tableRollerRepository.findAll();
                            table = tables.stream()
                                    .filter(t -> t.getName().equalsIgnoreCase(tableName))
                                    .findFirst()
                                    .orElseThrow(() -> new RuntimeException("Table not found: " + tableName));
                        } else {
                            return McpToolRegistry.errorResult("Must specify either table_id or table_name");
                        }

                        if (table.getEntries().isEmpty()) {
                            return McpToolRegistry.errorResult("Table has no entries");
                        }

                        List<String> results = new ArrayList<>();
                        for (int i = 0; i < count; i++) {
                            TableRollerEntry entry = tableRollerService.roll(table);
                            if (entry != null) {
                                results.add(entry.getEntryValue());
                            }
                        }

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("table_id", table.getId());
                        response.put("table_name", table.getName());
                        response.put("count", results.size());
                        if (results.size() == 1) {
                            response.put("result", results.get(0));
                        } else {
                            response.put("results", results);
                        }

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listCustomTablesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_custom_tables",
                "List all custom tables available for rolling",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<TableRoller> tables = tableRollerRepository.findAll();

                        List<Map<String, Object>> tableList = new ArrayList<>();
                        for (TableRoller table : tables) {
                            Map<String, Object> tableInfo = new LinkedHashMap<>();
                            tableInfo.put("id", table.getId());
                            tableInfo.put("name", table.getName());
                            tableInfo.put("description", table.getDescription());
                            tableInfo.put("entry_count", table.getEntries().size());
                            tableList.add(tableInfo);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("tables", tableList);
                        result.put("count", tableList.size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getTableTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "table_id": {
                        "type": "integer",
                        "description": "ID of the table to retrieve"
                    }
                },
                "required": ["table_id"]
            }
            """;

        Tool tool = new Tool(
                "get_table",
                "Get details of a custom table including all entries",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long tableId = McpToolRegistry.getRequiredLong(args, "table_id");

                        TableRoller table = tableRollerRepository.findById(tableId)
                                .orElseThrow(() -> new RuntimeException("Table not found: " + tableId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("id", table.getId());
                        result.put("name", table.getName());
                        result.put("description", table.getDescription());

                        List<Map<String, Object>> entries = new ArrayList<>();
                        int totalWeight = 0;
                        for (TableRollerEntry entry : table.getEntries()) {
                            Map<String, Object> entryInfo = new LinkedHashMap<>();
                            entryInfo.put("id", entry.getId());
                            entryInfo.put("value", entry.getEntryValue());
                            entryInfo.put("weight", entry.getWeight());
                            entries.add(entryInfo);
                            totalWeight += entry.getWeight();
                        }
                        result.put("entries", entries);
                        result.put("total_weight", totalWeight);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteTableTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "table_id": {
                        "type": "integer",
                        "description": "ID of the table to delete"
                    }
                },
                "required": ["table_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_table",
                "Delete a custom table",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long tableId = McpToolRegistry.getRequiredLong(args, "table_id");

                        if (!tableRollerRepository.existsById(tableId)) {
                            return McpToolRegistry.errorResult("Table not found: " + tableId);
                        }

                        tableRollerRepository.deleteById(tableId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("deleted", true);
                        result.put("table_id", tableId);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Neutral Event Tables ====================

    private McpServerFeatures.SyncToolSpecification rollEventMeaningTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "context": {
                        "type": "string",
                        "description": "Optional context to help interpret the result"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "roll_event_meaning",
                "Roll on neutral or caller-imported event meaning tables (action + subject) to generate story prompts",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String context = McpToolRegistry.getOptionalString(args, "context");

                        String action = tableLookupService.lookupAction();
                        String subject = tableLookupService.lookupSubject();

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("action", action);
                        result.put("subject", subject);
                        result.put("combined", action + " " + subject);
                        if (context != null) {
                            result.put("context", context);
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollRandomEventTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "include_meaning": {
                        "type": "boolean",
                        "description": "Also roll event meaning (default true)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "roll_random_event",
                "Roll a random event using neutral or caller-imported tables (event focus + optional meaning)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        boolean includeMeaning = McpToolRegistry.getBoolean(args, "include_meaning", true);

                        String eventFocus = tableLookupService.lookupEventFocus();

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("event_focus", eventFocus);

                        if (includeMeaning) {
                            String action = tableLookupService.lookupAction();
                            String subject = tableLookupService.lookupSubject();
                            result.put("action", action);
                            result.put("subject", subject);
                            result.put("meaning", action + " " + subject);
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Helper Methods ====================

    private String lookupByTableType(String tableType) {
        return switch (tableType) {
            case "CHARACTER_APPEARANCE" -> tableLookupService.lookupCharacterAppearance();
            case "CHARACTER_PERSONALITY" -> tableLookupService.lookupCharacterPersonality();
            case "CHARACTER_BACKGROUND" -> tableLookupService.lookupCharacterBackground();
            case "CHARACTER_MOTIVATIONS" -> tableLookupService.lookupCharacterMotivations();
            case "CHARACTER_TRAITS_FLAWS" -> tableLookupService.lookupCharacterTraitsFlaws();
            case "CHARACTER_IDENTITY" -> tableLookupService.lookupCharacterIdentity();
            case "CHARACTER_SKILLS" -> tableLookupService.lookupCharacterSkills();
            case "CHARACTER_CONVERSATIONS" -> tableLookupService.lookupCharacterConversations();
            case "CHARACTER_DESCRIPTORS" -> tableLookupService.lookupCharacterDescriptors();
            case "CHARACTER_ACTIONS_COMBAT" -> tableLookupService.lookupCharacterActionsCombat();
            case "CHARACTER_ACTIONS_GENERAL" -> tableLookupService.lookupCharacterActionsGeneral();
            case "TERRAIN_DESCRIPTORS" -> tableLookupService.lookupTerrainDescriptors();
            case "FOREST_DESCRIPTORS" -> tableLookupService.lookupForestDescriptors();
            case "CAVERN_DESCRIPTORS" -> tableLookupService.lookupCavernDescriptor();
            case "DUNGEON_DESCRIPTORS" -> tableLookupService.lookupDungeonDescriptors();
            case "CITY_DESCRIPTORS" -> tableLookupService.lookupCityDescriptors();
            case "DOMICILE_DESCRIPTORS" -> tableLookupService.lookupDomicileDescriptors();
            case "CIVILIZATION_DESCRIPTORS" -> tableLookupService.lookupCivilizationDescriptors();
            case "LOCATIONS" -> tableLookupService.lookupLocations();
            case "CREATURE_DESCRIPTORS" -> tableLookupService.lookupCreatureDescriptors();
            case "UNDEAD_DESCRIPTORS" -> tableLookupService.lookupUndeadDescriptors();
            case "MUTATION_DESCRIPTORS" -> tableLookupService.lookupMutationDescriptors();
            case "MAGIC_ITEM_DESCRIPTORS" -> tableLookupService.lookupMagicItemDescriptors();
            case "OBJECTS" -> tableLookupService.lookupObjects();
            case "SMELLS" -> tableLookupService.lookupSmells();
            case "SOUNDS" -> tableLookupService.lookupSounds();
            case "DESCRIPTIONS" -> tableLookupService.lookupDescriptions();
            case "DESCRIPTIONS_2" -> tableLookupService.lookupDescriptions2();
            case "PLOT_TWISTS" -> tableLookupService.lookupPlotTwists();
            case "CRYPTIC_MESSAGE" -> tableLookupService.lookupCrypticMessage();
            case "VISIONS_DREAMS" -> tableLookupService.lookupVisionsDreams();
            case "LEGENDS" -> tableLookupService.lookupLegends();
            case "ARMY_DESCRIPTORS" -> tableLookupService.lookupArmyDescriptor();
            case "NOBLE_HOUSE" -> tableLookupService.lookupNobleHouse();
            case "GODS" -> tableLookupService.lookupGods();
            case "POWERS" -> tableLookupService.lookupPowers();
            case "CURSES" -> tableLookupService.lookupCurses();
            case "SPELL_EFFECTS" -> tableLookupService.lookupSpellEffects();
            case "DUNGEON_TRAPS" -> tableLookupService.lookupDungeonTraps();
            case "SCAVENGING_RESULTS" -> tableLookupService.lookupScavengingResults();
            case "STARSHIP_DESCRIPTORS" -> tableLookupService.lookupStarshipDescriptors();
            case "NAMES" -> tableLookupService.lookupNames();
            case "ACTION" -> tableLookupService.lookupAction();
            case "ACTION_2" -> tableLookupService.lookupAction2();
            case "SUBJECT" -> tableLookupService.lookupSubject();
            case "MEANING" -> tableLookupService.lookupMeaning();
            case "EVENT_FOCUS" -> tableLookupService.lookupEventFocus();
            case "RANDOM_EVENT" -> tableLookupService.lookupRandomEvent();
            case "SCENE_ALTERATION" -> tableLookupService.lookupSceneAlteration();
            default -> null;
        };
    }

    private List<Map<String, String>> mapToList(Map<String, String> map) {
        List<Map<String, String>> list = new ArrayList<>();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("table", entry.getKey());
            item.put("description", entry.getValue());
            list.add(item);
        }
        return list;
    }
}
