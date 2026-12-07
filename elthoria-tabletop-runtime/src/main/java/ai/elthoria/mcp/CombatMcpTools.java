package ai.elthoria.mcp;

import ai.elthoria.controllers.CombatCommandController;
import ai.elthoria.services.combat.CombatCommandService;
import ai.elthoria.services.combat.CombatCommands.Command;
import ai.elthoria.services.combat.CombatCommands.Failure;
import ai.elthoria.models.Buff;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.InitiativeEntryDTO;
import ai.elthoria.models.dto.InitiativeTrackerDTO;
import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.CharacterBuffRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.services.BuffService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.InitiativeTrackerService;
import ai.elthoria.services.NPCService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.util.*;
import java.util.function.Supplier;

/**
 * MCP Tools for Combat Management.
 *
 * Provides tools for:
 * - Initiative tracking
 * - Buff management
 * - Combat state
 */
@Component
public class CombatMcpTools {

    @Autowired
    private InitiativeTrackerService initiativeTrackerService;

    @Autowired(required = false)
    private PlayConnectionMcpTools playConnections;

    @Autowired(required = false)
    private CombatCommandService combatCommandService;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private BuffService buffService;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private CharacterBuffRepository characterBuffRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private NPCService npcService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpToolWrapper toolWrapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Combat/Initiative management
                startCombatTool(),
                endCombatTool(),
                addCombatantTool(),
                removeCombatantTool(),
                rollInitiativeTool(),
                rerollInitiativeTool(),
                setInitiativeTool(),
                nextTurnTool(),
                previousTurnTool(),
                getCombatStatusTool(),
                listCombatantsTool(),
                showInitiativeTrackerTool(),
                getCombatCommandStateTool(),
                executeCombatCommandTool(),
                // Buff management
                applyBuffTool(),
                removeBuffTool(),
                toggleBuffTool(),
                listActiveBuffsTool()
        );
    }

    /**
     * Read-only initiative-tracker presentation. Same strict contract as show_tactical_board:
     * bounded snake_case IDs, one text JSON payload, no mutation, no invented runtime. The
     * tracker itself comes from the same persisted service as get_combat_status.
     */
    private McpServerFeatures.SyncToolSpecification showInitiativeTrackerTool() {
        Tool tool = new Tool(
                "show_initiative_tracker",
                "Read-only display descriptor for the campaign's active initiative tracker. "
                        + "Returns a typed presentation envelope for the managed UI; read-only.",
                """
            {
                "type": "object",
                "additionalProperties": false,
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "minimum": 1,
                        "maximum": 9007199254740991,
                        "description": "Campaign/game ID owning the tracker"
                    }
                },
                "required": ["campaign_id"]
            }
            """);

        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = McpToolRegistry.getRequiredLong(args, "campaign_id");
                if (campaignId < 1 || campaignId > 9_007_199_254_740_991L)
                    throw new IllegalArgumentException("Invalid campaign_id");
                InitiativeTracker tracker = initiativeTrackerService.findActiveForGame(campaignId)
                        .orElseThrow(() -> new IllegalStateException("No active combat for campaign"));
                InitiativeTrackerDTO dto = tracker.mapToDTO(true);
                if (dto.getEntries() == null || dto.getEntries().isEmpty())
                    throw new IllegalStateException("Active combat has no combatants");
                var entries = new java.util.ArrayList<Map<String, Object>>(dto.getEntries().size());
                for (InitiativeEntryDTO entry : dto.getEntries()) {
                    Map<String, Object> combatant = new LinkedHashMap<>();
                    combatant.put("name", entry.getName() == null ? "" : entry.getName());
                    combatant.put("total", entry.getTotalInitiative());
                    combatant.put("player", entry.isPlayer());
                    combatant.put("turn", entry.getTurnNumber());
                    combatant.put("entryId", entry.getId());
                    combatant.put("entityId", entry.getEntityId());
                    combatant.put("encounterEntryId", entry.getEncounterEntryId());
                    entries.add(combatant);
                }
                Map<String, Object> data = Map.of(
                        "campaignId", campaignId,
                        "trackerId", dto.getId(),
                        "runtimeId", playConnections == null ? "" : playConnections.runtimeId(),
                        "round", dto.getRoundNumber(),
                        "currentTurn", dto.getCurrentTurn(),
                        "entries", java.util.List.copyOf(entries));
                Map<String, Object> envelope = Map.of("presentation", Map.of(
                        "version", 1, "kind", "elthoria.initiative-tracker", "data", data));
                if (envelope.toString().length() > 16384)
                    throw new IllegalStateException("Initiative tracker exceeds the bounded display envelope");
                return McpToolRegistry.successResult(envelope, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    /** Trusted-local GM state; explicit tracker/campaign identities, never a global actor lookup. */
    private McpServerFeatures.SyncToolSpecification getCombatCommandStateTool() {
        Tool tool = new Tool("get_combat_command_state",
                "Read persisted trusted-local GM combat command state. NOT player safe; ownership is not authentication.", """
            {"type":"object","additionalProperties":false,"properties":{
              "tracker_id":{"type":"integer","minimum":1,"maximum":9007199254740991},
              "campaign_id":{"type":"integer","minimum":1,"maximum":9007199254740991}},
             "required":["tracker_id","campaign_id"]}
            """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> combatCommandResult(() -> {
            requireCommandArguments(args, Set.of("tracker_id", "campaign_id"));
            long trackerId = commandIdentity(args.get("tracker_id"), "tracker_id");
            long campaignId = commandIdentity(args.get("campaign_id"), "campaign_id");
            requireCampaignId(Map.of("campaign_id", campaignId));
            return commandService().get(trackerId, campaignId);
        }));
    }

    /** Service receipts own replay/idempotency. Do not wrap this tool in the old undo/action logger. */
    private McpServerFeatures.SyncToolSpecification executeCombatCommandTool() {
        Tool tool = new Tool("execute_combat_command",
                "Execute an explicit trusted-local GM combat command. NOT player safe. Supports adjudicated HP, prepared-copy "
                        + "expenditure, NPC attacks and ordinary NPC/PC ground movement: adjudicate_npc_melee is a standard one-strike, "
                        + "single-instance NPC melee "
                        + "attack from its persisted combat profile against target normalAC. All attackBonus, damage dice/bonus/critical "
                        + "values and target AC are server-derived. adjudicate_npc_melee requires targetEntryId and meleeAttackIndex "
                        + "(0..63), forbids amount/preparedSpellId, and accepts only null/default STANDARD or explicit STANDARD actionType. "
                        + "adjudicate_npc_full_attack is a full-round entire ordinary raw melee routine from the persisted NPC definition, "
                        + "with strict raw validation and server-derived target normalAC; no supplied bonuses/damage or partial selection. "
                        + "Both NPC attack modes require actorEntryId to identify the active NPC and targetEntryId a verified other NPC instance "
                        + "or PC. adjudicate_npc_full_attack forbids amount/preparedSpellId/meleeAttackIndex and accepts only "
                        + "null/default FULL_ROUND or explicit FULL_ROUND actionType. GM must explicitly adjudicate target legality, reach, "
                        + "range, flanking and concealment; no automatic movement beyond the explicitly configured ordinary ground model, "
                        + "attack-legality or spell rules. adjudicate_npc_move requires the conscious active verified NPC actorEntryId; "
                        + "adjudicate_pc_move requires the conscious active verified campaign character actorEntryId. Both require movement "
                        + "{savedGridId,boardRevision,subjectId,path} with 2..201 path cells including origin and destination. "
                        + "Each command accepts only null/default MOVE or explicit MOVE actionType and forbids targetEntryId/amount/preparedSpellId/meleeAttackIndex. "
                        + "The service validates the persisted square-single-cell-ground.v1 or square-single-cell-ground.v2 BoardMovementProfile: all subjects occupy one cell, "
                        + "feetPerCell is 5, and ordinary ground movement requires explicitly traversable cells. v2 requires explicit difficultCells; "
                        + "entering difficult terrain costs 10 feet orthogonally or 15 feet diagonally, with physical diagonal parity retained across MOVE commands. "
                        + "Armor/load exemptions never waive terrain costs; no map glyph or client command grants terrain immunity. "
                        + "The explicit subject binding uses encounterEntryId for NPCs and characterId for PCs, never a template or name; "
                        + "a PC binding cannot use encounterEntryId. PC movement uses a revision-bound frozen allowance from the existing "
                        + "StatBlock: Small/Medium size, baseSpeed 5..1000 feet in increments of 5, a single plain recorded Strength, "
                        + "light/medium/heavy recorded loads and at most one ordinary worn armor row of quantity one. Medium/heavy armor "
                        + "or load applies the PF1e reduced-speed table once, without stacking, only for base speeds 5..120. Overloaded "
                        + "weight, unknown armor and unresolved racial specialAbilities during reduction are unsupported. "
                        + "Race.armorLoadMovementPolicy may explicitly review racial prose: STANDARD uses ordinary reductions; "
                        + "IGNORE_ARMOR_AND_LOAD_REDUCTION preserves recorded base speed but never permits overload or other modifiers. "
                        + "Null/UNREVIEWED never infer immunity from names or prose. Configure the persisted race, not the combat command. "
                        + "Explicit stored MITHRIL_SCALE_MAIL is nonreducing for armor movement only; recorded load still applies. "
                        + "No material-name inference or automatic weight halving. Recorded item weights are pounds counted once; "
                        + "GP currency is 50 coins per pound. "
                        + "Speed/Strength/size/conditional modifiers are unsupported; no race or default-speed guesses. "
                        + "ordinaryGroundAllowanceFeet is read-only backend state, never a client-supplied command or movement field. "
                        + "GM authorizes unmodeled posture and opportunity attacks. No run, charge, flight, swim, climb, terrain exemptions "
                        + "or larger footprints. Retry the identical command "
                        + "ID/payload to receive the original durable result; do not undo or re-execute it through other tools.", """
            {"type":"object","additionalProperties":false,"properties":{
              "tracker_id":{"type":"integer","minimum":1,"maximum":9007199254740991},
              "command":{"type":"object","additionalProperties":false,"properties":{
                "schemaVersion":{"type":"string","const":"elthoria.combat-command.v1"},
                "campaignId":{"type":"integer","minimum":1,"maximum":9007199254740991},
                "commandId":{"type":"string","minLength":1,"maxLength":128,"pattern":"^[A-Za-z0-9][A-Za-z0-9._:-]{0,127}$"},
                "expectedRevision":{"type":"string","minLength":1,"maxLength":200},
                "type":{"type":"string","enum":["end_turn","spend_action","adjudicate_damage","adjudicate_healing","expend_prepared_spell","adjudicate_npc_melee","adjudicate_npc_full_attack","adjudicate_npc_move","adjudicate_pc_move"]},
                "actorEntryId":{"type":"integer","minimum":1,"maximum":9007199254740991},
                "targetEntryId":{"type":["integer","null"],"minimum":1,"maximum":9007199254740991},
                "amount":{"type":["integer","null"],"minimum":1,"maximum":1000000},
                "actionType":{"type":["string","null"],"enum":["STANDARD","MOVE","FULL_ROUND","SWIFT",null]},
                "preparedSpellId":{"type":["integer","null"],"minimum":1,"maximum":9007199254740991},
                "meleeAttackIndex":{"type":["integer","null"],"minimum":0,"maximum":63},
                "movement":{"type":["object","null"],"additionalProperties":false,"properties":{
                  "savedGridId":{"type":"integer","minimum":1,"maximum":9007199254740991},
                  "boardRevision":{"type":"string","minLength":1,"maxLength":200},
                  "subjectId":{"type":"string","minLength":1,"maxLength":256},
                  "path":{"type":"array","minItems":2,"maxItems":201,"items":{
                    "type":"object","additionalProperties":false,"properties":{
                      "x":{"type":"integer","minimum":0,"maximum":2147483647},
                      "y":{"type":"integer","minimum":0,"maximum":2147483647}},"required":["x","y"]}}},
                  "required":["savedGridId","boardRevision","subjectId","path"]}},
               "required":["schemaVersion","campaignId","commandId","expectedRevision","type","actorEntryId"]}},
             "required":["tracker_id","command"]}
            """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> combatCommandResult(() -> {
            requireCommandArguments(args, Set.of("tracker_id", "command"));
            long trackerId = commandIdentity(args.get("tracker_id"), "tracker_id");
            if (!(args.get("command") instanceof Map<?, ?>))
                throw new Failure(400, "invalid_combat_command", "command must be an object with exact camelCase fields");
            Command command;
            try { command = CombatCommandController.parseCommand(objectMapper.writeValueAsString(args.get("command"))); }
            catch (JsonProcessingException error) {
                throw new Failure(400, "invalid_combat_command", "Invalid combat command JSON");
            }
            long campaignId = commandIdentity(command.campaignId(), "campaignId");
            requireCampaignId(Map.of("campaign_id", campaignId));
            return commandService().execute(trackerId, command);
        }));
    }

    private CombatCommandService commandService() {
        if (combatCommandService == null)
            throw new Failure(503, "combat_commands_unavailable", "Combat command service is unavailable");
        return combatCommandService;
    }

    private CallToolResult combatCommandResult(Supplier<Object> operation) {
        try { return McpToolRegistry.successResult(operation.get(), objectMapper); }
        catch (Failure error) {
            CallToolResult payload = McpToolRegistry.successResult(Map.of(
                    "status", error.status(), "code", error.code(), "message", error.getMessage()), objectMapper);
            return new CallToolResult(payload.content(), true);
        } catch (IllegalArgumentException error) { return McpToolRegistry.errorResult(error.getMessage()); }
    }

    private static void requireCommandArguments(Map<String, Object> args, Set<String> fields) {
        if (args == null || !args.keySet().equals(fields))
            throw new Failure(400, "invalid_combat_command", "Explicit combat command arguments required; unknown fields are not allowed");
    }

    private static long commandIdentity(Object value, String field) {
        if (!(value instanceof Byte || value instanceof Short || value instanceof Integer
                || value instanceof Long || value instanceof BigInteger))
            throw new Failure(400, "invalid_combat_command", "Positive safe-integer " + field + " is required");
        try {
            long id = new BigInteger(value.toString()).longValueExact();
            if (id < 1 || id > 9_007_199_254_740_991L) throw new ArithmeticException();
            return id;
        } catch (ArithmeticException error) {
            throw new Failure(400, "invalid_combat_command", "Positive safe-integer " + field + " is required");
        }
    }

    // ==================== Combat/Initiative Tools ====================

    private McpServerFeatures.SyncToolSpecification startCombatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "encounter_id": {
                        "type": "integer",
                        "description": "Optional encounter ID to load NPCs from"
                    },
                    "character_ids": {
                        "type": "array",
                        "items": {"type": "integer"},
                        "description": "Array of player character IDs to add to combat"
                    },
                    "roll_initiative": {
                        "type": "boolean",
                        "description": "Whether to automatically roll initiative for all combatants (default true)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "start_combat",
                "Start a new combat encounter with optional characters and NPCs",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                Long encounterId = McpToolRegistry.getOptionalLong(args, "encounter_id");
                boolean rollInit = McpToolRegistry.getBoolean(args, "roll_initiative", true);

                @SuppressWarnings("unchecked")
                List<Object> charIdList = (List<Object>) args.get("character_ids");
                List<Long> characterIds = new ArrayList<>();
                if (charIdList != null) {
                    for (Object id : charIdList) {
                        if (id instanceof Number) {
                            characterIds.add(((Number) id).longValue());
                        }
                    }
                }

                // Use service to start tracker with encounter and characters
                InitiativeTracker tracker;
                if (rollInit) {
                    tracker = initiativeTrackerService.startInitiativeTracker(
                            campaignId,
                            encounterId,
                            characterIds,
                            new HashMap<>()
                    );
                } else {
                    tracker = initiativeTrackerService.startInitiativeTracker(
                            campaignId,
                            encounterId,
                            characterIds,
                            new HashMap<>(),
                            false
                    );
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("tracker_id", tracker.getId());
                result.put("campaign_id", campaignId);
                result.put("combatants", tracker.getEntries().size());
                result.put("tracker", tracker.mapToDTO(true));

                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.createUndoInfo("initiative_tracker", tracker.getId());
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification endCombatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID to end (optional, uses current tracker if not specified)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "end_combat",
                "End the current combat encounter and clear the initiative tracker",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                InitiativeTracker trackerToEnd = resolveTracker(args, campaignId, false, true);
                Long trackerId = trackerToEnd == null ? null : trackerToEnd.getId();

                // Capture state before clearing for undo
                if (trackerToEnd != null) {
                    initiativeTrackerService.clearInitiative(trackerId, campaignId);
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("ended", trackerId != null);
                result.put("tracker_id", trackerId);
                result.put("campaign_id", campaignId);

                // End combat is destructive but not easily undoable (we clear state)
                // Mark as not undoable since we can't easily recreate the tracker
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.successResult(result, objectMapper));
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification addCombatantTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker if not specified)"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Player character ID to add"
                    },
                    "encounter_entry_id": {
                        "type": "integer",
                        "description": "Campaign-owned NPC encounter entry, distinct from its bestiary template"
                    },
                    "npc_id": {
                        "type": "integer",
                        "description": "NPC ID to add"
                    },
                    "name": {
                        "type": "string",
                        "description": "Custom name for the combatant (for ad-hoc enemies)"
                    },
                    "initiative_bonus": {
                        "type": "integer",
                        "description": "Initiative bonus for a custom name (defaults to 0)"
                    },
                    "is_player": {
                        "type": "boolean",
                        "description": "Whether this is a player character (default false for custom)"
                    },
                    "roll_initiative": {
                        "type": "boolean",
                        "description": "Whether to immediately roll initiative (default true)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "add_combatant",
                "Add exactly one character, NPC, or custom-named combatant to the initiative tracker",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                Long characterId = McpToolRegistry.getOptionalLong(args, "character_id");
                Long npcId = McpToolRegistry.getOptionalLong(args, "npc_id");
                Long encounterEntryId = McpToolRegistry.getOptionalLong(args, "encounter_entry_id");
                String customName = McpToolRegistry.getOptionalString(args, "name");
                Integer initBonus = McpToolRegistry.getOptionalInt(args, "initiative_bonus");
                boolean isPlayer = McpToolRegistry.getBoolean(args, "is_player", false);
                boolean rollInit = McpToolRegistry.getBoolean(args, "roll_initiative", true);

                String name;
                int initiativeBonus;
                long entityId;

                int selectorCount = (characterId == null ? 0 : 1)
                        + (npcId == null ? 0 : 1)
                        + (encounterEntryId == null ? 0 : 1)
                        + (customName == null || customName.isBlank() ? 0 : 1);
                if (selectorCount != 1) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult(
                                    "Provide exactly one of character_id, npc_id, encounter_entry_id, or name"));
                }

                if (characterId != null) {
                    // Add player character
                    RPGCharacter character = requireCampaignCharacter(campaignId, characterId);
                    name = character.getName() != null ? character.getName() : "Unknown Character";
                    initiativeBonus = character.calculateInitiativeBonus();
                    entityId = characterId;
                    isPlayer = true;
                } else if (npcId != null) {
                    // Add NPC
                    var npc = npcService.getNPCById(npcId)
                            .orElseThrow(() -> new RuntimeException("NPC not found: " + npcId));
                    name = npc.getName() != null ? npc.getName() : "Unknown NPC";
                    // Parse initiative modifier from string (e.g., "+5" or "5")
                    initiativeBonus = 0;
                    String initMod = npc.getInitiativeModifier();
                    if (initMod != null && !initMod.isEmpty()) {
                        try {
                            initiativeBonus = Integer.parseInt(initMod.replace("+", "").trim());
                        } catch (NumberFormatException e) {
                            // Use 0 if parsing fails
                        }
                    }
                    entityId = npcId;
                    isPlayer = false;
                } else if (encounterEntryId != null) {
                    // The scoped service resolves all authoritative fields from the instance.
                    name = "Encounter NPC";
                    initiativeBonus = 0;
                    entityId = 0;
                    isPlayer = false;
                } else {
                    // Custom combatant
                    name = customName;
                    initiativeBonus = initBonus != null ? initBonus : 0;
                    entityId = System.currentTimeMillis(); // Generate unique ID for custom
                }

                InitiativeEntry entry = InitiativeEntry.builder()
                        .initiativeBonus(initiativeBonus)
                        .isPlayer(isPlayer)
                        .entityId(entityId)
                        .verifiedCharacterId(characterId)
                        .encounterEntryId(encounterEntryId)
                        .name(name)
                        .turnNumber(1)
                        .totalTurns(1)
                        .build();
                Long requestedTrackerId = McpToolRegistry.getOptionalLong(args, "tracker_id");
                InitiativeTracker tracker = initiativeTrackerService.addEntry(
                        requestedTrackerId, campaignId, entry, rollInit);
                Long savedEntryId = entry.getId();

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("added", true);
                result.put("name", entry.getName());
                result.put("entity_id", entry.getEntityId());
                result.put("encounter_entry_id", entry.getEncounterEntryId());
                result.put("entry_id", savedEntryId);
                result.put("initiative_roll", entry.getInitiativeRoll());
                result.put("initiative_bonus", entry.getInitiativeBonus());
                result.put("total_initiative", entry.getTotalInitiative());
                result.put("tracker_id", tracker.getId());
                result.put("campaign_id", campaignId);

                // Undo will remove this entry
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("tracker_id", tracker.getId());
                undoParams.put("entry_id", savedEntryId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("initiative_entry", undoParams);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeCombatantTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker)"
                    },
                    "entry_id": {
                        "type": "integer",
                        "description": "Initiative entry ID to remove"
                    },
                    "encounter_entry_id": {
                        "type": "integer",
                        "description": "NPC instance entry ID (selects within this campaign tracker)"
                    },
                    "entity_id": {
                        "type": "integer",
                        "description": "Entity ID (character or NPC) to remove"
                    },
                    "name": {
                        "type": "string",
                        "description": "Name of combatant to remove (removes first match)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "remove_combatant",
                "Remove a combatant using exactly one of entry ID, entity ID, or name",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                Long entryId = McpToolRegistry.getOptionalLong(args, "entry_id");
                Long entityId = McpToolRegistry.getOptionalLong(args, "entity_id");
                Long encounterEntryId = McpToolRegistry.getOptionalLong(args, "encounter_entry_id");
                String name = McpToolRegistry.getOptionalString(args, "name");

                int selectorCount = (entryId == null ? 0 : 1)
                        + (entityId == null ? 0 : 1)
                        + (encounterEntryId == null ? 0 : 1)
                        + (name == null || name.isBlank() ? 0 : 1);
                if (selectorCount != 1) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult(
                                    "Provide exactly one of entry_id, encounter_entry_id, entity_id, or name"));
                }

                InitiativeTracker tracker = resolveTracker(args, campaignId, false, true);
                if (tracker == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }

                InitiativeEntry toRemove = encounterEntryId == null
                        ? initiativeTrackerService.findEntry(tracker, entryId, entityId, name)
                        : initiativeTrackerService.findEntry(tracker, entryId, entityId, name, encounterEntryId);

                if (toRemove == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Combatant not found in tracker"));
                }

                // Capture entry state for undo (to re-add)
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("tracker_id", tracker.getId());
                previousState.put("entry_id", toRemove.getId());
                previousState.put("name", toRemove.getName());
                previousState.put("entity_id", toRemove.getEntityId());
                previousState.put("encounter_entry_id", toRemove.getEncounterEntryId());
                previousState.put("initiative_roll", toRemove.getInitiativeRoll());
                previousState.put("initiative_bonus", toRemove.getInitiativeBonus());
                previousState.put("total_initiative", toRemove.getTotalInitiative());
                previousState.put("is_player", toRemove.isPlayer());

                String removedName = toRemove.getName();
                tracker = initiativeTrackerService.removeEntry(tracker.getId(), campaignId, toRemove.getId());

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("removed", true);
                result.put("name", removedName);
                result.put("remaining_combatants", tracker.getEntries().size());

                // Undo will re-add this entry
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.addRelationUndoInfo("initiative_entry", previousState);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification rollInitiativeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker)"
                    },
                    "entry_id": {
                        "type": "integer",
                        "description": "Specific entry ID to roll for"
                    },
                    "encounter_entry_id": {
                        "type": "integer",
                        "description": "NPC instance entry ID (selects within this campaign tracker)"
                    },
                    "entity_id": {
                        "type": "integer",
                        "description": "Entity ID to roll for"
                    },
                    "name": {
                        "type": "string",
                        "description": "Name of combatant to roll for"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "roll_initiative",
                "Roll initiative for exactly one combatant selected by entry ID, entity ID, or name",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                Long entryId = McpToolRegistry.getOptionalLong(args, "entry_id");
                Long entityId = McpToolRegistry.getOptionalLong(args, "entity_id");
                Long encounterEntryId = McpToolRegistry.getOptionalLong(args, "encounter_entry_id");
                String name = McpToolRegistry.getOptionalString(args, "name");

                int selectorCount = (entryId == null ? 0 : 1)
                        + (entityId == null ? 0 : 1)
                        + (encounterEntryId == null ? 0 : 1)
                        + (name == null || name.isBlank() ? 0 : 1);
                if (selectorCount != 1) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult(
                                    "Provide exactly one of entry_id, encounter_entry_id, entity_id, or name"));
                }

                InitiativeTracker tracker = resolveTracker(args, campaignId, false, true);
                if (tracker == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }

                InitiativeEntry entry = encounterEntryId == null
                        ? initiativeTrackerService.findEntry(tracker, entryId, entityId, name)
                        : initiativeTrackerService.findEntry(tracker, entryId, entityId, name, encounterEntryId);
                if (entry == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Combatant not found"));
                }

                // Capture previous initiative for undo
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("tracker_id", tracker.getId());
                previousState.put("entry_id", entry.getId());
                previousState.put("previous_roll", entry.getInitiativeRoll());
                previousState.put("previous_total", entry.getTotalInitiative());

                entry = initiativeTrackerService.rollInitiative(tracker.getId(), campaignId, entry.getId());

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("name", entry.getName());
                result.put("roll", entry.getInitiativeRoll());
                result.put("bonus", entry.getInitiativeBonus());
                result.put("total", entry.getTotalInitiative());

                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("initiative_entry", entry.getId(), previousState);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification rerollInitiativeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "reroll_initiative",
                "Reroll initiative for all combatants and re-sort the turn order",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);

                InitiativeTracker tracker = resolveTracker(args, campaignId, false, true);
                if (tracker == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }

                // Capture all previous initiatives for undo
                List<Map<String, Object>> previousInitiatives = new ArrayList<>();
                for (InitiativeEntry entry : tracker.getEntries()) {
                    Map<String, Object> prevEntry = new LinkedHashMap<>();
                    prevEntry.put("entry_id", entry.getId());
                    prevEntry.put("roll", entry.getInitiativeRoll());
                    prevEntry.put("total", entry.getTotalInitiative());
                    previousInitiatives.add(prevEntry);
                }
                int previousCurrentTurn = tracker.getCurrentTurn();

                List<Long> originalOrder = tracker.getEntries().stream().map(InitiativeEntry::getId).toList();
                tracker = initiativeTrackerService.rerollInitiative(tracker.getId(), campaignId);
                List<Map<String, Object>> rolls = new ArrayList<>();
                for (Long id : originalOrder) {
                    InitiativeEntry entry = initiativeTrackerService.findEntry(tracker, id, null, null);
                    if (entry == null) continue;
                    Map<String, Object> rollResult = new LinkedHashMap<>();
                    rollResult.put("name", entry.getName());
                    rollResult.put("roll", entry.getInitiativeRoll());
                    rollResult.put("bonus", entry.getInitiativeBonus());
                    rollResult.put("total", entry.getTotalInitiative());
                    rolls.add(rollResult);
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("rerolled", true);
                result.put("combatants", rolls.size());
                result.put("rolls", rolls);
                result.put("turn_order", tracker.getEntries().stream()
                        .map(e -> Map.of("name", e.getName(), "initiative", e.getTotalInitiative()))
                        .toList());

                // Reroll all is complex to undo - mark as not undoable for now
                // Could implement but would require storing all previous initiatives
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("tracker_id", tracker.getId());
                previousState.put("initiatives", previousInitiatives);
                previousState.put("current_turn", previousCurrentTurn);

                // Mark as not undoable since restoring all initiatives is complex
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.successResult(result, objectMapper));
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification setInitiativeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker)"
                    },
                    "entry_id": {
                        "type": "integer",
                        "description": "Specific entry ID to set"
                    },
                    "encounter_entry_id": {
                        "type": "integer",
                        "description": "NPC instance entry ID (selects within this campaign tracker)"
                    },
                    "entity_id": {
                        "type": "integer",
                        "description": "Entity ID to set"
                    },
                    "name": {
                        "type": "string",
                        "description": "Name of combatant to set"
                    },
                    "initiative": {
                        "type": "integer",
                        "description": "Total initiative value to set"
                    },
                    "roll": {
                        "type": "integer",
                        "description": "Initiative roll value (will calculate total from bonus)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "set_initiative",
                "Set initiative for exactly one combatant using exactly one of total initiative or roll",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                Long entryId = McpToolRegistry.getOptionalLong(args, "entry_id");
                Long entityId = McpToolRegistry.getOptionalLong(args, "entity_id");
                Long encounterEntryId = McpToolRegistry.getOptionalLong(args, "encounter_entry_id");
                String name = McpToolRegistry.getOptionalString(args, "name");
                Integer initiative = McpToolRegistry.getOptionalInt(args, "initiative");
                Integer roll = McpToolRegistry.getOptionalInt(args, "roll");

                if ((initiative == null) == (roll == null)) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult(
                                    "Provide exactly one of initiative or roll"));
                }

                int selectorCount = (entryId == null ? 0 : 1)
                        + (entityId == null ? 0 : 1)
                        + (encounterEntryId == null ? 0 : 1)
                        + (name == null || name.isBlank() ? 0 : 1);
                if (selectorCount != 1) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult(
                                    "Provide exactly one of entry_id, encounter_entry_id, entity_id, or name"));
                }

                InitiativeTracker tracker = resolveTracker(args, campaignId, false, true);
                if (tracker == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }

                InitiativeEntry entry = encounterEntryId == null
                        ? initiativeTrackerService.findEntry(tracker, entryId, entityId, name)
                        : initiativeTrackerService.findEntry(tracker, entryId, entityId, name, encounterEntryId);
                if (entry == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Combatant not found"));
                }

                // Capture previous state for undo
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("tracker_id", tracker.getId());
                previousState.put("entry_id", entry.getId());
                previousState.put("previous_roll", entry.getInitiativeRoll());
                previousState.put("previous_total", entry.getTotalInitiative());

                entry = initiativeTrackerService.setInitiative(
                        tracker.getId(), campaignId, entry.getId(), roll, initiative);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("name", entry.getName());
                result.put("roll", entry.getInitiativeRoll());
                result.put("bonus", entry.getInitiativeBonus());
                result.put("total", entry.getTotalInitiative());

                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("initiative_entry", entry.getId(), previousState);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification listCombatantsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Initiative tracker ID (optional, uses current tracker)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_combatants",
                "List all combatants in the current initiative order",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long campaignId = requireCampaignId(args);

                        InitiativeTracker tracker = resolveTracker(
                                args, campaignId, false, false);
                        if (tracker == null) {
                            return McpToolRegistry.successResult(Map.of(
                                    "active", false,
                                    "message", "No active combat for campaign"
                            ), objectMapper);
                        }

                        List<Map<String, Object>> combatants = new ArrayList<>();
                        int position = 0;
                        for (InitiativeEntry entry : tracker.getEntries()) {
                            Map<String, Object> combatant = new LinkedHashMap<>();
                            combatant.put("position", position);
                            combatant.put("entry_id", entry.getId());
                            combatant.put("entity_id", entry.getEntityId());
                            combatant.put("encounter_entry_id", entry.getEncounterEntryId());
                            combatant.put("name", entry.getName());
                            combatant.put("initiative", entry.getTotalInitiative());
                            combatant.put("roll", entry.getInitiativeRoll());
                            combatant.put("bonus", entry.getInitiativeBonus());
                            combatant.put("is_player", entry.isPlayer());
                            combatant.put("current_turn", position == tracker.getCurrentTurn());
                            combatants.add(combatant);
                            position++;
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("active", true);
                        result.put("tracker_id", tracker.getId());
                        result.put("campaign_id", tracker.getGameId());
                        result.put("current_turn", tracker.getCurrentTurn());
                        result.put("round", tracker.getRoundNumber());
                        result.put("combatants", combatants);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper method to find an entry by various identifiers
    private Long requireCampaignId(Map<String, Object> args) {
        Long campaignId = activeSessionContext.resolveCampaignId(
                McpToolRegistry.getOptionalLong(args, "campaign_id"));
        if (campaignId == null) {
            throw new IllegalArgumentException(
                    "campaign_id is required when no session campaign is active");
        }
        return campaignId;
    }

    private InitiativeTracker resolveTracker(
            Map<String, Object> args,
            Long campaignId,
            boolean createWhenMissing,
            boolean forUpdate) {
        Long trackerId = McpToolRegistry.getOptionalLong(args, "tracker_id");
        if (trackerId != null) {
            return forUpdate
                    ? initiativeTrackerService.requireForGameForUpdate(trackerId, campaignId)
                    : initiativeTrackerService.requireForGame(trackerId, campaignId);
        }
        if (createWhenMissing) {
            return initiativeTrackerService.getOrCreateActiveForGameForUpdate(campaignId);
        }
        Optional<InitiativeTracker> active = forUpdate
                ? initiativeTrackerService.findActiveForGameForUpdate(campaignId)
                : initiativeTrackerService.findActiveForGame(campaignId);
        return active.orElse(null);
    }

    private RPGCharacter requireCampaignCharacter(Long campaignId, Long characterId) {
        return characterRepository.findByIdAndGameId(characterId, campaignId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Character not found for campaign: " + characterId));
    }

    // ==================== Turn Management Tools ====================

    private McpServerFeatures.SyncToolSpecification nextTurnTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Optional initiative tracker ID; defaults to campaign's active tracker"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool(
                "next_turn",
                "Advance to the next combatant's turn",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                InitiativeTracker trackerBefore = resolveTracker(
                        args, campaignId, false, true);
                if (trackerBefore == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }
                Long trackerId = trackerBefore.getId();

                // Capture current turn for undo
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("campaign_id", campaignId);
                previousState.put("tracker_id", trackerId);
                previousState.put("previous_turn", trackerBefore.getCurrentTurn());
                previousState.put("previous_round", trackerBefore.getRoundNumber());

                InitiativeTracker tracker = initiativeTrackerService.nextTurn(trackerId, campaignId);

                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("initiative_tracker", trackerId, previousState);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(tracker.mapToDTO(true), objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification previousTurnTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Optional initiative tracker ID; defaults to campaign's active tracker"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool(
                "previous_turn",
                "Go back to the previous combatant's turn",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long campaignId = requireCampaignId(args);
                InitiativeTracker trackerBefore = resolveTracker(
                        args, campaignId, false, true);
                if (trackerBefore == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(
                            McpToolRegistry.errorResult("No active combat tracker for campaign"));
                }
                Long trackerId = trackerBefore.getId();

                // Capture current turn for undo
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("campaign_id", campaignId);
                previousState.put("tracker_id", trackerId);
                previousState.put("previous_turn", trackerBefore.getCurrentTurn());
                previousState.put("previous_round", trackerBefore.getRoundNumber());

                InitiativeTracker tracker = initiativeTrackerService.previousTurn(trackerId, campaignId);

                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("initiative_tracker", trackerId, previousState);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(tracker.mapToDTO(true), objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getCombatStatusTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to active session context)"
                    },
                    "tracker_id": {
                        "type": "integer",
                        "description": "Optional initiative tracker ID; defaults to campaign's active tracker"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_combat_status",
                "Get current combat status including turn order and current combatant",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long campaignId = requireCampaignId(args);
                        InitiativeTracker tracker = resolveTracker(
                                args, campaignId, false, false);

                        if (tracker == null) {
                            return McpToolRegistry.successResult(Map.of(
                                    "active", false,
                                    "campaign_id", campaignId,
                                    "message", "No active combat for campaign"), objectMapper);
                        }

                        InitiativeTrackerDTO dto = tracker.mapToDTO(true);
                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("active", true);
                        result.put("campaign_id", tracker.getGameId());
                        result.put("tracker", dto);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification applyBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to apply"
                    }
                },
                "required": ["character_id", "buff_id"]
            }
            """;

        Tool tool = new Tool(
                "apply_buff",
                "Apply a buff to a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long buffId = McpToolRegistry.getRequiredLong(args, "buff_id");

                // Capture previous state
                Optional<CharacterBuff> existingOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();
                boolean wasExisting = existingOpt.isPresent();
                boolean wasEnabled = wasExisting && existingOpt.get().isEnabled();

                CharacterBuff characterBuff;

                if (existingOpt.isPresent()) {
                    characterBuff = existingOpt.get();
                    if (!characterBuff.isEnabled()) {
                        characterBuff = buffService.toggleBuffForCharacter(characterBuff);
                    }
                } else {
                    // Create new CharacterBuff
                    RPGCharacter character = characterService.getCharacterById(characterId)
                            .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                    Buff buff = buffRepository.findById(buffId)
                            .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                    characterBuff = CharacterBuff.builder()
                            .character(character)
                            .buff(buff)
                            .enabled(true)
                            .build();
                    characterBuff = characterBuffRepository.save(characterBuff);
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("applied", true);
                result.put("character_id", characterId);
                result.put("buff_id", buffId);
                result.put("buff_name", characterBuff.getBuff().getName());

                // Undo will either disable the buff or delete it (if newly created)
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("character_id", characterId);
                undoParams.put("buff_id", buffId);
                undoParams.put("character_buff_id", characterBuff.getId());
                undoParams.put("was_existing", wasExisting);
                undoParams.put("was_enabled", wasEnabled);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.addRelationUndoInfo("character_buff", undoParams);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to remove"
                    }
                },
                "required": ["character_id", "buff_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_buff",
                "Remove a buff from a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long buffId = McpToolRegistry.getRequiredLong(args, "buff_id");

                Optional<CharacterBuff> existingOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();

                // Capture previous state
                boolean wasEnabled = existingOpt.isPresent() && existingOpt.get().isEnabled();
                Long characterBuffId = existingOpt.map(CharacterBuff::getId).orElse(null);

                if (existingOpt.isPresent() && existingOpt.get().isEnabled()) {
                    buffService.toggleBuffForCharacter(existingOpt.get());
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("removed", true);
                result.put("character_id", characterId);
                result.put("buff_id", buffId);

                // Undo will re-enable the buff
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("character_id", characterId);
                undoParams.put("buff_id", buffId);
                undoParams.put("character_buff_id", characterBuffId);
                undoParams.put("was_enabled", wasEnabled);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("character_buff", undoParams);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification toggleBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to toggle"
                    }
                },
                "required": ["character_id", "buff_id"]
            }
            """;

        Tool tool = new Tool(
                "toggle_buff",
                "Toggle a buff on/off for a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long buffId = McpToolRegistry.getRequiredLong(args, "buff_id");

                Optional<CharacterBuff> existingOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();

                // Capture previous state
                boolean wasExisting = existingOpt.isPresent();
                boolean wasEnabled = wasExisting && existingOpt.get().isEnabled();

                CharacterBuff characterBuff;

                if (existingOpt.isPresent()) {
                    characterBuff = buffService.toggleBuffForCharacter(existingOpt.get());
                } else {
                    // Create new CharacterBuff as enabled
                    RPGCharacter character = characterService.getCharacterById(characterId)
                            .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                    Buff buff = buffRepository.findById(buffId)
                            .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                    characterBuff = CharacterBuff.builder()
                            .character(character)
                            .buff(buff)
                            .enabled(true)
                            .build();
                    characterBuff = characterBuffRepository.save(characterBuff);
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("enabled", characterBuff.isEnabled());
                result.put("character_id", characterId);
                result.put("buff_id", buffId);
                result.put("buff_name", characterBuff.getBuff().getName());

                // Undo will toggle again (reversing the toggle) or delete if newly created
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("character_id", characterId);
                undoParams.put("buff_id", buffId);
                undoParams.put("character_buff_id", characterBuff.getId());
                undoParams.put("was_existing", wasExisting);
                undoParams.put("was_enabled", wasEnabled);
                // Toggle is essentially an update operation - undo will restore previous state
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("character_buff", characterBuff.getId(), undoParams);
                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification listActiveBuffsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "list_active_buffs",
                "List all active buffs on a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        List<CharacterBuff> buffs = characterBuffRepository.findByCharacter(character);
                        List<Map<String, Object>> activeBuffs = new ArrayList<>();

                        for (CharacterBuff cb : buffs) {
                            if (cb.isEnabled()) {
                                Map<String, Object> buffInfo = new LinkedHashMap<>();
                                buffInfo.put("id", cb.getBuff().getId());
                                buffInfo.put("name", cb.getBuff().getName());
                                buffInfo.put("description", cb.getBuff().getDescription());
                                activeBuffs.add(buffInfo);
                            }
                        }

                        return McpToolRegistry.successResult(activeBuffs, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }
}
