package ai.elthoria.mcp;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.models.Game;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.HexLocation;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.models.dto.ProceduralExplorationRequest;
import ai.elthoria.models.dto.ProceduralExplorationResponse;
import ai.elthoria.models.dto.SavedGridDTO;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.repositories.HexLocationRepository;
import ai.elthoria.services.GridService;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.ProceduralExplorationService;
import ai.elthoria.services.SavedGridService;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP Tools for AI GM encounter generation and hex map manipulation.
 *
 * Bridges the AI GM chat with the hex campaign map and tactical grid systems.
 * Provides tools to:
 * - Generate complete encounters (grid + NPCs + narrative) for hex locations
 * - Update hex terrain and location metadata on the campaign map
 * - Link tactical grids to hex coordinates
 */
@Component
public class EncounterGenerationMcpTools {

    private static final Logger log = LoggerFactory.getLogger(EncounterGenerationMcpTools.class);

    @Autowired
    private ProceduralExplorationService proceduralExplorationService;

    @Autowired
    private GridService gridService;

    @Autowired
    private SavedGridService savedGridService;

    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;

    @Autowired
    private HexCampaignMapService hexCampaignMapService;

    @Autowired
    private HexWorldGeneratorService worldGeneratorService;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpMutationNotifier mutationNotifier;

