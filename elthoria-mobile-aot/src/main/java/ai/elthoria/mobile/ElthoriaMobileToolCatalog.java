package ai.elthoria.mobile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Self-describing canonical tool catalog for {@link ElthoriaMobileEngine}.
 *
 * <p>Provides OpenAI/MCP-compatible JSON schemas for every embedded mobile-AOT RPC so Android,
 * iOS, and local 1.5B–4B models can discover and invoke every tool dynamically via
 * {@code tools.list}, {@code tools.search} ({@code mcp_tool_search}), and {@code tools.call}
 * ({@code mcp_tool_call}) without hardcoding stale schemas in mobile clients.
 */
final class ElthoriaMobileToolCatalog {

    record ToolDef(
            String name,
            String category,
            String description,
            Map<String, Object> parameters
    ) {
        Map<String, Object> toOpenAiTool() {
            Map<String, Object> fn = new LinkedHashMap<>();
            fn.put("name", name);
            fn.put("description", description);
            fn.put("parameters", parameters);
            Map<String, Object> wrapper = new LinkedHashMap<>();
            wrapper.put("type", "function");
            wrapper.put("function", fn);
            return wrapper;
        }

        Map<String, Object> toCatalogEntry() {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", name);
            entry.put("category", category);
            entry.put("description", description);
            entry.put("inputSchema", parameters);
            return entry;
        }
    }

    private static final List<ToolDef> TOOLS = buildCatalog();

    private ElthoriaMobileToolCatalog() {}

    static List<ToolDef> all() {
        return TOOLS;
    }

    static List<String> allMethodNames() {
        return TOOLS.stream().map(ToolDef::name).toList();
    }

    static List<Map<String, Object>> toCatalogEntries() {
        return TOOLS.stream().map(ToolDef::toCatalogEntry).toList();
    }

    static List<Map<String, Object>> search(String query, String categoryFilter, int limit) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String normalizedCategory = categoryFilter == null ? "" : categoryFilter.trim().toLowerCase(Locale.ROOT);
        String[] terms = normalizedQuery.isEmpty() ? new String[0] : normalizedQuery.split("\\s+");

        record Scored(ToolDef tool, int score) {}
        List<Scored> scored = new ArrayList<>();
        for (ToolDef t : TOOLS) {
            if (!normalizedCategory.isEmpty() && !t.category().equalsIgnoreCase(normalizedCategory)) {
                continue;
            }
            if (terms.length == 0) {
                scored.add(new Scored(t, 1));
                continue;
            }
            String haystackName = t.name().toLowerCase(Locale.ROOT);
            String haystackCat = t.category().toLowerCase(Locale.ROOT);
            String haystackDesc = t.description().toLowerCase(Locale.ROOT);
            int score = 0;
            for (String term : terms) {
                if (term.isEmpty()) continue;
                if (haystackName.equals(term)) score += 20;
                else if (haystackName.contains(term)) score += 10;
                if (haystackCat.contains(term)) score += 6;
                if (haystackDesc.contains(term)) score += 3;
            }
            if (score > 0) {
                scored.add(new Scored(t, score));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed().thenComparing(s -> s.tool().name()));
        int capped = Math.max(1, Math.min(50, limit));
        return scored.stream().limit(capped).map(s -> s.tool().toCatalogEntry()).toList();
    }

