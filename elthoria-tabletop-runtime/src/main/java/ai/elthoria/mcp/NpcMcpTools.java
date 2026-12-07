package ai.elthoria.mcp;

import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Statistics;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.services.NPCEncounterService;
import ai.elthoria.services.NPCService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for NPC and Encounter Management.
 *
 * Provides tools for:
 * - Creating and managing NPCs
 * - Parsing NPC stat blocks from text
 * - Managing encounters
 */
@Component
public class NpcMcpTools {

    @Autowired
    private NPCService npcService;

    @Autowired
    private NPCEncounterService encounterService;

    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                createNpcTool(),
                parseNpcStatblockTool(),
                getNpcTool(),
                listNpcsTool(),
                createEncounterTool(),
                addNpcToEncounterTool(),
                getEncounterTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification createNpcTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "NPC name"
                    },
                    "cr": {
                        "type": "string",
                        "description": "Challenge Rating (e.g., '1/2', '1', '5', '10')"
                    },
                    "hp": {
                        "type": "integer",
                        "description": "Hit points"
                    },
                    "ac": {
                        "type": "integer",
                        "description": "Armor class"
                    },
                    "strength": {
                        "type": "integer",
                        "description": "Strength score"
                    },
                    "dexterity": {
                        "type": "integer",
                        "description": "Dexterity score"
                    },
                    "constitution": {
                        "type": "integer",
                        "description": "Constitution score"
                    },
                    "intelligence": {
                        "type": "integer",
                        "description": "Intelligence score"
                    },
                    "wisdom": {
                        "type": "integer",
                        "description": "Wisdom score"
                    },
                    "charisma": {
                        "type": "integer",
                        "description": "Charisma score"
                    },
                    "description": {
                        "type": "string",
                        "description": "NPC description"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_npc",
                "Create a new NPC with optional stat block",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        String description = McpToolRegistry.getOptionalString(args, "description");
                        String cr = McpToolRegistry.getOptionalString(args, "cr");
                        Integer hp = McpToolRegistry.getOptionalInt(args, "hp");
                        Integer ac = McpToolRegistry.getOptionalInt(args, "ac");

                        // Build NPC using entity
                        NPC npc = NPC.builder()
                                .name(name)
                                .description(description != null ? description : "")
                                .challengeRating(cr != null ? cr : "0")
                                .build();

                        // Build Defense if AC provided
                        if (ac != null || hp != null) {
                            Defense defense = Defense.builder()
                                    .ac(ac != null ? ac : 10)
                                    .hp(hp != null ? String.valueOf(hp) : "10")
                                    .build();
                            npc.setDefense(defense);
                        }

                        // Build Statistics if ability scores provided
                        Integer str = McpToolRegistry.getOptionalInt(args, "strength");
                        Integer dex = McpToolRegistry.getOptionalInt(args, "dexterity");
                        Integer con = McpToolRegistry.getOptionalInt(args, "constitution");
                        Integer intel = McpToolRegistry.getOptionalInt(args, "intelligence");
                        Integer wis = McpToolRegistry.getOptionalInt(args, "wisdom");
                        Integer cha = McpToolRegistry.getOptionalInt(args, "charisma");

                        if (str != null || dex != null || con != null || intel != null || wis != null || cha != null) {
                            Statistics stats = Statistics.builder()
                                    .strength(str != null ? str : 10)
                                    .dexterity(dex != null ? dex : 10)
                                    .constitution(con != null ? con : 10)
                                    .intelligence(intel != null ? intel : 10)
                                    .wisdom(wis != null ? wis : 10)
                                    .charisma(cha != null ? cha : 10)
                                    .build();
                            npc.setStatistics(stats);
                        }

                        npc = npcService.createNPC(npc);

                        // Return DTO
                        return McpToolRegistry.successResult(npc.mapToDTO(true), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification parseNpcStatblockTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "statblock_text": {
                        "type": "string",
                        "description": "Stat block text to parse (D&D/Pathfinder format)"
                    }
                },
                "required": ["statblock_text"]
            }
            """;

        Tool tool = new Tool(
                "parse_npc_statblock",
                "Parse an NPC from a text stat block (D&D/Pathfinder format)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String statblockText = McpToolRegistry.getRequiredString(args, "statblock_text");

                        NPC npc = npcService.parseText(statblockText);
                        npc = npcService.createNPC(npc);

                        // Return DTO
                        return McpToolRegistry.successResult(npc.mapToDTO(true), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getNpcTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "npc_id": {
                        "type": "integer",
                        "description": "NPC ID"
                    }
                },
                "required": ["npc_id"]
            }
            """;

        Tool tool = new Tool(
                "get_npc",
                "Get detailed information about an NPC",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long npcId = McpToolRegistry.getRequiredLong(args, "npc_id");

                        NPC npc = npcRepository.findById(npcId)
                                .orElseThrow(() -> new RuntimeException("NPC not found: " + npcId));

                        // Return DTO with full details
                        return McpToolRegistry.successResult(npc.mapToDTO(true), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listNpcsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "min_cr": {
                        "type": "number",
                        "description": "Minimum CR filter"
                    },
                    "max_cr": {
                        "type": "number",
                        "description": "Maximum CR filter"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_npcs",
                "List all NPCs, optionally filtered by CR",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        // Get all NPCs using service
                        List<NPC> npcs = npcService.getAllNPCs();

                        // Filter by CR if provided
                        Double minCr = args.get("min_cr") != null ? ((Number) args.get("min_cr")).doubleValue() : null;
                        Double maxCr = args.get("max_cr") != null ? ((Number) args.get("max_cr")).doubleValue() : null;

                        List<NPCDTO> results = new ArrayList<>();
                        for (NPC npc : npcs) {
                            int effectiveCr = npc.getEffectiveCR();
                            if ((minCr == null || effectiveCr >= minCr) &&
                                (maxCr == null || effectiveCr <= maxCr)) {
                                results.add(npc.mapToDTO(true));
                            }
                        }

                        return McpToolRegistry.successResult(results, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createEncounterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID owning the new encounter (omit for legacy null-owned)"
                    },
                    "name": {
                        "type": "string",
                        "description": "Encounter name"
                    },
                    "npc_ids": {
                        "type": "array",
                        "items": {"type": "integer"},
                        "description": "Array of NPC IDs to include"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_encounter",
                "Create a new combat encounter",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        Long campaignId = McpToolRegistry.getOptionalLong(args, "campaign_id");

                        // Persist the requested name in the selected scope, not just
                        // in a response DTO that disappears on the next read.
                        NPCEncounterDTO updatedDTO = encounterService.createEncounter(campaignId,
                                NPCEncounterDTO.builder().name(name).build());

                        // Add NPCs if provided
                        @SuppressWarnings("unchecked")
                        List<Number> npcIds = (List<Number>) args.get("npc_ids");
                        if (npcIds != null) {
                            for (Number id : npcIds) {
                                NPC npc = npcRepository.findById(id.longValue())
                                        .orElseThrow(() -> new RuntimeException("NPC not found: " + id));
                                // Add using DTO (encounter was created in this scope)
                                encounterService.addNPCToEncounter(campaignId, updatedDTO.getId(), npc.mapToDTO(true));
                            }
                            // Refresh encounter DTO
                            updatedDTO = encounterService.getEncounterById(campaignId, updatedDTO.getId())
                                    .orElseThrow(() -> new RuntimeException("Encounter not found"));
                        }

                        return McpToolRegistry.successResult(createEncounterSummary(updatedDTO), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addNpcToEncounterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID owning the encounter (omit for legacy null-owned)"
                    },
                    "encounter_id": {
                        "type": "integer",
                        "description": "Encounter ID"
                    },
                    "npc_id": {
                        "type": "integer",
                        "description": "NPC ID to add"
                    }
                },
                "required": ["encounter_id", "npc_id"]
            }
            """;

        Tool tool = new Tool(
                "add_npc_to_encounter",
                "Add an NPC to an existing encounter",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long encounterId = McpToolRegistry.getRequiredLong(args, "encounter_id");
                        Long npcId = McpToolRegistry.getRequiredLong(args, "npc_id");
                        Long campaignId = McpToolRegistry.getOptionalLong(args, "campaign_id");

                        NPC npc = npcRepository.findById(npcId)
                                .orElseThrow(() -> new RuntimeException("NPC not found: " + npcId));

                        // Add NPC using DTO (campaign scope validated by the service)
                        NPCEncounterDTO encounterDTO = encounterService.addNPCToEncounter(campaignId, encounterId, npc.mapToDTO(true));

                        return McpToolRegistry.successResult(createEncounterSummary(encounterDTO), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getEncounterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID owning the encounter (omit for legacy null-owned)"
                    },
                    "encounter_id": {
                        "type": "integer",
                        "description": "Encounter ID"
                    }
                },
                "required": ["encounter_id"]
            }
            """;

        Tool tool = new Tool(
                "get_encounter",
                "Get details of an encounter including all NPCs",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long encounterId = McpToolRegistry.getRequiredLong(args, "encounter_id");
                        Long campaignId = McpToolRegistry.getOptionalLong(args, "campaign_id");

                        Optional<NPCEncounterDTO> encounterOpt = encounterService.getEncounterById(campaignId, encounterId);
                        if (encounterOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Encounter not found: " + encounterId);
                        }

                        return McpToolRegistry.successResult(createEncounterSummary(encounterOpt.get()), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods

    private Map<String, Object> createEncounterSummary(NPCEncounterDTO encounter) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", encounter.getId());
        summary.put("campaign_id", encounter.getGameId());
        summary.put("name", encounter.getName());
        summary.put("description", encounter.getDescription());
        summary.put("active", encounter.isActive());

        // Get NPCs from entries
        List<Map<String, Object>> npcs = new ArrayList<>();
        if (encounter.getEntries() != null) {
            for (NPCEncounterEntryDTO entry : encounter.getEntries()) {
                if (entry.getNpc() != null) {
                    Map<String, Object> npcInfo = new LinkedHashMap<>();
                    npcInfo.put("id", entry.getNpc().getId());
                    npcInfo.put("entry_id", entry.getId());
                    npcInfo.put("name", entry.getNpc().getName());
                    npcInfo.put("challenge_rating", entry.getNpc().getChallengeRating());
                    npcInfo.put("quantity", entry.getQuantity());
                    npcInfo.put("current_hp", entry.getCombatantHP() == null
                            ? entry.getCurrentHitPoints() : entry.getCombatantHP().getCurrentHP());
                    npcInfo.put("current_initiative", entry.getCurrentInitiative());
                    npcInfo.put("current_status", entry.getCurrentStatus());
                    npcs.add(npcInfo);
                }
            }
        }
        summary.put("npcs", npcs);
        summary.put("npc_count", npcs.size());

        return summary;
    }
}