    @Autowired
    private HexLocationRepository hexLocationRepository;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                generateEncounterForHexTool(),
                updateHexTerrainTool(),
                updateHexLocationDataTool(),
                linkGridToHexTool(),
                generateWorldMapTool(),
                getHexMapAntlrTextTool(),
                getGridAntlrTextTool()
        );
    }

    // ===== Generate Encounter for Hex =====

    private McpServerFeatures.SyncToolSpecification generateEncounterForHexTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "ID of the hex campaign map to update"
                    },
                    "hex_x": {
                        "type": "integer",
                        "description": "X coordinate of the target hex"
                    },
                    "hex_y": {
                        "type": "integer",
                        "description": "Y coordinate of the target hex"
                    },
                    "terrain_type": {
                        "type": "string",
                        "description": "Terrain type of the hex (plains, forest, mountain, desert, swamp, cave, dungeon, urban, ruins, jungle, hills, arctic, coastal, etc.)"
                    },
                    "climate": {
                        "type": "string",
                        "description": "Climate (temperate, tropical, arctic, arid, etc.)"
                    },
                    "danger_level": {
                        "type": "integer",
                        "description": "Danger level 1-10 (influences encounter difficulty)",
                        "minimum": 1,
                        "maximum": 10
                    },
                    "difficulty": {
                        "type": "string",
                        "enum": ["easy", "medium", "hard", "deadly"],
                        "description": "Desired encounter difficulty"
                    },
                    "encounter_type": {
                        "type": "string",
                        "enum": ["combat", "exploration", "social", "mixed"],
                        "description": "Type of encounter to generate"
                    },
                    "party_size": {
                        "type": "integer",
                        "description": "Number of party members",
                        "minimum": 1,
                        "maximum": 10
                    },
                    "party_level": {
                        "type": "integer",
                        "description": "Average party level",
                        "minimum": 1,
                        "maximum": 20
                    },
                    "poi_type": {
                        "type": "string",
                        "description": "Point of interest type if applicable (cave, temple, tower, ruins, village, etc.)"
                    },
                    "poi_name": {
                        "type": "string",
                        "description": "Name of the point of interest"
                    },
                    "include_traps": {
                        "type": "boolean",
                        "description": "Whether to include traps in the generated grid"
                    },
                    "include_puzzles": {
                        "type": "boolean",
                        "description": "Whether to include puzzles"
                    },
                    "include_loot": {
                        "type": "boolean",
                        "description": "Whether to include loot drops"
                    },
                    "grid_width": {
                        "type": "integer",
                        "description": "Width of the tactical grid (default: auto-sized based on encounter)",
                        "minimum": 10,
                        "maximum": 80
                    },
                    "grid_height": {
                        "type": "integer",
                        "description": "Height of the tactical grid (default: auto-sized based on encounter)",
                        "minimum": 10,
                        "maximum": 80
                    },
                    "save_and_link": {
                        "type": "boolean",
                        "description": "If true, saves the generated grid to the database and links it to the hex. Default: true"
                    },
                    "encounter_name": {
                        "type": "string",
                        "description": "Name for the saved encounter/grid (auto-generated if not provided)"
                    },
                    "story_theme": {
                        "type": "string",
                        "description": "Narrative theme for the encounter (e.g. 'daemonic patrol responding to planar disturbance', 'abandoned Ash-Wing safehouse', 'haunted ancient ruins'). Drives NPC selection, narrative flavor, and grid theming. This is the MOST IMPORTANT parameter for encounter identity — derive it from the premise, location lore, and user prompt."
                    },
                    "creature_types": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Filter NPCs to these creature types from the database (e.g. ['undead', 'fiend', 'humanoid', 'beast', 'aberration', 'dragon', 'construct', 'fey', 'elemental', 'ooze', 'plant', 'outsider', 'vermin', 'magical beast']). Only NPCs matching these types will be considered. Omit to allow any type."
                    },
                    "specific_npc_ids": {
                        "type": "array",
                        "items": { "type": "integer" },
                        "description": "Database IDs of specific existing NPCs to include in the encounter. These NPCs will be rescaled to appropriate CR for the encounter difficulty. Use get_npc or list_npcs to find IDs. Good for recurring villains, known faction members, or themed creatures from the bestiary."
                    },
                    "existing_npc_names": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Names of NPCs already present at this location (from hex metadata or journal context). Included in GM notes for continuity — avoids generating duplicates."
                    },
                    "journal_entries": {
                        "type": "array",
                        "items": {
                            "type": "object",
                            "properties": {
                                "id": { "type": "integer", "description": "Journal entry database ID" },
                                "title": { "type": "string", "description": "Entry title" },
                                "content": { "type": "string", "description": "Entry text (first 200 chars used for LOCATION type, first 100 chars for QUEST/PLOT hooks)" },
                                "entry_type": { "type": "string", "enum": ["LOCATION", "QUEST", "PLOT", "SESSION_NOTES", "NPC_NOTES", "GENERAL"], "description": "Type determines how the entry is used: LOCATION → description, QUEST/PLOT → hooks, others → GM notes" }
                            }
                        },
                        "description": "Relevant journal entries for narrative continuity. LOCATION entries enrich the scene description, QUEST/PLOT entries become encounter hooks, others appear in GM notes. Use search_journal or list_journal_entries to find relevant entries first."
                    }
                },
                "required": ["hex_x", "hex_y", "terrain_type", "party_size", "party_level"]
            }
            """;

        Tool tool = new Tool(
                "generate_encounter_for_hex",
                "Generate 3 TACTICAL GRID proposals for a hex and open a selection dialog in the user's UI. " +
                "WORKFLOW: Call this tool ONCE → 3 encounter variations generated → modal dialog opens → user picks one → grid saved and linked to hex. " +
                "Each proposal card shows: grid stats (biome, WxH, rooms, theme), NPC roster (name, CR, role, quantity), narrative (description, hooks, secrets). " +
                "DO NOT present proposals as text in chat — the dialog handles all selection. Just call the tool and say '3 proposals are ready in the dialog.' " +
                "\n\nNPC SELECTION PRIORITY (the system searches in this order): " +
                "(1) specific_npc_ids — explicit NPCs you choose from the database, rescaled to encounter CR. Use list_npcs or get_npc to find IDs of recurring villains, faction members, or thematic creatures. " +
                "(2) creature_types — filters the NPC database to matching types (e.g. ['undead','fiend'] for a daemon patrol, ['humanoid'] for a village). " +
                "(3) Environment match — terrain_type + climate drives automatic environment-based NPC search. " +
                "(4) Broad CR range — fallback if above didn't find enough NPCs. " +
                "\n\nTHEMING HIERARCHY (follow this when choosing parameters): " +
                "(1) Campaign premise & world lore — set story_theme to the core thematic element (e.g. 'daemonic patrol', 'Ash-Wing safehouse'). " +
                "(2) Location context — set terrain_type, poi_type, poi_name from hex metadata. " +
                "(3) NPCs in the encounter — set creature_types and/or specific_npc_ids to match the theme. " +
                "(4) User prompt — may override everything with a specific request (e.g. 'haunted library with undead scholars'). " +
                "\n\nJOURNAL CONTEXT: Pass relevant journal_entries (use search_journal first) — LOCATION entries enrich the scene description, " +
                "QUEST/PLOT entries become encounter hooks, SESSION_NOTES/NPC_NOTES appear in GM notes. " +
                "\n\nBEFORE CALLING: gather context with get_hex_location_by_coords, search_journal, and list_npcs to find the right creature_types and specific_npc_ids. " +
                "campaign_map_id is needed to auto-link the grid to the hex on the map.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        int hexX = McpToolRegistry.getRequiredInt(args, "hex_x");
                        int hexY = McpToolRegistry.getRequiredInt(args, "hex_y");
                        String terrainType = McpToolRegistry.getRequiredString(args, "terrain_type");
                        int partySize = McpToolRegistry.getRequiredInt(args, "party_size");
                        int partyLevel = McpToolRegistry.getRequiredInt(args, "party_level");

                        String climate = McpToolRegistry.getOptionalString(args, "climate");
                        Integer dangerLevel = McpToolRegistry.getOptionalInt(args, "danger_level");
                        String difficulty = McpToolRegistry.getOptionalString(args, "difficulty");
                        String encounterType = McpToolRegistry.getOptionalString(args, "encounter_type");
                        String poiType = McpToolRegistry.getOptionalString(args, "poi_type");
                        String poiName = McpToolRegistry.getOptionalString(args, "poi_name");
                        Boolean includeTraps = McpToolRegistry.getOptionalBoolean(args, "include_traps");
                        Boolean includePuzzles = McpToolRegistry.getOptionalBoolean(args, "include_puzzles");
                        Boolean includeLoot = McpToolRegistry.getOptionalBoolean(args, "include_loot");
                        Integer gridWidth = McpToolRegistry.getOptionalInt(args, "grid_width");
                        Integer gridHeight = McpToolRegistry.getOptionalInt(args, "grid_height");
                        boolean saveAndLink = McpToolRegistry.getBoolean(args, "save_and_link", true);
                        String encounterName = McpToolRegistry.getOptionalString(args, "encounter_name");
                        Long campaignMapId = McpToolRegistry.getOptionalLong(args, "campaign_map_id");

                        // Theming & NPC context parameters
                        String storyTheme = McpToolRegistry.getOptionalString(args, "story_theme");
                        List<String> creatureTypes = McpToolRegistry.getOptionalStringList(args, "creature_types");
                        List<Long> specificNpcIds = McpToolRegistry.getOptionalLongList(args, "specific_npc_ids");
                        List<String> existingNpcNames = McpToolRegistry.getOptionalStringList(args, "existing_npc_names");

                        // Parse journal entries from the tool args
                        List<ProceduralExplorationRequest.JournalEntryContextDTO> journalEntries = null;
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> rawJournals = (List<Map<String, Object>>) args.get("journal_entries");
                        if (rawJournals != null && !rawJournals.isEmpty()) {
                            journalEntries = new ArrayList<>();
                            for (Map<String, Object> je : rawJournals) {
                                journalEntries.add(ProceduralExplorationRequest.JournalEntryContextDTO.builder()
                                        .id(je.get("id") != null ? ((Number) je.get("id")).longValue() : null)
                                        .title((String) je.get("title"))
                                        .content((String) je.get("content"))
                                        .entryType((String) je.get("entry_type"))
                                        .includeFullContent(true)
                                        .build());
                            }
                        }

                        // Generate 3 proposals with different random seeds for variety.
                        // The user picks one from the frontend dialog; the chosen proposal
                        // is then applied (grid saved + linked to hex) via the REST endpoint.
                        int proposalCount = 3;
                        Random rng = new Random();
                        List<ProceduralExplorationResponse> proposals = new ArrayList<>();
                        for (int i = 0; i < proposalCount; i++) {
                            ProceduralExplorationRequest req = ProceduralExplorationRequest.builder()
                                    .terrainType(terrainType)
                                    .climate(climate != null ? climate : "temperate")
                                    .dangerLevel(dangerLevel != null ? dangerLevel : 5)
                                    .poiType(poiType)
                                    .poiName(poiName)
                                    .partySize(partySize)
                                    .averageLevel(partyLevel)
                                    .desiredDifficulty(difficulty != null ? difficulty : "medium")
                                    .encounterType(encounterType != null ? encounterType : "combat")
                                    .includeTraps(includeTraps != null ? includeTraps : true)
                                    .includePuzzles(includePuzzles != null ? includePuzzles : false)
                                    .includeLoot(includeLoot != null ? includeLoot : true)
                                    .generationMode("full-antlr")
                                    .gridWidth(gridWidth)
                                    .gridHeight(gridHeight)
                                    .hexId(hexX + "," + hexY)
                                    .seed(rng.nextLong() & 0x7FFFFFFFL)
                                    // Theming: story_theme drives grid theme + narrative
                                    .storyMode(storyTheme != null ? "full" : "light")
                                    .storyTheme(storyTheme)
                                    // NPC context: creature type filter, specific NPCs, existing names
                                    .creatureTypes(creatureTypes)
                                    .specificNpcIds(specificNpcIds)
                                    .existingNpcNames(existingNpcNames)
                                    // Journal context for narrative continuity
                                    .journalEntries(journalEntries)
                                    .build();
                            try {
                                proposals.add(proceduralExplorationService.generateEncounter(req));
                            } catch (Exception genEx) {
                                log.warn("Proposal {} generation failed: {}", i, genEx.getMessage());
                            }
                        }

                        if (proposals.isEmpty()) {
                            return McpToolRegistry.errorResult("All 3 proposal generations failed");
                        }

                        // Store proposals in the REST controller's pending map via the proposals endpoint
                        // We call the controller endpoint internally to reuse the same storage + apply logic.
                        String proposalSetId = UUID.randomUUID().toString();
                        pendingProposals.put(proposalSetId, new PendingProposalSet(
                                proposals, System.currentTimeMillis(), campaignMapId, hexX, hexY, encounterName));

                        // Build summaries for each proposal
                        List<Map<String, Object>> summaries = new ArrayList<>();
                        for (int i = 0; i < proposals.size(); i++) {
                            summaries.add(buildProposalSummary(i, proposals.get(i)));
                        }

                        // Push STOMP notification so the frontend opens the proposal picker dialog
                        mutationNotifier.notifyHexProposals(
                                proposalSetId, summaries, hexX, hexY, campaignMapId, terrainType);

                        // Return summaries to the AI agent as well
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("hex_coordinates", Map.of("x", hexX, "y", hexY));
                        result.put("terrain_type", terrainType);
                        if (campaignMapId != null) {
                            result.put("campaign_map_id", campaignMapId);
                        }
                        result.put("proposal_set_id", proposalSetId);
                        result.put("proposal_count", proposals.size());
                        result.put("proposals", summaries);
                        result.put("status", "proposals_generated");
                        result.put("note", "3 encounter proposals were generated and sent to the user's UI for selection. " +
                                "The user will pick one from the dialog — no further action needed from the AI.");

                        log.info("Generated {} encounter proposals for hex ({},{}), proposalSetId={}",
                                proposals.size(), hexX, hexY, proposalSetId);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to generate encounter", e);
                        return McpToolRegistry.errorResult("Failed to generate encounter: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Update Hex Terrain =====

    private McpServerFeatures.SyncToolSpecification updateHexTerrainTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "ID of the hex campaign map"
                    },
                    "hex_x": {
                        "type": "integer",
                        "description": "X coordinate of the hex to update"
                    },
                    "hex_y": {
                        "type": "integer",
                        "description": "Y coordinate of the hex to update"
                    },
                    "terrain_code": {
                        "type": "string",
                        "description": "Single-character terrain code: P=plains, F=forest, M=mountain, H=hills, D=desert, S=swamp, W=water, R=river, T=tundra, J=jungle, C=city, V=village, r=ruins, d=dungeon, X=special/poi, .=road, ?=unexplored",
                        "maxLength": 1
                    }
                },
                "required": ["campaign_map_id", "hex_x", "hex_y", "terrain_code"]
            }
            """;

        Tool tool = new Tool(
                "update_hex_terrain",
                "Update the terrain CODE of a hex on the campaign map grid. This changes the hex's visual terrain type on the map only — it does NOT create or modify any tactical grid. Uses single-character terrain codes (P=plains, F=forest, M=mountain, etc.). Saves immediately and the UI auto-refreshes.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "campaign_map_id");
                        int hexX = McpToolRegistry.getRequiredInt(args, "hex_x");
                        int hexY = McpToolRegistry.getRequiredInt(args, "hex_y");
                        String terrainCode = McpToolRegistry.getRequiredString(args, "terrain_code");

                        if (terrainCode.length() != 1) {
                            return McpToolRegistry.errorResult("terrain_code must be a single character");
                        }

                        // Read existing terrain to show old → new in the approval modal
                        Optional<HexCampaignMapEntity> mapOpt = hexCampaignMapRepository.findById(mapId);
                        if (mapOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Campaign map not found: " + mapId);
                        }

                        HexCampaignMapEntity mapEntity = mapOpt.get();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = objectMapper.readValue(mapEntity.getMapData(), Map.class);

                        @SuppressWarnings("unchecked")
                        List<List<String>> hexGrid = (List<List<String>>) mapData.get("hexGrid");
                        if (hexGrid == null) {
                            return McpToolRegistry.errorResult("Campaign map has no hex grid data");
                        }

                        if (hexY < 0 || hexY >= hexGrid.size()) {
                            return McpToolRegistry.errorResult("hex_y " + hexY + " out of range (0-" + (hexGrid.size() - 1) + ")");
                        }
                        List<String> row = hexGrid.get(hexY);
                        if (hexX < 0 || hexX >= row.size()) {
                            return McpToolRegistry.errorResult("hex_x " + hexX + " out of range (0-" + (row.size() - 1) + ")");
                        }

                        String oldTerrain = row.get(hexX);

                        // Apply the terrain change and save immediately
                        row.set(hexX, terrainCode);
                        mapEntity.setMapData(objectMapper.writeValueAsString(mapData));
                        hexCampaignMapRepository.save(mapEntity);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("campaign_map_id", mapId);
                        result.put("hex_coordinates", Map.of("x", hexX, "y", hexY));
                        result.put("old_terrain", oldTerrain);
                        result.put("new_terrain", terrainCode);
                        result.put("status", "updated");

                        log.info("Updated hex ({},{}) terrain {} -> {} on map {}",
                                hexX, hexY, oldTerrain, terrainCode, mapId);

                        mutationNotifier.notifyHexMapMutation(
                                "update_hex_terrain", mapId, hexX, hexY, null, null, false);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to update hex terrain", e);
                        return McpToolRegistry.errorResult("Failed to update hex terrain: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Update Hex Location Data =====

    private McpServerFeatures.SyncToolSpecification updateHexLocationDataTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "ID of the hex campaign map"
                    },
                    "hex_x": {
                        "type": "integer",
                        "description": "X coordinate of the hex"
                    },
                    "hex_y": {
                        "type": "integer",
                        "description": "Y coordinate of the hex"
                    },
                    "name": {
                        "type": "string",
                        "description": "Location name"
                    },
                    "description": {
                        "type": "string",
                        "description": "Location description"
                    },
                    "poi_type": {
                        "type": "string",
                        "description": "Point of interest type (cave, temple, tower, ruins, village, camp, shrine, mine, etc.)"
                    },
                    "danger_level": {
                        "type": "integer",
                        "description": "Danger level 1-10",
                        "minimum": 1,
                        "maximum": 10
                    },
                    "climate": {
                        "type": "string",
                        "description": "Climate (temperate, tropical, arctic, arid, etc.)"
                    },
                    "explored": {
                        "type": "boolean",
                        "description": "Whether this hex has been explored by the party"
                    },
                    "notable_npcs": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Names of notable NPCs at this location"
                    },
                    "services": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Available services (inn, blacksmith, temple, market, etc.)"
                    },
                    "faction_control": {
                        "type": "string",
                        "description": "Name of the faction controlling this location"
                    },
                    "quests": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Quest hooks available at this location"
                    },
                    "rumor": {
                        "type": "string",
                        "description": "A rumor the party can hear at this location"
                    }
                },
                "required": ["campaign_map_id", "hex_x", "hex_y"]
            }
            """;

        Tool tool = new Tool(
                "update_hex_location_data",
                "Update a hex's inline metadata on the campaign map JSON (name, description, POI type, danger level, NPCs, services, faction control, quests, rumors, explored status). This updates the campaign map's location data only — it does NOT create or modify any tactical grid. To create a playable tactical grid for a hex, use generate_encounter_for_hex. Saves immediately and the UI auto-refreshes.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "campaign_map_id");
                        int hexX = McpToolRegistry.getRequiredInt(args, "hex_x");
                        int hexY = McpToolRegistry.getRequiredInt(args, "hex_y");

                        Optional<HexCampaignMapEntity> mapOpt = hexCampaignMapRepository.findById(mapId);
                        if (mapOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Campaign map not found: " + mapId);
                        }

                        HexCampaignMapEntity mapEntity = mapOpt.get();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = objectMapper.readValue(mapEntity.getMapData(), Map.class);

                        // Get or create locations array
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> locations = (List<Map<String, Object>>) mapData.get("locations");
                        if (locations == null) {
                            locations = new ArrayList<>();
                            mapData.put("locations", locations);
                        }

                        // Find or create the location entry for this hex
                        String coordKey = hexX + "," + hexY;
                        Map<String, Object> location = null;
                        for (Map<String, Object> loc : locations) {
                            String locCoord = (String) loc.get("coordinate");
                            if (locCoord == null) locCoord = (String) loc.get("id");
                            if (coordKey.equals(locCoord)) {
                                location = loc;
                                break;
                            }
                        }

                        boolean isNew = false;
                        if (location == null) {
                            location = new LinkedHashMap<>();
                            location.put("id", coordKey);
                            location.put("coordinate", coordKey);
                            locations.add(location);
                            isNew = true;
                        }

                        // Apply all provided fields directly
                        List<String> updatedFields = new ArrayList<>();

                        String name = McpToolRegistry.getOptionalString(args, "name");
                        if (name != null) { location.put("name", name); updatedFields.add("name"); }

                        String description = McpToolRegistry.getOptionalString(args, "description");
                        if (description != null) { location.put("description", description); updatedFields.add("description"); }

                        String poiType = McpToolRegistry.getOptionalString(args, "poi_type");
                        if (poiType != null) { location.put("poiType", poiType); updatedFields.add("poiType"); }

                        Integer dangerLevel = McpToolRegistry.getOptionalInt(args, "danger_level");
                        if (dangerLevel != null) { location.put("dangerLevel", dangerLevel); updatedFields.add("dangerLevel"); }

                        String climate = McpToolRegistry.getOptionalString(args, "climate");
                        if (climate != null) { location.put("climate", climate); updatedFields.add("climate"); }

                        Boolean explored = McpToolRegistry.getOptionalBoolean(args, "explored");
                        if (explored != null) { location.put("explored", explored); updatedFields.add("explored"); }

                        String factionControl = McpToolRegistry.getOptionalString(args, "faction_control");
                        if (factionControl != null) { location.put("factionControl", factionControl); updatedFields.add("factionControl"); }

                        String rumor = McpToolRegistry.getOptionalString(args, "rumor");
                        if (rumor != null) { location.put("rumor", rumor); updatedFields.add("rumor"); }

                        @SuppressWarnings("unchecked")
                        List<String> notableNpcs = (List<String>) args.get("notable_npcs");
                        if (notableNpcs != null) { location.put("notableNpcs", notableNpcs); updatedFields.add("notableNpcs"); }

                        @SuppressWarnings("unchecked")
                        List<String> services = (List<String>) args.get("services");
                        if (services != null) { location.put("services", services); updatedFields.add("services"); }

                        @SuppressWarnings("unchecked")
                        List<String> quests = (List<String>) args.get("quests");
                        if (quests != null) { location.put("quests", quests); updatedFields.add("quests"); }

                        // Save to campaign map JSON blob
                        mapEntity.setMapData(objectMapper.writeValueAsString(mapData));
                        hexCampaignMapRepository.save(mapEntity);

                        // Also upsert the hex_location DB record to keep both systems in sync
                        upsertHexLocationRecord(hexX, hexY, name, description, null,
                                climate, dangerLevel, poiType, explored, null);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("campaign_map_id", mapId);
                        result.put("hex_coordinates", Map.of("x", hexX, "y", hexY));
                        result.put("updated_fields", updatedFields);
                        result.put("status", isNew ? "created" : "updated");

                        log.info("Updated hex location ({},{}) on map {} — fields: {}",
                                hexX, hexY, mapId, updatedFields);

                        mutationNotifier.notifyHexMapMutation(
                                "update_hex_location_data", mapId, hexX, hexY, null, null, false);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to update hex location data", e);
                        return McpToolRegistry.errorResult("Failed to update hex location data: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Link Grid to Hex =====

    private McpServerFeatures.SyncToolSpecification linkGridToHexTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "ID of the hex campaign map"
                    },
                    "hex_x": {
                        "type": "integer",
                        "description": "X coordinate of the hex"
                    },
                    "hex_y": {
                        "type": "integer",
                        "description": "Y coordinate of the hex"
                    },
                    "saved_grid_id": {
                        "type": "integer",
                        "description": "Database ID of the saved grid to link"
                    }
                },
                "required": ["campaign_map_id", "hex_x", "hex_y", "saved_grid_id"]
            }
            """;

        Tool tool = new Tool(
                "link_grid_to_hex",
                "Link an EXISTING saved tactical grid to a hex on the campaign map. Use this when a grid was already created (e.g. by generate_encounter_for_hex or manually) and you want to associate it with a different hex. When a player clicks that hex during a game session, the linked grid loads as the tactical battle map.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "campaign_map_id");
                        int hexX = McpToolRegistry.getRequiredInt(args, "hex_x");
                        int hexY = McpToolRegistry.getRequiredInt(args, "hex_y");
                        Long savedGridId = McpToolRegistry.getRequiredLong(args, "saved_grid_id");

                        boolean linked = linkGridToHexOnMap(mapId, hexX, hexY, savedGridId, null);

                        if (!linked) {
                            return McpToolRegistry.errorResult("Failed to link grid to hex - campaign map not found: " + mapId);
                        }

                        Map<String, Object> result = Map.of(
                                "campaign_map_id", mapId,
                                "hex_coordinates", Map.of("x", hexX, "y", hexY),
                                "saved_grid_id", savedGridId,
                                "status", "linked"
                        );

                        mutationNotifier.notifyHexMapMutation(
                                "link_grid_to_hex", mapId, hexX, hexY, savedGridId, null, false);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to link grid to hex", e);
                        return McpToolRegistry.errorResult("Failed to link grid to hex: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Generate World Map =====

    private McpServerFeatures.SyncToolSpecification generateWorldMapTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "title": {
                        "type": "string",
                        "description": "Title for the new campaign map"
                    },
                    "game_id": {
                        "type": "integer",
                        "description": "Game ID to associate the map with"
                    },
                    "width": {
                        "type": "integer",
                        "description": "Map width in hexes (default: 30)",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "height": {
                        "type": "integer",
                        "description": "Map height in hexes (default: 20)",
                        "minimum": 5,
                        "maximum": 100
                    },
                    "theme": {
                        "type": "string",
                        "enum": ["PEACEFUL", "BALANCED", "WAR_TORN", "EXPLORATION", "POST_APOCALYPTIC", "MYTHIC", "GRIM_DARK", "FRONTIER"],
                        "description": "World generation theme (default: BALANCED)"
                    },
                    "danger_level": {
                        "type": "string",
                        "enum": ["SAFE", "MODERATE", "DANGEROUS", "DEADLY"],
                        "description": "Overall danger level (default: MODERATE)"
                    },
                    "civilization_density": {
                        "type": "string",
                        "enum": ["SPARSE", "MODERATE", "DENSE"],
                        "description": "How many settlements and roads (default: MODERATE)"
                    },
                    "seed": {
                        "type": "integer",
                        "description": "Random seed for reproducible generation (random if not set)"
                    }
                },
                "required": ["title"]
            }
            """;

        Tool tool = new Tool(
                "generate_world_map",
                "Generate a complete procedural hex campaign map with terrain, settlements, factions, roads, POIs, dungeons, and encounter tables. Saves it to the database and returns the map ID so it can be loaded in the UI.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String title = McpToolRegistry.getRequiredString(args, "title");
                        Long gameId = McpToolRegistry.getOptionalLong(args, "game_id");
                        Integer width = McpToolRegistry.getOptionalInt(args, "width");
                        Integer height = McpToolRegistry.getOptionalInt(args, "height");
                        String theme = McpToolRegistry.getOptionalString(args, "theme");
                        String dangerLevel = McpToolRegistry.getOptionalString(args, "danger_level");
                        String civilizationDensity = McpToolRegistry.getOptionalString(args, "civilization_density");
                        Long seed = McpToolRegistry.getOptionalLong(args, "seed");

                        // Build world config
                        WorldGenerationConfig config = WorldGenerationConfig.builder()
                                .width(width != null ? width : 30)
                                .height(height != null ? height : 20)
                                .seed(seed != null ? seed : System.currentTimeMillis())
                                .build();

                        if (theme != null) {
                            try { config.setTheme(WorldGenerationConfig.WorldTheme.valueOf(theme)); } catch (Exception ignored) {}
                        }
                        if (dangerLevel != null) {
                            try { config.setDangerLevel(WorldGenerationConfig.DangerLevel.valueOf(dangerLevel)); } catch (Exception ignored) {}
                        }
                        if (civilizationDensity != null) {
                            try { config.setCivilizationDensity(WorldGenerationConfig.CivilizationDensity.valueOf(civilizationDensity)); } catch (Exception ignored) {}
                        }

                        // Generate world
                        ParsedHexMapData worldData = worldGeneratorService.generateWorld(config);

                        // Set title in header
                        if (worldData.getHeader() == null) {
                            worldData.setHeader(new ParsedHexMapData.HexMapHeader());
                        }
                        worldData.getHeader().setTitle(title);

                        // Convert to saveable map data
                        Map<String, Object> mapData = hexCampaignMapService.convertToMap(worldData);
                        mapData.put("header", Map.of(
                                "title", title,
                                "campaign", worldData.getHeader().getCampaign() != null ? worldData.getHeader().getCampaign() : "",
                                "created", LocalDate.now().toString()
                        ));

                        // Save to database (world maps are new creations, not edits)
                        HexCampaignMapEntity entity = new HexCampaignMapEntity();
                        entity.setTitle(title);
                        entity.setWidth(config.getWidth());
                        entity.setHeight(config.getHeight());
                        entity.setMapData(objectMapper.writeValueAsString(mapData));
                        if (gameId != null) {
                            gameRepository.findById(gameId).ifPresent(entity::setGame);
                        }

                        entity = hexCampaignMapRepository.save(entity);

                        // Generate ANTLR text representation
                        String antlrText = null;
                        try {
                            antlrText = hexCampaignMapService.generateHexMapText(worldData);
                        } catch (Exception e) {
                            log.warn("Failed to generate ANTLR text for world map: {}", e.getMessage());
                        }

                        // Build result
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("campaign_map_id", entity.getId());
                        result.put("title", title);
                        result.put("width", config.getWidth());
                        result.put("height", config.getHeight());
                        result.put("game_id", gameId);
                        result.put("status", "created");

                        // Summary stats
                        if (worldData.getLocations() != null) result.put("location_count", worldData.getLocations().size());
                        if (worldData.getPointsOfInterest() != null) result.put("poi_count", worldData.getPointsOfInterest().size());
                        if (worldData.getFactions() != null) result.put("faction_count", worldData.getFactions().size());
                        if (worldData.getRegions() != null) result.put("region_count", worldData.getRegions().size());
                        if (worldData.getConnections() != null) result.put("connection_count", worldData.getConnections().size());

                        if (antlrText != null) {
                            result.put("antlr_text", antlrText);
                        }

                        log.info("Generated and saved world map '{}' ({}x{}) as ID {}", title, config.getWidth(), config.getHeight(), entity.getId());

                        mutationNotifier.notifyHexMapMutation(
                                "generate_world_map", entity.getId(),
                                null, null, null, null, true);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to generate world map", e);
                        return McpToolRegistry.errorResult("Failed to generate world map: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Get Hex Map ANTLR Text =====

    private McpServerFeatures.SyncToolSpecification getHexMapAntlrTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_map_id": {
                        "type": "integer",
                        "description": "ID of the hex campaign map to render as ANTLR text"
                    }
                },
                "required": ["campaign_map_id"]
            }
            """;

        Tool tool = new Tool(
                "get_hex_map_antlr_text",
                "Get the ANTLR/DSL text representation of a hex campaign map. Returns the full map in the HexMap grammar format including terrain grid, locations, POIs, connections, encounters, factions, and all other sections.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long mapId = McpToolRegistry.getRequiredLong(args, "campaign_map_id");

                        Optional<HexCampaignMapEntity> mapOpt = hexCampaignMapRepository.findById(mapId);
                        if (mapOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Campaign map not found: " + mapId);
                        }

                        HexCampaignMapEntity mapEntity = mapOpt.get();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> mapData = objectMapper.readValue(mapEntity.getMapData(), Map.class);

                        // Convert JSON to ParsedHexMapData, then generate ANTLR text
                        ParsedHexMapData parsedData = hexCampaignMapService.convertFromMap(mapData);
                        String antlrText = hexCampaignMapService.generateHexMapText(parsedData);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("campaign_map_id", mapId);
                        result.put("title", mapEntity.getTitle());
                        result.put("antlr_text", antlrText);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to get hex map ANTLR text", e);
                        return McpToolRegistry.errorResult("Failed to get hex map ANTLR text: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Get Grid ANTLR/ASCII Text =====

    private McpServerFeatures.SyncToolSpecification getGridAntlrTextTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "grid_id": {
                        "type": "string",
                        "description": "Runtime grid ID (UUID string) of the tactical grid to render"
                    }
                },
                "required": ["grid_id"]
            }
            """;

        Tool tool = new Tool(
                "get_grid_text",
                "Get both the ASCII map and ANTLR/DSL text representation of a tactical grid. The ASCII map shows the visual layout with entity/trap/loot markers. The ANTLR text is the full structured DSL.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String gridId = McpToolRegistry.getRequiredString(args, "grid_id");

                        Grid grid = gridService.getGrid(gridId);
                        if (grid == null) {
                            return McpToolRegistry.errorResult("Grid not found: " + gridId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("grid_id", gridId);
                        result.put("width", grid.getWidth());
                        result.put("height", grid.getHeight());
                        result.put("ascii_map", grid.toString());

                        // Generate ANTLR text
                        try {
                            String mapId = gridService.generateTTRPGMap(gridId, null, null, null, null);
                            String mapText = gridService.getTTRPGMap(mapId);
                            if (mapText != null) {
                                result.put("antlr_text", mapText);
                            }
                        } catch (Exception e) {
                            log.warn("Failed to generate ANTLR text for grid {}: {}", gridId, e.getMessage());
                        }

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        log.error("Failed to get grid text", e);
                        return McpToolRegistry.errorResult("Failed to get grid text: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Proposal Storage & Apply =====

    /**
     * Pending proposal sets from generate_encounter_for_hex, keyed by proposalSetId.
     * The frontend dialog calls applyProposal() when the user picks one.
     */
    private final ConcurrentHashMap<String, PendingProposalSet> pendingProposals = new ConcurrentHashMap<>();

    record PendingProposalSet(
            List<ProceduralExplorationResponse> proposals,
            long createdAt,
            Long campaignMapId,
            int hexX, int hexY,
            String encounterName) {}

    /**
     * Apply a chosen proposal: parse its ANTLR text into a grid, save it, link to hex.
     * Called from ProceduralExplorationController /proposals/{id}/apply endpoint.
     *
     * @return result map with status, savedGridId, runtimeGridId, etc. or null if not found.
     */
    public Map<String, Object> applyProposal(String proposalSetId, int proposalIndex, String encounterNameOverride) {
        // Cleanup expired (30 min)
        long cutoff = System.currentTimeMillis() - 30 * 60 * 1000;
        pendingProposals.entrySet().removeIf(e -> e.getValue().createdAt < cutoff);

        PendingProposalSet set = pendingProposals.remove(proposalSetId);
        if (set == null) return null;

        if (proposalIndex < 0 || proposalIndex >= set.proposals.size()) {
            return Map.of("error", "Invalid proposal index: " + proposalIndex);
        }

        ProceduralExplorationResponse chosen = set.proposals.get(proposalIndex);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("proposalIndex", proposalIndex);

        if (chosen.getAntlrText() != null) {
            try {
                String runtimeGridId = gridService.generateFromTTRPGMapString(chosen.getAntlrText());
                result.put("runtimeGridId", runtimeGridId);

                String gridName = encounterNameOverride != null ? encounterNameOverride :
                        (set.encounterName != null ? set.encounterName :
                                String.format("Encounter at %d,%d", set.hexX, set.hexY));
                SavedGridDTO savedGrid = savedGridService.saveGrid(runtimeGridId, gridName, null, null, null, null);
                result.put("savedGridId", savedGrid.getId());
                result.put("gridName", gridName);

                if (set.campaignMapId != null) {
                    boolean linked = linkGridToHexOnMap(set.campaignMapId, set.hexX, set.hexY, savedGrid.getId(), gridName);
                    result.put("linkedToHex", linked);
                }

                // Push hex map mutation so the frontend refreshes the map
                mutationNotifier.notifyHexMapMutation(
                        "generate_encounter_for_hex", set.campaignMapId,
                        set.hexX, set.hexY, savedGrid.getId(), runtimeGridId, false);

                result.put("status", "created");
                log.info("Applied proposal {} for hex ({},{}) — grid saved as ID {}",
                        proposalIndex, set.hexX, set.hexY, savedGrid.getId());
            } catch (Exception e) {
                log.error("Failed to apply proposal grid: {}", e.getMessage(), e);
                result.put("status", "grid_error");
                result.put("error", e.getMessage());
            }
        } else {
            result.put("status", "no_antlr_text");
        }

        if (chosen.getNarrative() != null) {
            Map<String, Object> narrative = new LinkedHashMap<>();
            narrative.put("description", chosen.getNarrative().getDescription());
            narrative.put("read_aloud", chosen.getNarrative().getReadAloudText());
            narrative.put("gm_notes", chosen.getNarrative().getGmNotes());
            result.put("narrative", narrative);
        }
        if (chosen.getNpcRecommendations() != null) {
            result.put("npcs", chosen.getNpcRecommendations());
        }

        return result;
    }

    private Map<String, Object> buildProposalSummary(int index, ProceduralExplorationResponse response) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("index", index);

        if (response.getGridSuggestions() != null) {
            var gs = response.getGridSuggestions();
            summary.put("grid", Map.of(
                    "biome", gs.getBiomeType() != null ? gs.getBiomeType() : "unknown",
                    "width", gs.getWidth(),
                    "height", gs.getHeight(),
                    "rooms", gs.getRoomCount(),
                    "theme", gs.getStoryTheme() != null ? gs.getStoryTheme() : "none"
            ));
        }

        if (response.getNpcRecommendations() != null && !response.getNpcRecommendations().isEmpty()) {
            List<Map<String, Object>> npcs = new ArrayList<>();
            for (var npc : response.getNpcRecommendations()) {
                npcs.add(Map.of(
                        "name", npc.getName(),
                        "cr", npc.getCr() != null ? npc.getCr() : "?",
                        "role", npc.getRole() != null ? npc.getRole() : "unknown",
                        "quantity", npc.getQuantity()
                ));
            }
            summary.put("npcs", npcs);
        }

        if (response.getNarrative() != null) {
            var n = response.getNarrative();
            summary.put("narrative", Map.of(
                    "description", n.getDescription() != null ? n.getDescription() : "",
                    "hookCount", n.getHooks() != null ? n.getHooks().size() : 0,
                    "secretCount", n.getSecrets() != null ? n.getSecrets().size() : 0
            ));
        }

        if (response.getGenerationInfo() != null) {
            summary.put("seed", response.getGenerationInfo().getSeed());
        }

        summary.put("hasAntlrText", response.getAntlrText() != null && !response.getAntlrText().isEmpty());
        return summary;
    }

    // ===== Helper Methods =====

    /**
     * Links a saved grid to a hex coordinate on a campaign map by updating the
     * locations array in the map's JSON data.
     */
    @SuppressWarnings("unchecked")
    /**
     * Link a saved grid to a hex location in the campaign map JSON blob.
     * Updates the locations array inside the hex_campaign_map.map_data JSON.
     * Package-visible so ProceduralExplorationController can also call it.
     */
    public boolean linkGridToHexOnMap(Long mapId, int hexX, int hexY, Long savedGridId, String locationName) {
        try {
            Optional<HexCampaignMapEntity> mapOpt = hexCampaignMapRepository.findById(mapId);
            if (mapOpt.isEmpty()) {
                return false;
            }

            HexCampaignMapEntity mapEntity = mapOpt.get();
            Map<String, Object> mapData = objectMapper.readValue(mapEntity.getMapData(), Map.class);

            // Get or create locations array
            List<Map<String, Object>> locations = (List<Map<String, Object>>) mapData.get("locations");
            if (locations == null) {
                locations = new ArrayList<>();
                mapData.put("locations", locations);
            }

            // Find or create location entry
            String coordKey = hexX + "," + hexY;
            Map<String, Object> location = null;
            for (Map<String, Object> loc : locations) {
                String locCoord = (String) loc.get("coordinate");
                if (locCoord == null) locCoord = (String) loc.get("id");
                if (coordKey.equals(locCoord)) {
                    location = loc;
                    break;
                }
            }

            if (location == null) {
                location = new LinkedHashMap<>();
                location.put("id", coordKey);
                location.put("coordinate", coordKey);
                if (locationName != null) {
                    location.put("name", locationName);
                }
                locations.add(location);
            }

            location.put("linkedGridId", savedGridId);

            // Save
            mapEntity.setMapData(objectMapper.writeValueAsString(mapData));
            hexCampaignMapRepository.save(mapEntity);

            // Also sync the hex_location DB record
            upsertHexLocationRecord(hexX, hexY, locationName, null, null,
                    null, null, null, null, savedGridId);

            log.info("Linked saved grid {} to hex ({},{}) on map {}", savedGridId, hexX, hexY, mapId);
            return true;
        } catch (Exception e) {
            log.error("Failed to link grid {} to hex ({},{}) on map {}", savedGridId, hexX, hexY, mapId, e);
            return false;
        }
    }

    /**
     * Upsert a hex_location DB record. Finds by (x,y) or creates a new one.
     * Only non-null fields are written (existing values preserved on update).
     */
    private void upsertHexLocationRecord(int x, int y, String name, String description,
                                          String terrainType, String climate, Integer dangerLevel,
                                          String poiType, Boolean explored, Long linkedGridId) {
        try {
            Optional<HexLocation> existing = hexLocationRepository.findByXAndY(x, y);
            HexLocation hl;
            if (existing.isPresent()) {
                hl = existing.get();
            } else {
                hl = HexLocation.builder()
                        .hexId(x + "-" + y)
                        .x(x)
                        .y(y)
                        .build();
            }

            if (name != null) hl.setName(name);
            // Sanitize description to avoid SQL DataException from special characters
            if (description != null) {
                String sanitized = description.length() > 1900
                        ? description.substring(0, 1900) + "..."
                        : description;
                hl.setDescription(sanitized.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", ""));
            }
            if (terrainType != null) hl.setTerrainType(terrainType);
            if (climate != null) hl.setClimate(climate);
            if (dangerLevel != null) hl.setDangerLevel(dangerLevel);
            if (poiType != null) hl.setPoiType(poiType);
            if (explored != null) hl.setExplored(explored);
            if (linkedGridId != null) hl.setLinkedGridId(linkedGridId);

            hexLocationRepository.save(hl);
            log.debug("Upserted hex_location record for ({},{}) — id={}", x, y, hl.getId());
        } catch (Exception e) {
            // Don't fail the main operation if the DB sync fails
            log.warn("Failed to upsert hex_location record for ({},{}): {}", x, y, e.getMessage());
        }
    }
}