    private static Map<String, Object> schema(List<String> required, Object... propTriples) {
        Map<String, Object> props = new LinkedHashMap<>();
        for (int i = 0; i + 2 < propTriples.length; i += 3) {
            String key = (String) propTriples[i];
            String type = (String) propTriples[i + 1];
            String desc = (String) propTriples[i + 2];
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("type", type);
            p.put("description", desc);
            props.put(key, p);
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("type", "object");
        root.put("properties", props);
        if (required != null && !required.isEmpty()) {
            root.put("required", required);
        }
        return root;
    }

    private static List<ToolDef> buildCatalog() {
        List<ToolDef> list = new ArrayList<>();
        // Discovery & Runtime
        list.add(new ToolDef("harness.info", "system",
                "Inspect embedded Elthoria mobile AOT harness version, data directory, worlds, and all supported methods.",
                schema(List.of())));
        list.add(new ToolDef("tools.list", "system",
                "List all embedded Elthoria mobile AOT tools and their JSON parameter schemas.",
                schema(List.of(), "category", "string", "Optional category filter (world, graph, bot, combat, oracle, dice, board, system)")));
        list.add(new ToolDef("tools.search", "system",
                "Search embedded Elthoria tools by keyword or category (also aliased as mcp_tool_search).",
                schema(List.of("query"),
                        "query", "string", "Keyword search query (e.g. 'oracle', 'board mini', 'faction', 'dice')",
                        "category", "string", "Optional category filter",
                        "limit", "integer", "Max results to return (default 8)")));
        list.add(new ToolDef("tools.call", "system",
                "Invoke any embedded Elthoria tool by canonical name and JSON arguments (also aliased as mcp_tool_call).",
                schema(List.of("name"),
                        "name", "string", "Exact canonical tool name from tools.search / tools.list",
                        "arguments", "object", "JSON arguments object for the target tool")));

        // World Simulation
        list.add(new ToolDef("world.create", "world",
                "Create a persistent Elthoria campaign world with seed, factions, polities, and Kompile knowledge graph.",
                schema(List.of(),
                        "worldId", "string", "World identifier",
                        "seed", "string", "Deterministic generation seed",
                        "name", "string", "Optional display name")));
        list.add(new ToolDef("world.list", "world",
                "List all persisted Elthoria campaign worlds stored on device.",
                schema(List.of())));
        list.add(new ToolDef("world.overview", "world",
                "Get full overview of a campaign world including current week, regions, factions, polities, and agents (alias: world.get).",
                schema(List.of("worldId"), "worldId", "string", "World identifier")));
        list.add(new ToolDef("world.delete", "world",
                "Delete a persisted campaign world and its event delta log.",
                schema(List.of("worldId"), "worldId", "string", "World identifier")));
        list.add(new ToolDef("world.advance", "world",
                "Advance the living world simulation by weeks or days and return emergent world events and optional .kgraph archive.",
                schema(List.of("worldId"),
                        "worldId", "string", "World identifier",
                        "weeks", "integer", "Number of weeks to advance (default 1)",
                        "days", "integer", "Optional days to advance (converted to weeks if weeks omitted)",
                        "exportKgraph", "boolean", "Export snapshot .kgraph archive after advancing")));
        list.add(new ToolDef("world.entity.add", "world",
                "Add a region, faction, polity, settlement, or agent entity to the living world.",
                schema(List.of("worldId", "kind", "name"),
                        "worldId", "string", "World identifier",
                        "kind", "string", "Entity kind: region, faction, agent, settlement, location, or polity",
                        "name", "string", "Entity display name",
                        "role", "string", "Optional agent role (e.g. FACTION_HEAD, SCOUT, MERCHANT)",
                        "regionId", "string", "Optional parent region ID",
                        "factionId", "string", "Optional parent faction ID")));
        list.add(new ToolDef("world.entity.update", "world",
                "Update attributes of an existing world entity.",
                schema(List.of("worldId", "kind", "entityId"),
                        "worldId", "string", "World identifier",
                        "kind", "string", "Entity kind",
                        "entityId", "string", "Target entity ID",
                        "name", "string", "Updated display name")));
        list.add(new ToolDef("world.entity.remove", "world",
                "Remove an entity from the living world simulation.",
                schema(List.of("worldId", "kind", "entityId"),
                        "worldId", "string", "World identifier",
                        "kind", "string", "Entity kind",
                        "entityId", "string", "Target entity ID")));
        list.add(new ToolDef("world.lore.preview", "world",
                "Preview lore intake compilation and constraint validation against the current world before committing.",
                schema(List.of("worldId", "loreText"),
                        "worldId", "string", "World identifier",
                        "loreText", "string", "Prose lore snippet to compile and validate")));
        list.add(new ToolDef("world.health", "world",
                "Run OWL-RL + Louvain/Brandes world-building graph diagnostics, entity counts, and tension metrics.",
                schema(List.of("worldId"), "worldId", "string", "World identifier")));
        list.add(new ToolDef("world.discover_relations", "world",
                "Discover latent entity relations and faction bridges across the world knowledge graph.",
                schema(List.of("worldId"), "worldId", "string", "World identifier")));
        list.add(new ToolDef("world.entity.admission", "world",
                "Check whether a proposed entity should REUSE an existing canonical entity or CREATE a new one.",
                schema(List.of("worldId", "candidateName"),
                        "worldId", "string", "World identifier",
                        "candidateName", "string", "Candidate entity name",
                        "entityKind", "string", "Entity kind (agent, faction, region, etc.)")));
        list.add(new ToolDef("world.entity.impact", "world",
                "Preview structural graph impact of adding, modifying, or removing a world entity.",
                schema(List.of("worldId", "entityId"),
                        "worldId", "string", "World identifier",
                        "entityId", "string", "Entity ID to analyze")));

        // Kompile Live Graph Reasoning
        list.add(new ToolDef("graph.query", "graph",
                "Query Elthoria's live Kompile GraphQueryEngine across entities, paths, factions, and quantitative SCENARIO interventions.",
                schema(List.of("worldId"),
                        "worldId", "string", "World identifier",
                        "query", "string", "Natural or structural graph query",
                        "intent", "string", "Optional query intent (STRUCTURE, PATH, SCENARIO, NEIGHBORHOOD)",
                        "targetMetricLabel", "string", "Optional target metric for SCENARIO analysis",
                        "interventions", "object", "Optional map of metric interventions")));

        // Bot / NPC World-State Hooks
        list.add(new ToolDef("bot.observe", "bot",
                "Submit a grounded NPC or player-bot world observation for entity resolution, conflict fusion, and optional delta commit.",
                schema(List.of("worldId", "claimSummary"),
                        "worldId", "string", "World identifier",
                        "botId", "string", "Bot or observer ID",
                        "observerEntityId", "string", "Observer entity ID",
                        "subjectName", "string", "Subject entity name",
                        "subjectKind", "string", "Subject entity kind",
                        "claimSummary", "string", "Observed claim or event summary",
                        "truthScore", "number", "Truth confidence 0..1",
                        "sourceReliability", "number", "Source reliability 0..1",
                        "commitToState", "boolean", "Whether to commit accepted observation to world state")));
        list.add(new ToolDef("bot.evaluate_action", "bot",
                "Evaluate a candidate NPC/bot action through epistemic visibility gates and QE QBAF plausibility scoring.",
                schema(List.of("worldId", "actionLabel"),
                        "worldId", "string", "World identifier",
                        "botId", "string", "Bot ID",
                        "actorEntityId", "string", "Acting entity ID",
                        "targetEntityId", "string", "Target entity ID",
                        "actionGene", "string", "Action archetype gene",
                        "actionLabel", "string", "Human-readable action description")));
        list.add(new ToolDef("bot.delta", "bot",
                "Read incremental epistemically-scoped world delta events since a cursor ID.",
                schema(List.of("worldId"),
                        "worldId", "string", "World identifier",
                        "sinceId", "integer", "Last seen event ID (default 0)",
                        "observerEntityId", "string", "Optional observer entity ID for epistemic filtering",
                        "limit", "integer", "Max entries to return (default 50)")));

        // Rules, Combat, Dice & Solo Oracle
        list.add(new ToolDef("combat.recommend", "combat",
                "Evaluate candidate tactical combat actions via QE QBAF argumentation and return the recommended action.",
                schema(List.of("candidates"),
                        "candidates", "array", "Array of candidate actions [{id, label, expectedDamage, controlValue, allyProtection, exposureRisk, successProbability}]",
                        "context", "object", "Optional tactical weights {aggression, protectiveness, riskTolerance, resourceAbundance}")));
        list.add(new ToolDef("oracle.fate_check", "oracle",
                "Consult the Mythic-style solo/co-op RPG Fate Chart with odds and chaos factor (1..9), returning YES/NO, exceptional bands, and random-event triggers.",
                schema(List.of("question"),
                        "question", "string", "Yes/no GM oracle question",
                        "likelihood", "string", "Odds: Impossible, Nearly Impossible, Very Unlikely, Unlikely, 50/50, Likely, Very Likely, Nearly Certain, Certain",
                        "chaosFactor", "integer", "Chaos factor 1..9 (default 5)",
                        "roll", "integer", "Optional explicit d100 roll (1..100) for deterministic replay")));
        list.add(new ToolDef("dice.roll", "dice",
                "Roll standard tabletop dice expressions (e.g. '1d20+5', '2d6+3', '4d6kh3', '2d20kh1', '1d100') with individual die breakdown.",
                schema(List.of("expression"),
                        "expression", "string", "Dice notation such as 1d20+5, 2d6+3, 4d6kh3, 2d20kl1",
                        "label", "string", "Optional check or roll label (e.g. 'Perception check')",
                        "seed", "integer", "Optional deterministic RNG seed")));

        // 5-ft Square Tabletop / VTT Board Vision
        list.add(new ToolDef("board.create", "board",
                "Create a 5-ft = 1 square tactical battlemap board with optional linked worldId and initial subjects.",
                schema(List.of("boardId"),
                        "boardId", "string", "Board identifier",
                        "width", "integer", "Grid width in 5-ft squares (default 12)",
                        "height", "integer", "Grid height in 5-ft squares (default 12)",
                        "worldId", "string", "Optional worldId for world-sim synchronization",
                        "subjects", "array", "Optional initial tokens [{id, kind, name, x, y, speedFeet}]")));
        list.add(new ToolDef("board.get", "board",
                "Read current 5-ft square battlemap state, calibration, registered miniatures, and token coordinates (alias: board.state).",
                schema(List.of("boardId"), "boardId", "string", "Board identifier")));
        list.add(new ToolDef("board.calibrate", "board",
                "Calibrate a physical tabletop or VTT battlemap homography on a 5-ft = 1 square grid using 4 board corners.",
                schema(List.of("boardId"),
                        "boardId", "string", "Board identifier",
                        "sourceKind", "string", "Camera/source kind (MOBILE_PHONE, WEBCAM, VTT_SCREEN)",
                        "feetPerCell", "number", "Feet per grid square (default 5)",
                        "corners", "array", "4 pixel corner points [{x,y}, ...] in clockwise order")));
        list.add(new ToolDef("board.mini.register", "board",
                "Register a physical miniature or VTT token's visual traits and link it to a board subject / world entity (alias: board.register_mini).",
                schema(List.of("boardId", "miniId"),
                        "boardId", "string", "Board identifier",
                        "miniId", "string", "Miniature identifier",
                        "subjectId", "string", "Board subject/character ID",
                        "name", "string", "Character or monster display name",
                        "baseColor", "string", "Miniature base color",
                        "baseTag", "string", "Short visual tag or label",
                        "appearance", "string", "Visual appearance description for VLM matching",
                        "worldSimEntityId", "string", "Optional world-sim entity ID")));
        list.add(new ToolDef("board.mini.list", "board",
                "List all registered miniatures and visual descriptors on a battlemap board.",
                schema(List.of("boardId"), "boardId", "string", "Board identifier")));
        list.add(new ToolDef("board.observe", "board",
                "Submit observed miniature positions (pixel or grid coordinates from VLM/camera/manual input) to compute 5-ft movement deltas and combat legality.",
                schema(List.of("boardId"),
                        "boardId", "string", "Board identifier",
                        "mode", "string", "COMBAT or ROLEPLAY",
                        "playerUtterance", "string", "Optional spoken player intent",
                        "occupants", "array", "Observed miniatures [{pixelX, pixelY, baseTag, miniId, col, row, confidence}]")));
        list.add(new ToolDef("board.commit", "board",
                "Commit a pending board movement proposal and optionally sync the move into the world simulation delta log.",
                schema(List.of("boardId", "proposalId"),
                        "boardId", "string", "Board identifier",
                        "proposalId", "string", "Proposal ID returned by board.observe",
                        "syncWorldSim", "boolean", "Commit movement claims into world simulation")));
        list.add(new ToolDef("board.session_log", "board",
                "Read the persisted battlemap movement and commit log for session recaps.",
                schema(List.of("boardId"), "boardId", "string", "Board identifier")));
        list.add(new ToolDef("board.generate", "board",
                "Procedurally generate a playable 5-ft tactical battlemap (dungeon, cave, tavern, wilderness, ruins) with rooms, walls, doors, fog of war, and starter tokens.",
                schema(List.of(),
                        "boardId", "string", "Optional board identifier",
                        "biome", "string", "Map biome: dungeon, cave, tavern, wilderness, ruins",
                        "width", "integer", "Width in 5-ft squares (default 16)",
                        "height", "integer", "Height in 5-ft squares (default 12)",
                        "fogOfWarEnabled", "boolean", "Enable fog of war shroud")));
        list.add(new ToolDef("board.list", "board",
                "List all persisted tactical battlemaps stored on device.",
                schema(List.of())));
        list.add(new ToolDef("board.move_token", "board",
                "Move a token on a 5-ft tactical battlemap with Pathfinder 5/10/5 distance validation and fog reveal.",
                schema(List.of("boardId", "subjectId", "x", "y"),
                        "boardId", "string", "Board identifier",
                        "subjectId", "string", "Token subject ID",
                        "x", "integer", "Target column (0-based)",
                        "y", "integer", "Target row (0-based)")));
        list.add(new ToolDef("board.toggle_fog", "board",
                "Toggle Fog of War shroud on a tactical battlemap or reveal a vision radius around a cell.",
                schema(List.of("boardId"),
                        "boardId", "string", "Board identifier",
                        "enabled", "boolean", "Optional explicit enabled state",
                        "revealX", "integer", "Optional X coordinate to reveal around",
                        "revealY", "integer", "Optional Y coordinate to reveal around")));

        // Hex World Atlas
        list.add(new ToolDef("hex_map.generate", "map",
                "Procedurally generate a regional fantasy Hex World Atlas with biomes, settlements, POIs, regions, and factions.",
                schema(List.of(),
                        "mapId", "string", "Optional map identifier",
                        "title", "string", "World map title",
                        "campaign", "string", "Campaign name",
                        "width", "integer", "Width in hexes (default 14)",
                        "height", "integer", "Height in hexes (default 10)",
                        "seed", "integer", "Optional deterministic seed")));
        list.add(new ToolDef("hex_map.get", "map",
                "Load a persisted Hex World Atlas including all hex tiles, terrains, POIs, and explored flags.",
                schema(List.of(), "mapId", "string", "Optional map identifier (defaults to latest)")));
        list.add(new ToolDef("hex_map.list", "map",
                "List all persisted Hex World Atlas maps on device.",
                schema(List.of())));
        list.add(new ToolDef("hex_map.update_hex", "map",
                "Update terrain, name, description, POI, explored state, or linked tactical boardId of a specific hex.",
                schema(List.of("mapId", "q", "r"),
                        "mapId", "string", "Map identifier",
                        "q", "integer", "Hex column",
                        "r", "integer", "Hex row",
                        "terrain", "string", "Terrain biome (PLAINS, FOREST, HILLS, MOUNTAIN, SWAMP, DESERT, OCEAN, COAST, TUNDRA)",
                        "name", "string", "Location display name",
                        "description", "string", "Location lore/notes",
                        "explored", "boolean", "Whether party explored this hex",
                        "linkedBoardId", "string", "Linked tactical battlemap boardId")));

        // Hero Vitality, Combat Tracker & Unified Play Dashboard
        list.add(new ToolDef("hero.upsert", "hero",
                "Create or update the active Pathfinder 1e hero sheet (name, ancestry, class, level, HP, AC, speed).",
                schema(List.of(),
                        "name", "string", "Hero name",
                        "ancestry", "string", "Hero ancestry/race",
                        "className", "string", "Hero class",
                        "level", "integer", "Hero level (1-20)",
                        "currentHp", "integer", "Current HP",
                        "maxHp", "integer", "Max HP",
                        "ac", "integer", "Armor Class")));
        list.add(new ToolDef("hero.get", "hero",
                "Read the active Pathfinder 1e hero vitality sheet.",
                schema(List.of())));
        list.add(new ToolDef("hero.hp", "hero",
                "Adjust active hero HP by a delta (damage/healing) or set currentHp explicitly.",
                schema(List.of(),
                        "delta", "integer", "HP delta (negative for damage, positive for healing)",
                        "currentHp", "integer", "Explicit new HP value")));
        list.add(new ToolDef("combat.start", "combat",
                "Start an active Pathfinder 1e combat encounter with sorted initiative order.",
                schema(List.of(),
                        "encounterName", "string", "Encounter title",
                        "combatants", "array", "Optional combatants [{id, name, initiative, currentHp, maxHp, ac, player}]")));
        list.add(new ToolDef("combat.next_turn", "combat",
                "Advance the active combat tracker to the next initiative turn (and increment round when wrapping).",
                schema(List.of())));
        list.add(new ToolDef("combat.end", "combat",
                "End the active combat encounter and return to exploration pace.",
                schema(List.of())));
        list.add(new ToolDef("combat.status", "combat",
                "Read current combat round, turn, and sorted initiative tracker.",
                schema(List.of())));
        list.add(new ToolDef("play.dashboard", "system",
                "Read unified kompile.dashboard.v1 play state (campaign, hero vitality, world week/scene, combat tracker, active maps).",
                schema(List.of(), "worldId", "string", "Optional active worldId")));

        return List.copyOf(list);
    }
}
