package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Tools for searching across all data types.
 *
 * Provides unified search capabilities for:
 * - Characters
 * - NPCs/Monsters
 * - Items (Weapons, Armor, Accessories)
 * - Spells
 * - Feats
 * - Races
 * - Classes
 * - Buffs
 * - Campaigns
 * - Global search across all types
 */
@Component
public class SearchMcpTools {

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private ClassFeatureRepository classFeatureRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionTemplate transactionTemplate;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Quick entity lookup by name
                lookupEntityByNameTool(),
                listAllEntitiesOfTypeTool(),
                // Individual entity searches
                searchCharactersTool(),
                searchNpcsTool(),
                searchItemsTool(),
                searchFeatsTool(),
                searchRacesTool(),
                searchClassesTool(),
                searchClassFeaturesTool(),
                searchBuffsTool(),
                searchJournalEntriesTool(),
                // Global search
                globalSearchTool()
        );
    }

    // ==================== Quick Entity Lookup ====================

    private McpServerFeatures.SyncToolSpecification lookupEntityByNameTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Name or partial name to search for"
                    },
                    "entity_type": {
                        "type": "string",
                        "description": "Type of entity to search: character, npc, item, spell, feat, race, class, class_feature, buff. Leave empty to search all types.",
                        "enum": ["character", "npc", "item", "spell", "feat", "race", "class", "class_feature", "buff", ""]
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum number of results (default 10)"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "lookup_entity_by_name",
                "Find entity IDs by searching for their name. Returns id, name, type, and description for each match. Use this to find the ID of a character, NPC, item, spell, feat, race, class, or buff by name.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        String entityType = McpToolRegistry.getOptionalString(args, "entity_type");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 10;

                        String lowerName = name.toLowerCase();
                        List<Map<String, Object>> results = new ArrayList<>();

                        // Determine which types to search
                        Set<String> typesToSearch = new HashSet<>();
                        if (entityType == null || entityType.isEmpty()) {
                            typesToSearch.addAll(List.of("character", "npc", "item", "spell", "feat", "race", "class", "class_feature", "buff"));
                        } else {
                            typesToSearch.add(entityType.toLowerCase());
                        }

                        // Search each type
                        if (typesToSearch.contains("character")) {
                            characterRepository.findAll().stream()
                                    .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(c -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", c.getId());
                                        entry.put("name", c.getName());
                                        entry.put("type", "character");
                                        entry.put("description", formatCharacterDesc(c));
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("npc")) {
                            npcRepository.findAll().stream()
                                    .filter(n -> n.getName() != null && n.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(n -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", n.getId());
                                        entry.put("name", n.getName());
                                        entry.put("type", "npc");
                                        entry.put("description", "CR " + (n.getChallengeRating() != null ? n.getChallengeRating() : "?"));
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("item")) {
                            itemRepository.findAll().stream()
                                    .filter(i -> i.getName() != null && i.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(i -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", i.getId());
                                        entry.put("name", i.getName());
                                        entry.put("type", "item");
                                        entry.put("subtype", i.getClass().getSimpleName());
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("spell")) {
                            spellRepository.findAll().stream()
                                    .filter(s -> s.getName() != null && s.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(s -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", s.getId());
                                        entry.put("name", s.getName());
                                        entry.put("type", "spell");
                                        entry.put("level", s.getLevel());
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("feat")) {
                            featRepository.findAll().stream()
                                    .filter(f -> f.getName() != null && f.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(f -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", f.getId());
                                        entry.put("name", f.getName());
                                        entry.put("type", "feat");
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("race")) {
                            raceRepository.findAll().stream()
                                    .filter(r -> r.getName() != null && r.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(r -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", r.getId());
                                        entry.put("name", r.getName());
                                        entry.put("type", "race");
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("class")) {
                            rpgClassRepository.findAll().stream()
                                    .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(c -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", c.getId());
                                        entry.put("name", c.getName());
                                        entry.put("type", "class");
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("class_feature")) {
                            classFeatureRepository.findAllWithClasses().stream()
                                    .filter(cf -> cf.getName() != null && cf.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(cf -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", cf.getId());
                                        entry.put("name", cf.getName());
                                        entry.put("type", "class_feature");
                                        entry.put("class", cf.getRpgClass() != null ? cf.getRpgClass().getName() : null);
                                        entry.put("level", cf.getLevel());
                                        results.add(entry);
                                    });
                        }

                        if (typesToSearch.contains("buff")) {
                            buffRepository.findAll().stream()
                                    .filter(b -> b.getName() != null && b.getName().toLowerCase().contains(lowerName))
                                    .limit(limit)
                                    .forEach(b -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", b.getId());
                                        entry.put("name", b.getName());
                                        entry.put("type", "buff");
                                        results.add(entry);
                                    });
                        }

                        return McpToolRegistry.successResult(Map.of(
                                "query", name,
                                "count", results.size(),
                                "entities", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listAllEntitiesOfTypeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "entity_type": {
                        "type": "string",
                        "description": "Type of entity to list: character, npc, item, spell, feat, race, class, class_feature, buff",
                        "enum": ["character", "npc", "item", "spell", "feat", "race", "class", "class_feature", "buff"]
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum number of results (default 50)"
                    }
                },
                "required": ["entity_type"]
            }
            """;

        Tool tool = new Tool(
                "list_all_entities",
                "List all entities of a specific type with their IDs and names. Use this to see all available characters, NPCs, items, spells, feats, races, classes, class features, or buffs.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String entityType = McpToolRegistry.getRequiredString(args, "entity_type").toLowerCase();
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 50;

                        List<Map<String, Object>> entities = new ArrayList<>();

                        switch (entityType) {
                            case "character" -> characterRepository.findAll().stream()
                                    .limit(limit)
                                    .forEach(c -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", c.getId());
                                        entry.put("name", c.getName());
                                        entry.put("description", formatCharacterDesc(c));
                                        entities.add(entry);
                                    });
                            case "npc" -> npcRepository.findAll().stream()
                                    .limit(limit)
                                    .forEach(n -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", n.getId());
                                        entry.put("name", n.getName());
                                        entry.put("cr", n.getChallengeRating());
                                        entities.add(entry);
                                    });
                            case "item" -> itemRepository.findAll().stream()
                                    .limit(limit)
                                    .forEach(i -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", i.getId());
                                        entry.put("name", i.getName());
                                        entry.put("type", i.getClass().getSimpleName());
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
                            case "class_feature" -> classFeatureRepository.findAllWithClasses().stream()
                                    .limit(limit)
                                    .forEach(cf -> {
                                        Map<String, Object> entry = new LinkedHashMap<>();
                                        entry.put("id", cf.getId());
                                        entry.put("name", cf.getName());
                                        entry.put("class", cf.getRpgClass() != null ? cf.getRpgClass().getName() : null);
                                        entry.put("level", cf.getLevel());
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
                                return McpToolRegistry.errorResult("Unknown entity type: " + entityType +
                                        ". Valid types are: character, npc, item, spell, feat, race, class, class_feature, buff");
                            }
                        }

                        return McpToolRegistry.successResult(Map.of(
                                "entity_type", entityType,
                                "count", entities.size(),
                                "entities", entities
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private String formatCharacterDesc(RPGCharacter c) {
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

    // ==================== Character Search ====================

    private McpServerFeatures.SyncToolSpecification searchCharactersTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against character names"
                    },
                    "class_name": {
                        "type": "string",
                        "description": "Filter by class name"
                    },
                    "race_name": {
                        "type": "string",
                        "description": "Filter by race name"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_characters",
                "Search for player characters by name, class, or race",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    return transactionTemplate.execute(status -> {
                        try {
                            String query = McpToolRegistry.getOptionalString(args, "query");
                            String className = McpToolRegistry.getOptionalString(args, "class_name");
                            String raceName = McpToolRegistry.getOptionalString(args, "race_name");
                            int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                            List<RPGCharacter> allCharacters = characterRepository.findAll();

                            List<Map<String, Object>> results = allCharacters.stream()
                                    .filter(c -> query == null ||
                                            (c.getName() != null && c.getName().toLowerCase().contains(query.toLowerCase())))
                                    .filter(c -> className == null ||
                                            c.getCharacterClasses().stream()
                                                    .anyMatch(cc -> cc.getRpgClass() != null &&
                                                            cc.getRpgClass().getName() != null &&
                                                            cc.getRpgClass().getName().toLowerCase().contains(className.toLowerCase())))
                                    .filter(c -> raceName == null ||
                                            (c.getRace() != null && c.getRace().getName() != null &&
                                                    c.getRace().getName().toLowerCase().contains(raceName.toLowerCase())))
                                    .limit(limit)
                                    .map(this::characterToSearchResult)
                                    .collect(Collectors.toList());

                            return McpToolRegistry.successResult(Map.of(
                                    "type", "characters",
                                    "count", results.size(),
                                    "results", results
                            ), objectMapper);
                        } catch (Exception e) {
                            return McpToolRegistry.errorResult(e.getMessage());
                        }
                    });
                }
        );
    }

    // ==================== NPC/Monster Search ====================

    private McpServerFeatures.SyncToolSpecification searchNpcsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against NPC names"
                    },
                    "type": {
                        "type": "string",
                        "description": "Filter by creature type (e.g., 'humanoid', 'undead', 'dragon')"
                    },
                    "cr_min": {
                        "type": "string",
                        "description": "Minimum challenge rating"
                    },
                    "cr_max": {
                        "type": "string",
                        "description": "Maximum challenge rating"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_npcs",
                "Search for NPCs and monsters by name, type, or challenge rating",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        String type = McpToolRegistry.getOptionalString(args, "type");
                        String crMin = McpToolRegistry.getOptionalString(args, "cr_min");
                        String crMax = McpToolRegistry.getOptionalString(args, "cr_max");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<NPC> allNpcs = npcRepository.findAll();

                        List<Map<String, Object>> results = allNpcs.stream()
                                .filter(n -> query == null ||
                                        (n.getName() != null && n.getName().toLowerCase().contains(query.toLowerCase())))
                                .filter(n -> type == null ||
                                        (n.getCreatureType() != null && n.getCreatureType().toLowerCase().contains(type.toLowerCase())))
                                .filter(n -> crMin == null || compareCR(n.getChallengeRating(), crMin) >= 0)
                                .filter(n -> crMax == null || compareCR(n.getChallengeRating(), crMax) <= 0)
                                .limit(limit)
                                .map(this::npcToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "npcs",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Item Search ====================

    private McpServerFeatures.SyncToolSpecification searchItemsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against item names"
                    },
                    "item_type": {
                        "type": "string",
                        "description": "Filter by item type: 'weapon', 'armor', 'accessory', or 'item'"
                    },
                    "magical": {
                        "type": "boolean",
                        "description": "Filter for magical items only"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_items",
                "Search for items (weapons, armor, accessories) by name or type",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        String itemType = McpToolRegistry.getOptionalString(args, "item_type");
                        Boolean magical = args.get("magical") != null ? McpToolRegistry.getBoolean(args, "magical", false) : null;
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<Item> allItems = itemRepository.findAllWithBonuses();

                        List<Map<String, Object>> results = allItems.stream()
                                .filter(i -> query == null ||
                                        (i.getName() != null && i.getName().toLowerCase().contains(query.toLowerCase())))
                                .filter(i -> itemType == null || matchesItemType(i, itemType))
                                .filter(i -> magical == null || (magical && i.getBonuses() != null && !i.getBonuses().isEmpty()))
                                .limit(limit)
                                .map(this::itemToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "items",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Feat Search ====================

    private McpServerFeatures.SyncToolSpecification searchFeatsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against feat names or descriptions"
                    },
                    "type": {
                        "type": "string",
                        "description": "Filter by feat type (e.g., 'combat', 'metamagic', 'general')"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_feats",
                "Search for feats by name, description, or type",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        String type = McpToolRegistry.getOptionalString(args, "type");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<Feat> allFeats = featRepository.findAll();

                        List<Map<String, Object>> results = allFeats.stream()
                                .filter(f -> query == null ||
                                        (f.getName() != null && f.getName().toLowerCase().contains(query.toLowerCase())) ||
                                        (f.getDescription() != null && f.getDescription().toLowerCase().contains(query.toLowerCase())))
                                .filter(f -> type == null ||
                                        (f.getType() != null && f.getType().name().toLowerCase().contains(type.toLowerCase())))
                                .limit(limit)
                                .map(this::featToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "feats",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Race Search ====================

    private McpServerFeatures.SyncToolSpecification searchRacesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against race names or descriptions"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_races",
                "Search for playable races by name or description",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<Race> allRaces = raceRepository.findAll();

                        List<Map<String, Object>> results = allRaces.stream()
                                .filter(r -> query == null ||
                                        (r.getName() != null && r.getName().toLowerCase().contains(query.toLowerCase())) ||
                                        (r.getDescription() != null && r.getDescription().toLowerCase().contains(query.toLowerCase())))
                                .limit(limit)
                                .map(this::raceToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "races",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Class Search ====================

    private McpServerFeatures.SyncToolSpecification searchClassesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against class names"
                    },
                    "hit_die": {
                        "type": "string",
                        "description": "Filter by hit die (e.g., 'd6', 'd8', 'd10', 'd12')"
                    },
                    "caster": {
                        "type": "boolean",
                        "description": "Filter for spellcasting classes only"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_classes",
                "Search for character classes by name or features",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        String hitDie = McpToolRegistry.getOptionalString(args, "hit_die");
                        Boolean caster = args.get("caster") != null ? McpToolRegistry.getBoolean(args, "caster", false) : null;
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<RPGClass> allClasses = rpgClassRepository.findAll();

                        List<Map<String, Object>> results = allClasses.stream()
                                .filter(c -> query == null ||
                                        (c.getName() != null && c.getName().toLowerCase().contains(query.toLowerCase())))
                                .filter(c -> hitDie == null || matchesHitDie(c, hitDie))
                                .filter(c -> caster == null || (caster && c.getSpellcastingType() != null &&
                                        c.getSpellcastingType() != SpellCastingType.NONE))
                                .limit(limit)
                                .map(this::classToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "classes",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Class Feature Search ====================

    private McpServerFeatures.SyncToolSpecification searchClassFeaturesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against class feature names or descriptions"
                    },
                    "class_name": {
                        "type": "string",
                        "description": "Filter by class name (e.g., 'fighter', 'wizard')"
                    },
                    "level": {
                        "type": "integer",
                        "description": "Filter by level when the feature is acquired"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_class_features",
                "Search for class features by name, description, class, or level",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        String className = McpToolRegistry.getOptionalString(args, "class_name");
                        Integer level = McpToolRegistry.getOptionalInt(args, "level");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<ClassFeature> allFeatures = classFeatureRepository.findAllWithClasses();

                        List<Map<String, Object>> results = allFeatures.stream()
                                .filter(cf -> query == null ||
                                        (cf.getName() != null && cf.getName().toLowerCase().contains(query.toLowerCase())) ||
                                        (cf.getDescription() != null && cf.getDescription().toLowerCase().contains(query.toLowerCase())))
                                .filter(cf -> className == null ||
                                        (cf.getRpgClass() != null && cf.getRpgClass().getName() != null &&
                                                cf.getRpgClass().getName().toLowerCase().contains(className.toLowerCase())))
                                .filter(cf -> level == null || cf.getLevel() == level)
                                .limit(limit)
                                .map(this::classFeatureToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "class_features",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Buff Search ====================

    private McpServerFeatures.SyncToolSpecification searchBuffsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against buff names or descriptions"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_buffs",
                "Search for buffs/conditions by name or description",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<Buff> allBuffs = buffRepository.findAll();

                        List<Map<String, Object>> results = allBuffs.stream()
                                .filter(b -> query == null ||
                                        (b.getName() != null && b.getName().toLowerCase().contains(query.toLowerCase())) ||
                                        (b.getDescription() != null && b.getDescription().toLowerCase().contains(query.toLowerCase())))
                                .limit(limit)
                                .map(this::buffToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "buffs",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Journal Entry Search ====================

    private McpServerFeatures.SyncToolSpecification searchJournalEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match against journal entry titles or content"
                    },
                    "act_id": {
                        "type": "integer",
                        "description": "Filter by act ID"
                    },
                    "entry_type": {
                        "type": "string",
                        "description": "Filter by entry type (GENERAL, CHARACTER_BACKGROUND, NPC_BACKGROUND, SESSION_NOTES, QUEST, NPC_NOTES, LOCATION)"
                    },
                    "limit": {
                        "type": "integer",
                        "description": "Maximum results to return (default 20)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "search_journal_entries",
                "Search for journal entries by title, content, or type",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = McpToolRegistry.getOptionalString(args, "query");
                        Long actId = McpToolRegistry.getOptionalLong(args, "act_id");
                        String entryType = McpToolRegistry.getOptionalString(args, "entry_type");
                        int limit = McpToolRegistry.getOptionalInt(args, "limit") != null ? McpToolRegistry.getOptionalInt(args, "limit") : 20;

                        List<JournalEntry> allEntries = journalEntryRepository.findAll();

                        List<Map<String, Object>> results = allEntries.stream()
                                .filter(e -> query == null ||
                                        (e.getTitle() != null && e.getTitle().toLowerCase().contains(query.toLowerCase())) ||
                                        (e.getContent() != null && e.getContent().toLowerCase().contains(query.toLowerCase())))
                                .filter(e -> actId == null ||
                                        (e.getActId() != null && e.getActId().equals(actId)))
                                .filter(e -> entryType == null ||
                                        (e.getEntryType() != null && e.getEntryType().name().toLowerCase().contains(entryType.toLowerCase())))
                                .limit(limit)
                                .map(this::journalEntryToSearchResult)
                                .collect(Collectors.toList());

                        return McpToolRegistry.successResult(Map.of(
                                "type", "journal_entries",
                                "count", results.size(),
                                "results", results
                        ), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== Global Search ====================

    private McpServerFeatures.SyncToolSpecification globalSearchTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to match across all entity types"
                    },
                    "types": {
                        "type": "array",
                        "items": {"type": "string"},
                        "description": "Entity types to search (characters, npcs, items, spells, feats, races, classes, buffs, journal_entries). If empty, searches all."
                    },
                    "limit_per_type": {
                        "type": "integer",
                        "description": "Maximum results per entity type (default 5)"
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool(
                "global_search",
                "Search across all entity types simultaneously",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    return transactionTemplate.execute(status -> {
                        try {
                            String query = McpToolRegistry.getRequiredString(args, "query");
                            int limitPerType = McpToolRegistry.getOptionalInt(args, "limit_per_type") != null ? McpToolRegistry.getOptionalInt(args, "limit_per_type") : 5;

                            @SuppressWarnings("unchecked")
                            List<Object> typesList = (List<Object>) args.get("types");
                            Set<String> types = new HashSet<>();
                            if (typesList != null && !typesList.isEmpty()) {
                                for (Object t : typesList) {
                                    types.add(t.toString().toLowerCase());
                                }
                            } else {
                                // Search all types by default
                                types.addAll(List.of("characters", "npcs", "items", "spells", "feats",
                                        "races", "classes", "buffs", "journal_entries"));
                            }

                            Map<String, Object> allResults = new LinkedHashMap<>();
                            int totalCount = 0;

                            // Search each requested type
                            if (types.contains("characters")) {
                                List<Map<String, Object>> chars = characterRepository.findAll().stream()
                                        .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::characterToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("characters", chars);
                                totalCount += chars.size();
                            }

                            if (types.contains("npcs")) {
                                List<Map<String, Object>> npcs = npcRepository.findAll().stream()
                                        .filter(n -> n.getName() != null && n.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::npcToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("npcs", npcs);
                                totalCount += npcs.size();
                            }

                            if (types.contains("items")) {
                                List<Map<String, Object>> items = itemRepository.findAll().stream()
                                        .filter(i -> i.getName() != null && i.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::itemToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("items", items);
                                totalCount += items.size();
                            }

                            if (types.contains("spells")) {
                                List<Map<String, Object>> spells = spellRepository.findAll().stream()
                                        .filter(s -> s.getName() != null && s.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::spellToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("spells", spells);
                                totalCount += spells.size();
                            }

                            if (types.contains("feats")) {
                                List<Map<String, Object>> feats = featRepository.findAll().stream()
                                        .filter(f -> f.getName() != null && f.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::featToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("feats", feats);
                                totalCount += feats.size();
                            }

                            if (types.contains("races")) {
                                List<Map<String, Object>> races = raceRepository.findAll().stream()
                                        .filter(r -> r.getName() != null && r.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::raceToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("races", races);
                                totalCount += races.size();
                            }

                            if (types.contains("classes")) {
                                List<Map<String, Object>> classes = rpgClassRepository.findAll().stream()
                                        .filter(c -> c.getName() != null && c.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::classToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("classes", classes);
                                totalCount += classes.size();
                            }

                            if (types.contains("buffs")) {
                                List<Map<String, Object>> buffs = buffRepository.findAll().stream()
                                        .filter(b -> b.getName() != null && b.getName().toLowerCase().contains(query.toLowerCase()))
                                        .limit(limitPerType)
                                        .map(this::buffToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("buffs", buffs);
                                totalCount += buffs.size();
                            }

                            if (types.contains("journal_entries")) {
                                List<Map<String, Object>> entries = journalEntryRepository.findAll().stream()
                                        .filter(e -> (e.getTitle() != null && e.getTitle().toLowerCase().contains(query.toLowerCase())) ||
                                                (e.getContent() != null && e.getContent().toLowerCase().contains(query.toLowerCase())))
                                        .limit(limitPerType)
                                        .map(this::journalEntryToSearchResult)
                                        .collect(Collectors.toList());
                                allResults.put("journal_entries", entries);
                                totalCount += entries.size();
                            }

                            Map<String, Object> result = new LinkedHashMap<>();
                            result.put("query", query);
                            result.put("total_count", totalCount);
                            result.put("results", allResults);

                            return McpToolRegistry.successResult(result, objectMapper);
                        } catch (Exception e) {
                            return McpToolRegistry.errorResult(e.getMessage());
                        }
                    });
                }
        );
    }

    // ==================== Helper Methods ====================

    private Map<String, Object> characterToSearchResult(RPGCharacter c) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", c.getId());
        result.put("name", c.getName());
        result.put("race", c.getRace() != null ? c.getRace().getName() : null);
        result.put("classes", c.getCharacterClasses().stream()
                .map(cc -> cc.getRpgClass() != null ? cc.getRpgClass().getName() + " " + cc.getLevel() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));
        result.put("alignment", c.getAlignment() != null ? c.getAlignment().toString() : null);
        return result;
    }

    private Map<String, Object> npcToSearchResult(NPC n) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", n.getId());
        result.put("name", n.getName());
        result.put("type", n.getCreatureType());
        result.put("cr", n.getChallengeRating());
        result.put("size", n.getSize());
        result.put("alignment", n.getAlignment());
        return result;
    }

    private Map<String, Object> itemToSearchResult(Item i) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", i.getId());
        result.put("name", i.getName());
        result.put("type", i.getClass().getSimpleName());
        result.put("magical", i.getBonuses() != null && !i.getBonuses().isEmpty());
        result.put("value", i.getItemValue());
        result.put("weight", i.getWeight());
        return result;
    }

    private Map<String, Object> spellToSearchResult(Spell s) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", s.getId());
        result.put("name", s.getName());
        result.put("level", s.getLevel());
        result.put("school", s.getSchool());
        result.put("casting_time", s.getCastingTime());
        result.put("range", s.getRange());
        return result;
    }

    private Map<String, Object> featToSearchResult(Feat f) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", f.getId());
        result.put("name", f.getName());
        result.put("type", f.getType());
        result.put("prerequisites", f.getPrerequisites());
        result.put("has_prerequisite_feat", f.getPrerequisiteFeat() != null);
        return result;
    }

    private Map<String, Object> raceToSearchResult(Race r) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", r.getId());
        result.put("name", r.getName());
        result.put("description", r.getDescription() != null && r.getDescription().length() > 100
                ? r.getDescription().substring(0, 100) + "..." : r.getDescription());
        result.put("speed", r.getSpeed());
        result.put("bonus_count", r.getBonuses() != null ? r.getBonuses().size() : 0);
        return result;
    }

    private Map<String, Object> classToSearchResult(RPGClass c) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", c.getId());
        result.put("name", c.getName());
        result.put("hit_die", c.getHitDice() != null ? "d" + c.getHitDice().getType().getSides() : null);
        result.put("bab_progression", c.getBaseAttackBonusProgression() != null ? c.getBaseAttackBonusProgression().toString() : null);
        result.put("caster", c.getSpellcastingType() != null &&
                c.getSpellcastingType() != SpellCastingType.NONE);
        result.put("skill_points", c.getSkillPointsPerLevel());
        return result;
    }

    private Map<String, Object> classFeatureToSearchResult(ClassFeature cf) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", cf.getId());
        result.put("name", cf.getName());
        result.put("class", cf.getRpgClass() != null ? cf.getRpgClass().getName() : null);
        result.put("level", cf.getLevel());
        result.put("enabled", cf.isEnabled());
        result.put("description", cf.getDescription() != null && cf.getDescription().length() > 100
                ? cf.getDescription().substring(0, 100) + "..." : cf.getDescription());
        return result;
    }

    private Map<String, Object> buffToSearchResult(Buff b) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", b.getId());
        result.put("name", b.getName());
        result.put("description", b.getDescription());
        result.put("duration", b.getDuration());
        result.put("effect_count", b.getEffects() != null ? b.getEffects().size() : 0);
        return result;
    }

    private Map<String, Object> journalEntryToSearchResult(JournalEntry e) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", e.getId());
        result.put("title", e.getTitle());
        result.put("entry_type", e.getEntryType() != null ? e.getEntryType().name() : null);
        result.put("act_id", e.getActId());
        result.put("character_id", e.getCharacterId());
        result.put("npc_id", e.getNpcId());
        // Truncate content preview
        String content = e.getContent();
        if (content != null && content.length() > 100) {
            content = content.substring(0, 100) + "...";
        }
        result.put("content_preview", content);
        return result;
    }

    // Helper to compare challenge ratings
    private int compareCR(String cr1, String cr2) {
        if (cr1 == null || cr2 == null) return 0;
        try {
            double d1 = parseCR(cr1);
            double d2 = parseCR(cr2);
            return Double.compare(d1, d2);
        } catch (Exception e) {
            return 0;
        }
    }

    private double parseCR(String cr) {
        if (cr == null) return 0;
        cr = cr.trim();
        if (cr.contains("/")) {
            String[] parts = cr.split("/");
            return Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]);
        }
        return Double.parseDouble(cr);
    }

    private boolean matchesItemType(Item item, String type) {
        String className = item.getClass().getSimpleName().toLowerCase();
        return className.contains(type.toLowerCase());
    }

    private boolean matchesHitDie(RPGClass c, String hitDie) {
        if (c.getHitDice() == null) return false;
        String actual = "d" + c.getHitDice().getType().getSides();
        return actual.equalsIgnoreCase(hitDie.trim());
    }

    private boolean spellAvailableToClass(Spell spell, String className) {
        // Check if spell name or description mentions the class
        // This is a simplified check - actual spell lists would need proper mapping
        if (spell.getDescription() != null && spell.getDescription().toLowerCase().contains(className.toLowerCase())) {
            return true;
        }
        return false;
    }
}
