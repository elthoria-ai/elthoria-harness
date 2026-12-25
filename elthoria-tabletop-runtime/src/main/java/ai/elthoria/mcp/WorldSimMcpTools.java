package ai.elthoria.mcp;

import ai.elthoria.application.port.NarrationGroundingPort;
import ai.elthoria.application.port.QuestGenerationPort;
import ai.elthoria.application.port.SceneMapGenerationPort;
import ai.elthoria.application.port.SimulationCommandPort;
import ai.elthoria.application.port.WorldEntityCommandPort;
import ai.elthoria.application.port.WorldEntityReadPort;
import ai.elthoria.application.port.WorldLoreCommandPort;
import ai.elthoria.application.port.WorldLoreReadPort;
import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.application.port.WorldFactExplanationPort;
import ai.elthoria.application.port.WorldOracleCommandPort;
import ai.elthoria.application.port.WorldOracleReadPort;
import ai.elthoria.application.port.WorldSimulationAdvancePort;
import ai.elthoria.application.port.WorldSimulationArtifactReadPort;
import ai.elthoria.application.port.WorldSimulationChronologyPort;
import ai.elthoria.application.port.WorldSimulationLatestWeekPort;
import ai.elthoria.application.port.WorldSimulationSettingsCommandPort;
import ai.elthoria.application.port.WorldSimulationSettingsReadPort;
import ai.elthoria.application.port.WorldSimulationConflictPort;
import ai.elthoria.application.port.WorldSimulationDecisionWorkbenchPort;
import ai.elthoria.application.port.WorldSimulationThreadTrackerPort;
import ai.elthoria.application.port.WorldSimulationLoreWorkspacePort;
import ai.elthoria.application.port.WorldSimulationNetworkPort;
import ai.elthoria.application.port.WorldSimulationAtlasPort;
import ai.elthoria.application.port.WorldSimulationRumorFeedPort;
import ai.elthoria.application.port.WorldSimulationSocialDirectoryPort;
import ai.elthoria.application.port.WorldSimulationLifecyclePort;
import ai.elthoria.application.port.WorldSimulationOverviewPort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.application.port.WorldSimulationSeedPreviewPort;
import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.SceneGridGenerationRequest;
import ai.elthoria.contracts.simulation.SceneMapGenerationRequest;
import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.contracts.simulation.WorldEntityMutationCommand;
import ai.elthoria.contracts.simulation.WorldEntityMutationResult;
import ai.elthoria.contracts.simulation.WorldEntityCatalog;
import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.contracts.simulation.WorldLorePreviewCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosState;
import ai.elthoria.contracts.simulation.WorldOracleFateCheckCommand;
import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleSnapshot;
import ai.elthoria.contracts.simulation.WorldOracleTableInjectionCommand;
import ai.elthoria.contracts.simulation.WorldOracleTableResult;
import ai.elthoria.contracts.simulation.WorldOracleTableUpdateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.contracts.simulation.WorldSimulationChronology;
import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.contracts.simulation.WorldSimulationSettingUpdate;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsPresetCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;
import ai.elthoria.contracts.simulation.WorldSimulationConflict;
import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;
import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;
import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;
import ai.elthoria.contracts.simulation.WorldSimulationNetwork;
import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;
import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.contracts.simulation.WorldSimulationWeekReport;
import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.WorldSimGraphAndBotFacadeService;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.WorldSimHistoricalGraphQueryService;
import ai.elthoria.worldsim.engine.reasoning.WorldBotStateHookService;
import ai.elthoria.worldsim.engine.reasoning.WorldLiveGraphQueryService;
import ai.elthoria.worldsim.model.AgentPersonalEvent;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTrajectory;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.apache.commons.lang3.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * MCP tools exposing the living world simulation (intrigue graph state, NPC minds, rumors,
 * predicaments) to the AI GM. Read tools resolve the active simulation from the current
 * session's campaign automatically; advance/report tools mutate the sim deliberately.
 */
@Slf4j
@Component
public class WorldSimMcpTools {

    @Autowired
    private WorldSimulationService worldSimulationService;

    @Autowired
    private WorldSimulationLifecyclePort lifecyclePort;

    @Autowired
    private WorldSimulationReferencePort simulationReferencePort;

    @Autowired
    private WorldSimulationSeedPreviewPort seedPreviewPort;

    @Autowired
    private WorldSimulationOverviewPort overviewPort;

    @Autowired
    private WorldSimulationConflictPort conflictPort;

    @Autowired
    private WorldSimulationDecisionWorkbenchPort decisionWorkbenchPort;

    @Autowired
    private WorldSimulationThreadTrackerPort threadTrackerPort;

    @Autowired
    private WorldSimulationLoreWorkspacePort loreWorkspacePort;

    @Autowired
    private WorldSimulationNetworkPort networkPort;

    @Autowired
    private WorldSimulationAtlasPort atlasPort;

    @Autowired
    private WorldSimulationRumorFeedPort rumorFeedPort;

    @Autowired
    private WorldSimulationSocialDirectoryPort socialDirectoryPort;

    @Autowired
    private WorldSimulationChronologyPort chronologyPort;

    @Autowired
    private WorldSimulationLatestWeekPort latestWeekPort;

    @Autowired
    private WorldSimulationSettingsReadPort settingsReadPort;

    @Autowired
    private WorldSimulationSettingsCommandPort settingsCommandPort;

    @Autowired
    private WorldSimulationAdvancePort advancePort;

    @Autowired
    private WorldTravelStatusPort travelStatusPort;

    @Autowired
    private WorldTravelCommandPort travelCommandPort;

    @Autowired
    private WorldOracleReadPort oracleReadPort;

    @Autowired
    private WorldOracleCommandPort oracleCommandPort;

    @Autowired
    private WorldLoreReadPort loreReadPort;

    @Autowired
    private WorldLoreCommandPort loreCommandPort;

    @Autowired
    private WorldEntityCommandPort entityCommandPort;

    @Autowired
    private WorldEntityReadPort entityReadPort;

    @Autowired
    private NarrationGroundingPort narrationGroundingService;

    @Autowired
    private QuestGenerationPort questGenerationService;

    @Autowired
    private SimulationCommandPort simCommandService;

    @Autowired
    private WorldEventLogReadPort eventLogService;

    @Autowired
    private WorldSimulationArtifactReadPort artifactReadPort;

    @Autowired
    private WorldSimHistoricalGraphQueryService historicalGraphQueryService;

    @Autowired
    private WorldSimGraphAndBotFacadeService graphAndBotFacade;

    @Autowired
    private WorldFactExplanationPort factExplanationPort;

    @Autowired
    private SceneMapGenerationPort sceneMapGenerationPort;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                overviewTool(),
                conflictsTool(),
                chronologyTool(),
                latestWeekTool(),
                settingsWorkspaceTool(),
                updateSettingsTool(),
                decisionWorkbenchTool(),
                threadTrackerTool(),
                loreWorkspaceTool(),
                travelStatusTool(),
                planTravelTool(),
                cancelTravelTool(),
                worldAtlasTool(),
                socialDirectoryTool(),
                worldNetworkTool(),
                intrigueGraphTool(),
                worldSimArtifactsTool(),
                worldSimArtifactTool(),
                worldSimPlansTool(),
                worldSimUnifiedGraphTool(),
                historicalGraphQueryTool(),
                npcWorldContextTool(),
                predicamentsTool(),
                rumorsTool(),
                explainFactTool(),
                generateSceneMapTool(),
                generateSceneGridTool(),
                validateLoreConstraintsTool(),
                resolveLoreConstraintTool(),
                advanceWeekTool(),
                reportWorldEventTool(),
                oracleStateTool(),
                injectOracleTableTool(),
                updateOracleTableTool(),
                setChaosFactorTool(),
                fateCheckTool(),
                validateNarrationTool(),
                generateQuestHooksTool(),
                materializeQuestHookTool(),
                applyNpcPersonalEventTool(),
                previewWorldSimSeedTool(),
                createWorldSimTool(),
                setPrimaryWorldTool(),
                listWorldEntitiesTool(),
                addWorldEntityTool(),
                updateWorldEntityTool(),
                removeWorldEntityTool(),
                ingestWorldLoreTool(),
                worldScenesTool(),
                worldPlaceProfileTool(),
                runSimCommandTool(),
                worldEventLogTool(),
                liveGraphQueryTool(),
                analyzeWorldHealthTool(),
                discoverWorldRelationsTool(),
                checkWorldEntityAdmissionTool(),
                previewWorldEntityImpactTool(),
                submitBotObservationTool(),
                evaluateBotActionTool(),
                botDeltaFeedTool()
        );
    }

    // ------------------------------------------------------------------
    // Simulation resolution
    // ------------------------------------------------------------------

    private WorldSimulationReference resolveSim(Map<String, Object> args) {
        Long simulationId = safeOptionalLong(args, "simulation_id");
        if (simulationId != null) {
            return simulationReferencePort.simulation(simulationId);
        }
        Long campaignId = safeOptionalLong(args, "campaign_id");
        if (campaignId == null) {
            ActiveSessionContext.SessionState state = activeSessionContext.get();
            campaignId = state != null ? state.getCampaignId() : null;
        }
        return campaignId != null ? simulationReferencePort.activeForGame(campaignId) : null;
    }

    private static Long safeOptionalLong(Map<String, Object> args, String key) {
        if (args == null || !args.containsKey(key)) {
            return null;
        }
        return McpToolRegistry.getOptionalLong(args, key);
    }

    private static Double optionalDouble(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static final String NO_SIM_MESSAGE =
            "No running world simulation exists for this campaign. "
                    + "Use create_world_sim with this campaign_id (create_game first if needed).";

    // ------------------------------------------------------------------
    // get_world_sim_overview
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification overviewTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_overview",
                "Get the living world simulation's current state summary: week, season, realm stability, "
                        + "collapse risk, war/famine pressure, party reputation, active situation/rumor counts, "
                        + "terminal-state forecasts, and what the world currently hinges on. "
                        + "Call this FIRST before narrating world events so your fiction matches the simulated truth.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationOverview overview = overviewPort.read(sim.simulationId());
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("schemaVersion", overview.schemaVersion());
                result.put("simulationId", overview.simulationId());
                result.put("name", overview.name());
                result.put("week", overview.week());
                result.put("season", overview.season());
                if (overview.realm() != null) {
                    result.put("realm", Map.of(
                            "stability", round(overview.realm().stability()),
                            "legitimacy", round(overview.realm().legitimacy()),
                            "collapseRisk", round(overview.realm().collapseRisk()),
                            "successionPressure", round(overview.realm().successionPressure())));
                }
                result.put("macro", Map.of(
                        "warPrevalence", round(overview.macro().warPrevalence()),
                        "faminePressure", round(overview.macro().faminePressure()),
                        "plaguePressure", round(overview.macro().plaguePressure()),
                        "tradeConnectivity", round(overview.macro().tradeConnectivity())));
                result.put("partyReputation", round(overview.partyReputation()));
                Map<String, Object> travelContext = new LinkedHashMap<>();
                travelContext.put("currentRegionId", overview.travel().currentRegionId());
                travelContext.put("currentHexCoordinate", overview.travel().currentHexCoordinate());
                travelContext.put("currentSettlementId", overview.travel().currentSettlementId());
                if (overview.travel().activeTravel() != null) {
                    travelContext.put("activeTravel", overview.travel().activeTravel());
                }
                result.put("travel", travelContext);
                Map<String, Object> mapContext = new LinkedHashMap<>();
                mapContext.put("mapEntityId", overview.map().mapEntityId());
                mapContext.put("managedMapEntityIds", overview.map().managedMapEntityIds());
                mapContext.put("regions", overview.map().regions().stream()
                        .map(region -> {
                            Map<String, Object> regionInfo = new LinkedHashMap<>();
                            regionInfo.put("name", region.name());
                            regionInfo.put("hexCount", region.hexCount());
                            regionInfo.put("unrest", round(region.unrest()));
                            regionInfo.put("fear", round(region.fear()));
                            return regionInfo;
                        })
                        .toList());
                mapContext.put("settlements", overview.map().settlements().stream()
                        .map(settlement -> {
                            Map<String, Object> settlementInfo = new LinkedHashMap<>();
                            settlementInfo.put("name", settlement.name());
                            settlementInfo.put("hex", settlement.hex());
                            settlementInfo.put("security", round(settlement.security()));
                            settlementInfo.put("unrestRisk", round(settlement.unrestRisk()));
                            return settlementInfo;
                        })
                        .toList());
                result.put("map", mapContext);
                result.put("activeAgents", overview.counts().activeAgents());
                result.put("activeSituations", overview.counts().activeSituations());
                result.put("activeRumors", overview.counts().activeRumors());
                result.put("activeSecrets", overview.counts().activeSecrets());
                result.put("loreObjectCount", overview.counts().loreObjects());
                Map<String, Object> oracleInfo = new LinkedHashMap<>();
                oracleInfo.put("chaosFactor", overview.oracle().chaosFactor());
                oracleInfo.put("autoAdjustChaos", overview.oracle().autoAdjustChaos());
                if (!overview.oracle().activeConcepts().isEmpty()) {
                    oracleInfo.put("activeConcepts", overview.oracle().activeConcepts().stream()
                            .map(concept -> Map.of(
                                    "concept", concept.concept(),
                                    "magnitude", round(concept.magnitude())))
                            .toList());
                }
                if (!overview.oracle().thisWeeksDecrees().isEmpty()) {
                    oracleInfo.put("thisWeeksDecrees", overview.oracle().thisWeeksDecrees());
                }
                result.put("oracle", oracleInfo);
                if (overview.latestWeek() != null) {
                    result.put("lastWeekTitle", overview.latestWeek().title());
                    result.put("lastWeekHighlights", overview.latestWeek().highlights());
                    result.put("terminalForecasts", overview.latestWeek().terminalForecasts());
                    if (overview.latestWeek().worldHingesOn() != null) {
                        result.put("worldHingesOn", overview.latestWeek().worldHingesOn());
                    }
                }
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world sim overview: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_conflicts
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification conflictsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_conflicts",
                "Get the versioned conflict projection for the current living world: pressure signals, "
                        + "active situations, deadlines, delayed consequences, and the linked predicament "
                        + "hierarchy. Use this for player-facing conflict dashboards and external integrations.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        conflictPort.read(sim.simulationId()), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world conflicts: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_chronology
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification chronologyTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "event_limit": {
                            "type": "integer",
                            "minimum": 1,
                            "maximum": 500,
                            "description": "Maximum recent simulation-ledger events to include. Defaults to 100."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_chronology",
                "Read the living world's stable week-by-week chronology and recent simulation event ledger. "
                        + "Use this for recaps, integration timelines, and grounding references to prior weeks.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Integer requestedLimit = McpToolRegistry.getOptionalInt(args, "event_limit");
                int eventLimit = requestedLimit == null
                        ? WorldSimulationChronologyPort.DEFAULT_EVENT_LIMIT : requestedLimit;
                WorldSimulationChronology chronology =
                        chronologyPort.read(sim.simulationId(), eventLimit);
                return McpToolRegistry.successResult(chronology, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world chronology: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_latest_week
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification latestWeekTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_latest_week",
                "Read the latest bounded player-facing week reveal for a world simulation: visible "
                        + "event highlights, immediate world changes, and approaching deadlines. "
                        + "This read never returns hidden reasoning or the raw simulation aggregate.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationLatestWeek latestWeek =
                        latestWeekPort.read(sim.simulationId());
                return McpToolRegistry.successResult(latestWeek, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read the latest world week: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_settings / update_world_settings
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification settingsWorkspaceTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_settings",
                "Read the versioned world-simulation settings workspace: supported presets and every "
                        + "catalogued scalar setting grouped for reusable Studio or integration hosts. "
                        + "This does not expose the mutable simulation aggregate.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationSettingsWorkspace workspace =
                        settingsReadPort.read(sim.simulationId());
                return McpToolRegistry.successResult(workspace, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world settings: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification updateSettingsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "preset": {
                            "type": "string",
                            "description": "Optional supported preset to apply. Takes precedence over path/value."
                        },
                        "path": {
                            "type": "string",
                            "description": "Dot-separated catalogued setting path, for example gameplay.difficultyScale."
                        },
                        "number_value": {
                            "type": "number",
                            "description": "Numeric value for a numeric or integer setting."
                        },
                        "boolean_value": {
                            "type": "boolean",
                            "description": "Boolean value for a boolean setting."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "update_world_settings",
                "Apply a supported preset or update one catalogued scalar world-simulation setting. "
                        + "Returns the complete versioned settings workspace after the explicit mutation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String preset = McpToolRegistry.getOptionalString(args, "preset");
                WorldSimulationSettingsWorkspace workspace;
                if (preset != null && !preset.isBlank()) {
                    workspace = settingsCommandPort.applyPreset(
                            sim.simulationId(),
                            new WorldSimulationSettingsPresetCommand(preset)
                    );
                } else {
                    String rawPath = McpToolRegistry.getOptionalString(args, "path");
                    if (rawPath == null || rawPath.isBlank()) {
                        return McpToolRegistry.errorResult(
                                "Provide a supported preset or a catalogued settings path.");
                    }
                    Object value = args.get("boolean_value") instanceof Boolean
                            ? args.get("boolean_value") : args.get("number_value");
                    if (!(value instanceof Number) && !(value instanceof Boolean)) {
                        return McpToolRegistry.errorResult(
                                "Provide number_value or boolean_value for the selected path.");
                    }
                    workspace = settingsCommandPort.update(
                            sim.simulationId(),
                            new WorldSimulationSettingUpdate(
                                    List.of(rawPath.split("\\.")),
                                    value
                            )
                    );
                }
                return McpToolRegistry.successResult(workspace, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to update world settings: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_decisions
    // ------------------------------------------------------------------

    /** Decision-only scope validation: do not change legacy resolution for other world tools. */
    private WorldSimulationReference resolveDecisionSim(Map<String, Object> args) {
        Long simulationId = decisionScopeId(args, "simulation_id");
        Long campaignId = decisionScopeId(args, "campaign_id");
        if (simulationId != null) {
            try {
                WorldSimulationReference simulation = simulationReferencePort.simulation(simulationId);
                // Consistency only, not authenticated player authorization.
                return simulation != null && (campaignId == null || campaignId.equals(simulation.gameId()))
                        ? simulation : null;
            } catch (IllegalArgumentException missing) {
                return null;
            }
        }
        if (campaignId == null) {
            ActiveSessionContext.SessionState state = activeSessionContext.get();
            campaignId = state == null ? null : state.getCampaignId();
        }
        try {
            return campaignId == null ? null : simulationReferencePort.activeForGame(campaignId);
        } catch (IllegalArgumentException missing) {
            return null;
        }
    }

    private static Long decisionScopeId(Map<String, Object> args, String key) {
        if (args == null || !args.containsKey(key)) {
            return null;
        }
        if (args.get(key) instanceof Number number) {
            try {
                long value = new BigDecimal(number.toString()).longValueExact();
                if (value > 0 && value <= 9_007_199_254_740_991L) {
                    return value;
                }
            } catch (NumberFormatException | ArithmeticException invalid) {
                // Reject fractions, non-finite numbers and overflow without session fallback.
            }
        }
        throw new IllegalArgumentException(key + " must be a positive safe integer number");
    }

    private McpServerFeatures.SyncToolSpecification decisionWorkbenchTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer", "minimum": 1, "maximum": 9007199254740991,
                            "description": "Optional campaign/game scope; must match an explicit simulation_id. Defaults to the active session only when both IDs are omitted."
                        },
                        "simulation_id": {
                            "type": "integer", "minimum": 1, "maximum": 9007199254740991,
                            "description": "Optional explicit world-simulation ID. Unknown or mismatched scope never falls back to the session."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_decisions",
                "Read the latest versioned, bounded choice workspace for trusted local inspection: options, "
                        + "evidence labels, consequence forecasts, decision paths, and terminal risks. "
                        + "Text may include GM content; this is not a player-visibility boundary. "
                        + "Action affordances are inert suggestions and do not advance the world.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveDecisionSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationDecisionWorkbench workbench =
                        decisionWorkbenchPort.read(sim.simulationId());
                return McpToolRegistry.successResult(workbench, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world decisions: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_threads
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification threadTrackerTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_threads",
                "Read the versioned, bounded story-thread tracker: campaign threads, current "
                        + "story signals, objective progress, emerging connections, and learned "
                        + "director-tuning metadata. Returned affordances are descriptive; this "
                        + "read tool does not mutate feedback, tuning, or simulation state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationThreadTracker tracker =
                        threadTrackerPort.read(sim.simulationId());
                return McpToolRegistry.successResult(tracker, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world threads: " + e.getMessage());
            }
        });
    }


    // ------------------------------------------------------------------
    // get_world_lore_workspace
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification loreWorkspaceTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_lore_workspace",
                "Read the versioned, bounded campaign lore workspace: campaign and inherited "
                        + "global lorebooks, activation state, entry counts, token budgets, and "
                        + "focused REST/MCP affordances. This tool is read-only and does not "
                        + "create, edit, apply, validate, or delete lore.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationLoreWorkspace workspace =
                        loreWorkspacePort.read(sim.simulationId());
                return McpToolRegistry.successResult(workspace, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world lore workspace: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // party travel
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification travelStatusTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_party_travel",
                "Get the party's current world-sim travel state: current region/hex/settlement, active route, "
                        + "and recent travel history. Use this before narrating overland movement.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        travelPayload(travelStatusPort.read(sim.simulationId())), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read party travel: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification planTravelTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "origin_hex": {
                            "type": "string",
                            "description": "Optional origin coordinate as 'x,y'. Defaults to the party's current hex."
                        },
                        "destination_hex": {
                            "type": "string",
                            "description": "Destination coordinate as 'x,y'."
                        },
                        "destination_settlement_id": {
                            "type": "string",
                            "description": "Destination settlement sim id or exact settlement name."
                        },
                        "destination_region_id": {
                            "type": "string",
                            "description": "Destination region sim id; planner targets a settlement/hex in that region."
                        },
                        "destination_ref": {
                            "type": "string",
                            "description": "Flexible destination: hex, settlement id/name, region id, map location id/name, or POI id/name."
                        },
                        "weekly_travel_budget": {
                            "type": "number",
                            "description": "Travel hours available per simulated week. Defaults to 56."
                        },
                        "start": {
                            "type": "boolean",
                            "description": "true (default) starts the route now; false only persists it as a planned route."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "plan_party_travel",
                "Plan a party journey over the active world-sim hex map and optionally start it. Routes use map "
                        + "connections, terrain, travel modifiers, settlements, and regions, and persist in the simulation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldTravelPlanCommand command =
                        WorldTravelPlanCommand.fromCompatibilityMap(args);
                WorldTravelCommandResult result = travelCommandPort.plan(
                        sim.simulationId(), command);
                Map<String, Object> payload = travelPayload(result.status());
                payload.put("plannedTravel", result.travel());
                return McpToolRegistry.successResult(payload, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to plan party travel: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification cancelTravelTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "cancel_party_travel",
                "Cancel the party's active or planned world-sim travel route and persist that cancellation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldTravelCommandResult result = travelCommandPort.cancel(sim.simulationId());
                Map<String, Object> payload = travelPayload(result.status());
                payload.put("cancelledTravel", result.travel());
                return McpToolRegistry.successResult(payload, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to cancel party travel: " + e.getMessage());
            }
        });
    }

    private static Map<String, Object> travelPayload(WorldTravelStatus status) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mapEntityId", status.mapEntityId());
        payload.put("currentRegionId", status.currentRegionId());
        payload.put("currentRegionName", status.currentRegionName());
        payload.put("currentHexCoordinate", status.currentHexCoordinate());
        payload.put("currentSettlementId", status.currentSettlementId());
        payload.put("currentSettlementName", status.currentSettlementName());
        if (!status.currentHexMapAttributes().isEmpty()) {
            payload.put("currentHexMapAttributes", status.currentHexMapAttributes());
        }
        payload.put("activeTravel", status.activeTravel());
        payload.put("travelHistory", status.travelHistory());
        payload.put("simulationId", status.simulationId());
        return payload;
    }

    private static Map<String, Object> oraclePayload(WorldOracleSnapshot snapshot) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("simulationId", snapshot.simulationId());
        payload.put("chaosFactor", snapshot.chaosFactor());
        payload.put("autoAdjustChaos", snapshot.autoAdjustChaos());
        payload.put("tables", snapshot.tables());
        payload.put("recentEvents", snapshot.recentEvents());
        return payload;
    }

    private static Map<String, Object> oracleInjectionPayload(WorldOracleTableResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tableId", result.tableId());
        payload.put("name", result.name());
        payload.put("source", result.source());
        payload.put("concept", result.concept());
        payload.put("magnitude", result.magnitude());
        payload.put("applyTo", result.applyTo());
        payload.put("entryCount", result.entryCount());
        payload.put("chaosFactor", result.chaosFactor());
        return payload;
    }

    private static Map<String, Object> oracleUpdatePayload(WorldOracleTableResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tableId", result.tableId());
        payload.put("name", result.name());
        payload.put("concept", result.concept());
        payload.put("magnitude", result.magnitude());
        payload.put("weight", result.weight());
        payload.put("applyTo", result.applyTo());
        payload.put("domains", result.domains());
        payload.put("entryCount", result.entryCount());
        return payload;
    }

    private static Map<String, Object> oracleChaosPayload(WorldOracleChaosState state) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chaosFactor", state.chaosFactor());
        payload.put("autoAdjustChaos", state.autoAdjustChaos());
        return payload;
    }

    private static Map<String, Object> oracleFatePayload(WorldOracleFateResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("question", result.question());
        payload.put("odds", result.odds());
        payload.put("chaosFactor", result.chaosFactor());
        payload.put("roll", result.roll());
        payload.put("yesTarget", result.yesTarget());
        payload.put("answer", result.answer());
        payload.put("exceptional", result.exceptional());
        payload.put("randomEvent", result.randomEvent());
        if (result.randomEventDetail() != null) {
            payload.put("randomEventDetail", result.randomEventDetail());
        }
        payload.put("loggedAsCanon", result.loggedAsCanon());
        payload.put("narration", result.narration());
        return payload;
    }

    // ------------------------------------------------------------------
    // get_world_atlas / get_world_social_directory / get_world_network / get_intrigue_graph
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification worldAtlasTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_atlas",
                "Read the versioned, bounded atlas of regions, settlements, markets, map binding, "
                        + "party location, and active travel for the living world.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        atlasPort.read(sim.simulationId()), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world atlas: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification socialDirectoryTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_social_directory",
                "Read the versioned, bounded directory of people, factions, party standing, "
                        + "current motivations and plans, faction health, and directed faction relations.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        socialDirectoryPort.read(sim.simulationId()), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to read world social directory: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification worldNetworkTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_network",
                "Read the complete versioned social and intrigue-network projection for a world: "
                        + "party-facing relationship vectors, strongest NPC ties with provenance, "
                        + "the bounded graph, propagation results, derived facts, communities, "
                        + "claim conflicts, and evidence dossiers.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        networkPort.read(sim.simulationId()), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world network: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification intrigueGraphTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "focus": {
                            "type": "string",
                            "description": "Optional node id or NPC name to center on; only nodes within 2 hops are returned."
                        },
                        "edge_types": {
                            "type": "array",
                            "items": { "type": "string" },
                            "description": "Optional edge type filter: relationship, faction_membership, household, location, settlement_region, faction_relation, pressure_exposure, rumor_flow, secret_tie, policy_target, lore_relevance, source_lore, asserts_claim, claims_about, located_in, serves, opposes, descended_from, worships, owns_artifact, contradicts"
                        },
                        "max_nodes": {
                            "type": "integer",
                            "description": "Cap on returned nodes (default 40)"
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_intrigue_graph",
                "Get the current UnifiedGraph-backed intrigue view — the social/political web the world simulation lives on: typed nodes "
                        + "(agents, factions, houses, regions, settlements, situations, rumors, secrets, campaign lore, NPC source lore, structured lore claims, concepts), weighted edges, this week's "
                        + "information/secret propagation results, Louvain community clusters, and FOL-derived facts like "
                        + "LeverageChain(a,b), DoubleAgentRisk(x), LoreClaim(type,a,b), or LoreContradiction(x). Use 'focus' with an NPC name to see one character's web. "
                        + "This is the ground truth for who knows what, who owes whom, and where influence flows; use get_world_sim_unified_graph_archive for persisted graph bytes.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationNetwork network = networkPort.read(sim.simulationId());
                WorldSimulationNetwork.NetworkGraph graph = network.graph();
                if (!graph.available()) {
                    return McpToolRegistry.errorResult(
                            "The simulation has no graph snapshot yet — advance a week first.");
                }
                Integer maxNodesOpt = McpToolRegistry.getOptionalInt(args, "max_nodes");
                int maxNodes = maxNodesOpt == null ? 40 : Math.min(150, Math.max(5, maxNodesOpt));
                List<String> edgeTypes = McpToolRegistry.getOptionalStringList(args, "edge_types");
                String focus = McpToolRegistry.getOptionalString(args, "focus");

                List<WorldSimulationNetwork.Node> nodes = graph.nodes();
                List<WorldSimulationNetwork.Edge> edges = graph.edges();
                if (edgeTypes != null && !edgeTypes.isEmpty()) {
                    edges = edges.stream().filter(e -> edgeTypes.contains(e.type())).toList();
                }
                if (focus != null && !focus.isBlank()) {
                    String focusId = resolveNodeId(graph, focus);
                    if (focusId == null) {
                        return McpToolRegistry.errorResult("No graph node matches '" + focus + "'.");
                    }
                    java.util.Set<String> keep = new java.util.TreeSet<>();
                    keep.add(focusId);
                    for (int hop = 0; hop < 2; hop++) {
                        java.util.Set<String> next = new java.util.TreeSet<>(keep);
                        for (WorldSimulationNetwork.Edge edge : edges) {
                            if (keep.contains(edge.from())) {
                                next.add(edge.to());
                            }
                            if (keep.contains(edge.to())) {
                                next.add(edge.from());
                            }
                        }
                        keep = next;
                    }
                    final java.util.Set<String> kept = keep;
                    nodes = nodes.stream().filter(n -> kept.contains(n.id())).toList();
                    edges = edges.stream()
                            .filter(e -> kept.contains(e.from()) && kept.contains(e.to()))
                            .toList();
                }
                if (nodes.size() > maxNodes) {
                    List<WorldSimulationNetwork.Node> trimmed = nodes.stream()
                            .sorted(Comparator.comparingDouble(
                                            (WorldSimulationNetwork.Node node) -> -node.weight())
                                    .thenComparing(WorldSimulationNetwork.Node::id))
                            .limit(maxNodes)
                            .toList();
                    java.util.Set<String> kept = new java.util.TreeSet<>();
                    trimmed.forEach(node -> kept.add(node.id()));
                    nodes = trimmed;
                    edges = edges.stream()
                            .filter(edge -> kept.contains(edge.from()) && kept.contains(edge.to()))
                            .toList();
                }
                java.util.Set<String> keptIds = nodes.stream()
                        .map(WorldSimulationNetwork.Node::id)
                        .collect(java.util.stream.Collectors.toSet());
                Map<String, Integer> communities = new LinkedHashMap<>();
                graph.communities().forEach((nodeId, communityId) -> {
                    if (keptIds.contains(nodeId)) {
                        communities.put(nodeId, communityId);
                    }
                });

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("week", graph.week());
                result.put("pslInferenceUsed", graph.pslUsed());
                result.put("nodes", nodes);
                result.put("edges", edges);
                result.put("informationUpdates", graph.informationUpdates().stream().limit(10).toList());
                result.put("secretUpdates", graph.secretUpdates().stream().limit(8).toList());
                result.put("derivedFacts", graph.facts());
                result.put("communities", communities);
                result.put("temporalAttributions", graph.attributions());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read intrigue graph: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_sim_artifacts / artifact / plans / unified_graph
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification worldSimArtifactsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "kind": {
                            "type": "string",
                            "description": "Optional filter: SIMULATION_STATE, WEEK_RESULT, NPC_PLANS, UNIFIED_GRAPH, or any custom artifact kind."
                        },
                        "week": {
                            "type": "integer",
                            "description": "Optional week filter."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_artifacts",
                "Read persisted simulation artifacts for audit/debug: week results, plan artifacts, and unified-graph snapshots. "
                        + "Use simulation_id for a specific sim or campaign_id for active sim. "
                        + "Prefer kind=UNIFIED_GRAPH for machine-readable planner/graph exports.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String kind = McpToolRegistry.getOptionalString(args, "kind");
                Integer week = McpToolRegistry.getOptionalInt(args, "week");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("week", week);
                result.put("kind", kind);
                result.put("artifacts", artifactReadPort.list(sim.simulationId(), kind, week));
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world sim artifacts: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification worldSimArtifactTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "artifact_id": {
                            "type": "integer",
                            "description": "Persisted artifact id from get_world_sim_artifacts"
                        }
                    },
                    "required": ["artifact_id"]
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_artifact",
                "Read a full artifact record (artifact id, metadata, and JSON payload; large binary payloads are base64 encoded).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Long artifactId = McpToolRegistry.getRequiredLong(args, "artifact_id");
                var artifact = artifactReadPort.artifact(sim.simulationId(), artifactId);
                if (artifact == null) {
                    return McpToolRegistry.errorResult("artifact not found: " + artifactId);
                }
                return McpToolRegistry.successResult(artifact, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world sim artifact: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification worldSimPlansTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "week": {
                            "type": "integer",
                            "description": "Week number to read NPC plan artifact for. Required."
                        }
                    },
                    "required": ["week"]
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_plans",
                "Read NPC plans for a specific week (policy/decision plans output from the simulation tick).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Integer week = McpToolRegistry.getRequiredInt(args, "week");
                var plans = artifactReadPort.plans(sim.simulationId(), week);
                if (plans == null) {
                    return McpToolRegistry.errorResult("No plan artifact for week " + week + "." );
                }
                return McpToolRegistry.successResult(plans, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world sim plans: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification historicalGraphQueryTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "week": {"type": "integer", "minimum": 0},
                        "intent": {"type": "string", "description": "OVERVIEW | SCHEMA | SEARCH | DESCRIBE | NEIGHBORS | PATH | FACTS | RANK | VERIFY | WHY | WHY_NOT"},
                        "entity_id": {"type": "string"},
                        "target_id": {"type": "string"},
                        "relation_type": {"type": "string"},
                        "query_text": {"type": "string"},
                        "max_depth": {"type": "integer", "minimum": 1, "maximum": 6},
                        "top_k": {"type": "integer", "minimum": 1, "maximum": 50}
                    },
                    "required": ["week"]
                }
                """;
        Tool tool = new Tool(
                "query_historical_world_graph",
                "Run a bounded read-only graph query against a persisted weekly UnifiedGraph archive. "
                        + "Use this to explain how the world looked in a past week; it does not query or mutate live state. "
                        + "Only read intents are accepted and missing/corrupt archives return an explicit error.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Integer week = McpToolRegistry.getOptionalInt(args, "week");
                if (week == null) {
                    return McpToolRegistry.errorResult("week is required");
                }
                return McpToolRegistry.successResult(historicalGraphQueryService.query(
                        sim.simulationId(),
                        week,
                        McpToolRegistry.getOptionalString(args, "intent"),
                        McpToolRegistry.getOptionalString(args, "entity_id"),
                        McpToolRegistry.getOptionalString(args, "target_id"),
                        McpToolRegistry.getOptionalString(args, "relation_type"),
                        McpToolRegistry.getOptionalString(args, "query_text"),
                        McpToolRegistry.getOptionalInt(args, "max_depth"),
                        McpToolRegistry.getOptionalInt(args, "top_k")), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Historical graph query failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification worldSimUnifiedGraphTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "week": {
                            "type": "integer",
                            "description": "Week number to read unified-graph archive for. Required."
                        },
                        "include_artifact": {
                            "type": "boolean",
                            "description": "Include artifact metadata and base64 binary payload in one result."
                        }
                    },
                    "required": ["week"]
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_unified_graph_archive",
                "Read the persisted unified-graph archive (application/vnd.kompile.unified-graph). "
                        + "The result includes metadata and base64-encoded bytes for downstream graph tooling.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Integer week = McpToolRegistry.getRequiredInt(args, "week");
                byte[] archive = artifactReadPort.graphArchive(sim.simulationId(), week);
                if (archive == null || archive.length == 0) {
                    return McpToolRegistry.errorResult("No unified graph archive for week " + week + ".");
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("week", week);
                result.put("contentType", "application/vnd.kompile.unified-graph");
                result.put("size", archive.length);
                String encoded = java.util.Base64.getEncoder().encodeToString(archive);
                result.put("archive_base64", encoded);
                Boolean includeArtifact = McpToolRegistry.getOptionalBoolean(args, "include_artifact");
                if (Boolean.TRUE.equals(includeArtifact)) {
                    var artifacts = artifactReadPort.list(sim.simulationId(), "UNIFIED_GRAPH", week);
                    result.put("artifact", artifacts == null || artifacts.isEmpty() ? null : artifacts.get(0));
                }
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read unified-graph archive: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_npc_world_context
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification npcWorldContextTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "npc": {
                            "type": "string",
                            "description": "NPC name (case-insensitive), sim agent id, campaign NPC id, or campaign NpcAgent id"
                        }
                    },
                    "required": ["npc"]
                }
                """;
        Tool tool = new Tool(
                "get_npc_world_context",
                "Get everything the world simulation knows about one NPC for authentic roleplay: persistence/importance, "
                        + "recent personal events, skills, experience, current activity (continuity), goals, disposition toward the party, "
                        + "faction/house standing, strongest relationships (trust/suspicion/fear per person), rumors heard and believed, "
                        + "secrets held or suspected, theory-of-mind posteriors, their open-schema profile (who they are right now, in "
                        + "prose, with speech markers) and the evidence building against that profile but not yet true of them. "
                        + "Roleplay the NPC from THIS knowledge — they do not know things the simulation says they haven't heard.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String query = McpToolRegistry.getOptionalString(args, "npc");
                if (query == null || query.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'npc' is required.");
                }
                WorldSimState state = worldSimulationService.getState(sim.simulationId());
                SimAgent agent = findAgent(state, query);
                if (agent == null) {
                    return McpToolRegistry.errorResult("No simulated agent matches '" + query
                            + "'. Not every campaign NPC is in the simulation.");
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("agentId", agent.getId());
                result.put("name", agent.getName());
                result.put("role", agent.getRole());
                result.put("status", agent.getStatus());
                result.put("sourceNpcId", agent.getSourceNpcId());
                result.put("sourceNpcAgentId", agent.getSourceNpcAgentId());
                result.put("persistent", agent.isPersistent());
                result.put("importance", round(agent.getImportance()));
                result.put("importanceTags", agent.getImportanceTags());
                result.put("skills", agent.getSkills());
                result.put("experience", agent.getExperience());
                result.put("recentPersonalEvents", recentPersonalEventsForMcp(agent, 8));
                result.put("faction", agent.getFactionId() != null
                        && state.getFactions().containsKey(agent.getFactionId())
                        ? state.getFactions().get(agent.getFactionId()).getName() : null);
                result.put("house", agent.getHouseId() != null
                        && state.getHouses().containsKey(agent.getHouseId())
                        ? state.getHouses().get(agent.getHouseId()).getName() : null);
                result.put("region", agent.getLocationId() != null
                        && state.getRegions().containsKey(agent.getLocationId())
                        ? state.getRegions().get(agent.getLocationId()).getName() : null);
                Map<String, Object> continuity = new LinkedHashMap<>();
                if (agent.getContinuity() != null) {
                    continuity.put("currentActivity", agent.getContinuity().getCurrentActionLabel());
                    continuity.put("state", agent.getContinuity().getCurrentActionState());
                    continuity.put("weeksInState", agent.getContinuity().getWeeksInState());
                    continuity.put("dispositionTowardParty", agent.getContinuity().getPartyPredisposition());
                    continuity.put("loyalty", agent.getContinuity().getLoyaltyVector());
                }
                result.put("continuity", continuity);
                result.put("goals", agent.getGoals());
                result.put("dominantTraits", topEntries(agent.getTraits() == null ? Map.of() : agent.getTraits(), 4));
                result.put("pressingNeeds", topEntries(agent.getNeeds() == null ? Map.of() : agent.getNeeds(), 3));

                // Open-schema narrative profile and the evidence not yet true of them
                // (EvolvingWorld, arXiv:2607.17250 §3.1.1).
                result.put("profile", agent.getProfile());
                result.put("pendingSelfEvidence", agent.getHiddenTracker() == null
                        ? List.of() : agent.getHiddenTracker().pending());
                result.put("sceneMotivation", agent.getSceneMotivation());

                // The paper's other acting unit: the faction and house this NPC speaks for carry
                // their own evolving profile. An NPC voicing "we" should voice what their group
                // has become, not what it was when the campaign was written.
                result.put("speaksFor", speaksFor(state, agent));

                // And the third acting unit: the town and province they are standing in have their
                // own arc across every scene played there, which is not the same as the room they
                // happen to be in right now.
                result.put("standsIn", standsIn(state, agent));

                // Strongest relationships (both directions).
                List<Map<String, Object>> relationships = new ArrayList<>();
                var row = state.getRelationships().getOrDefault(agent.getId(), Map.of());
                row.keySet().stream().sorted().limit(20).forEach(otherId -> {
                    var vector = row.get(otherId);
                    double salience = Math.max(vector.getTrust(),
                            Math.max(vector.getSuspicion(), vector.getFear()));
                    if (salience > 0.45) {
                        SimAgent other = state.getAgents().get(otherId);
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("toward", other != null ? other.getName() : otherId);
                        entry.put("trust", round(vector.getTrust()));
                        entry.put("affinity", round(vector.getAffinity()));
                        entry.put("suspicion", round(vector.getSuspicion()));
                        entry.put("fear", round(vector.getFear()));
                        entry.put("obligation", round(vector.getObligation()));
                        relationships.add(entry);
                    }
                });
                result.put("strongestRelationships", relationships);

                // Heard rumors + belief expectations.
                List<Map<String, Object>> beliefs = new ArrayList<>();
                Map<String, RumorBelief> myBeliefs = state.getRumorBeliefs()
                        .getOrDefault(agent.getId(), Map.of());
                myBeliefs.keySet().stream().sorted().forEach(rumorId -> {
                    RumorBelief belief = myBeliefs.get(rumorId);
                    Rumor rumor = state.getRumors().get(rumorId);
                    if (rumor != null && belief.isHeard()) {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entry.put("rumor", rumor.getSummary() == null
                                ? rumor.getClaimType().name() : rumor.getSummary());
                        entry.put("believes", round(belief.getOpinion().expectation()));
                        entry.put("stance", belief.getState());
                        beliefs.add(entry);
                    }
                });
                result.put("heardRumors", beliefs);

                // Secrets held or suspected.
                List<Map<String, Object>> secrets = new ArrayList<>();
                state.sortedSecretIds().forEach(secretId -> {
                    var secret = state.getIntrigueSecrets().get(secretId);
                    if (secret.getHolderIds().contains(agent.getId())) {
                        secrets.add(Map.of("secret", secret.getTitle(), "relation", "HOLDS"));
                    } else {
                        var knowledge = secret.getKnownBy().get(agent.getId());
                        if (knowledge != null && knowledge.getOpinion().expectation() > 0.2) {
                            secrets.add(Map.of("secret", secret.getTitle(),
                                    "relation", "SUSPECTS",
                                    "certainty", round(knowledge.getOpinion().expectation())));
                        }
                    }
                });
                result.put("secrets", secrets);
                result.put("theoryOfMind", agent.getLastPosteriors());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read NPC world context: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_predicaments
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification predicamentsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "scope": {
                            "type": "string",
                            "description": "Optional filter: Global | Regional | Faction | Local"
                        },
                        "near_party_only": {
                            "type": "boolean",
                            "description": "Only predicaments within the party's reach — their own trouble, their region, or anyone their ties still hold over (partyReachDecay/partyReachFloor settings). Default false"
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_predicaments",
                "Get the predicament hierarchy: how local conflicts roll up through faction and regional strain to "
                        + "the realm's global arc. Each node has a player-visible conflict line, intensity, touchpoints "
                        + "(who/what connects to it), and distance to the party. Use this to pick dramatically relevant "
                        + "trouble and to connect small scenes to the larger story.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationConflict conflict = conflictPort.read(sim.simulationId());
                WorldSimulationConflict.Hierarchy hierarchy = conflict.hierarchy();
                if (!hierarchy.available()) {
                    return McpToolRegistry.errorResult(
                            "No predicament hierarchy yet — advance a week first.");
                }
                String scope = McpToolRegistry.getOptionalString(args, "scope");
                Boolean nearParty = McpToolRegistry.getOptionalBoolean(args, "near_party_only");
                List<WorldSimulationConflict.Node> nodes = hierarchy.nodes().stream()
                        .filter(n -> scope == null
                                || (n.scope() != null && n.scope().equalsIgnoreCase(scope)))
                        // A distance at all means the party is within reach of it: how far that
                        // reaches is settled once, by partyReachDecay/partyReachFloor, rather
                        // than re-decided by a hop count here.
                        .filter(n -> nearParty == null || !nearParty
                                || n.graphDistanceToParty() != null)
                        .toList();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("week", hierarchy.week());
                result.put("nodes", nodes);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read predicaments: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_rumors
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification rumorsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "about": {
                            "type": "string",
                            "description": "Optional subject filter: NPC name or sim entity id"
                        },
                        "include_believers": {
                            "type": "boolean",
                            "description": "Include per-rumor believer/spreader lists (default true)"
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_rumors",
                "Get circulating rumors with their claim type, virality, scandal value, ACTUAL truth value "
                        + "(GM-only knowledge), and who believes/spreads each one. Perfect for tavern talk, "
                        + "NPC gossip, and deciding what the party overhears. NPCs should only repeat rumors "
                        + "they have heard, at their own belief level.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimulationRumorFeed feed = rumorFeedPort.read(sim.simulationId());
                String about = McpToolRegistry.getOptionalString(args, "about");
                Boolean includeBelieversOpt = McpToolRegistry.getOptionalBoolean(args, "include_believers");
                boolean includeBelievers = includeBelieversOpt == null || includeBelieversOpt;
                String normalizedAbout = about == null ? null : about.trim().toLowerCase(Locale.ROOT);

                List<Map<String, Object>> rumors = new ArrayList<>();
                for (WorldSimulationRumorFeed.RumorItem rumor : feed.rumors()) {
                    if (normalizedAbout != null && !rumorMatches(rumor, normalizedAbout)) {
                        continue;
                    }
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", rumor.id());
                    entry.put("summary", rumor.summary());
                    entry.put("claimType", rumor.claimType());
                    entry.put("about", rumor.subject() == null ? null : rumor.subject().label());
                    entry.put("virality", round(rumor.virality()));
                    entry.put("scandalValue", round(rumor.scandalValue()));
                    entry.put("actualTruth", round(rumor.actualTruth()));
                    if (includeBelievers) {
                        entry.put("spreaders", rumor.audience().stream()
                                .filter(belief -> "Spreader".equals(belief.state()))
                                .map(WorldSimulationRumorFeed.AudienceBelief::agent)
                                .filter(reference -> reference != null)
                                .map(WorldSimulationRumorFeed.NamedReference::label)
                                .limit(6)
                                .toList());
                        entry.put("believers", rumor.audience().stream()
                                .filter(belief -> !"Spreader".equals(belief.state())
                                        && belief.belief() > 0.5)
                                .map(WorldSimulationRumorFeed.AudienceBelief::agent)
                                .filter(reference -> reference != null)
                                .map(WorldSimulationRumorFeed.NamedReference::label)
                                .limit(6)
                                .toList());
                    }
                    rumors.add(entry);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("schemaVersion", feed.schemaVersion());
                result.put("week", feed.week());
                result.put("rumors", rumors);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read rumors: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // explain_world_fact
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification explainFactTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "atom_key": {
                            "type": "string",
                            "description": "The fact to explain, e.g. LeverageChain(agent.a,agent.c) or Claim_treason(agent.x) — atom keys appear in get_intrigue_graph derivedFacts"
                        }
                    },
                    "required": ["atom_key"]
                }
                """;
        Tool tool = new Tool(
                "explain_world_fact",
                "Get the derivation tree for a world fact: which relationships, rumors, and evidence support it, "
                        + "recursively. Use this to narrate WHY something is true in the world "
                        + "(\"the Duke holds leverage over the steward because…\").",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String atomKey = McpToolRegistry.getOptionalString(args, "atom_key");
                if (atomKey == null || atomKey.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'atom_key' is required.");
                }
                return McpToolRegistry.successResult(
                        factExplanationPort.explain(sim.simulationId(), atomKey), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to explain fact: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // generate_world_scene_map / generate_world_scene_grid
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification generateSceneMapTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "scene_ref": {
                            "type": "string",
                            "description": "Situation, incident, or scene identifier to materialize."
                        },
                        "width": {"type": "integer", "minimum": 1, "default": 16},
                        "height": {"type": "integer", "minimum": 1, "default": 12}
                    },
                    "required": ["scene_ref"]
                }
                """;
        Tool tool = new Tool(
                "generate_world_scene_map",
                "Materialize a reusable managed scene map for a living-world situation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String sceneRef = McpToolRegistry.getOptionalString(args, "scene_ref");
                if (sceneRef == null || sceneRef.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'scene_ref' is required.");
                }
                Integer width = McpToolRegistry.getOptionalInt(args, "width");
                Integer height = McpToolRegistry.getOptionalInt(args, "height");
                return McpToolRegistry.successResult(
                        sceneMapGenerationPort.generateMap(
                                sim.simulationId(),
                                new SceneMapGenerationRequest(null, sceneRef,
                                        width == null ? 16 : width,
                                        height == null ? 12 : height)),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to generate scene map: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification generateSceneGridTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "scene_ref": {
                            "type": "string",
                            "description": "Situation, incident, or scene identifier to materialize."
                        },
                        "width": {"type": "integer", "minimum": 1, "default": 20},
                        "height": {"type": "integer", "minimum": 1, "default": 20},
                        "algorithm": {
                            "type": "string",
                            "description": "Optional provider-neutral grid algorithm hint."
                        }
                    },
                    "required": ["scene_ref"]
                }
                """;
        Tool tool = new Tool(
                "generate_world_scene_grid",
                "Generate a tactical grid for a living-world situation using the configured map provider.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String sceneRef = McpToolRegistry.getOptionalString(args, "scene_ref");
                if (sceneRef == null || sceneRef.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'scene_ref' is required.");
                }
                Integer width = McpToolRegistry.getOptionalInt(args, "width");
                Integer height = McpToolRegistry.getOptionalInt(args, "height");
                String algorithm = McpToolRegistry.getOptionalString(args, "algorithm");
                return McpToolRegistry.successResult(
                        sceneMapGenerationPort.generateGrid(
                                sim.simulationId(),
                                new SceneGridGenerationRequest(null, sceneRef,
                                        width == null ? 20 : width,
                                        height == null ? 20 : height,
                                        algorithm)),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to generate scene grid: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // validate_lore_constraints
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification validateLoreConstraintsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "validate_lore_constraints",
                "List current lore-vs-world consistency gaps for the active world simulation. Returns compiled "
                        + "lore constraint counts plus issue rows with constraint_key and atom_key values that can "
                        + "be passed to resolve_lore_constraint.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Map<String, Object> result = new LinkedHashMap<>(
                        compatibilityPayload(loreReadPort.validateConstraints(sim.simulationId())));
                result.put("simulationId", sim.simulationId());
                result.put("nextStep", "For each issue, choose RETCON_SIM, FLAG_LORE, or DISMISS with resolve_lore_constraint.");
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to validate lore constraints: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // resolve_lore_constraint
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification resolveLoreConstraintTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "constraint_key": {
                            "type": "string",
                            "description": "Validation issue key, e.g. house.house_veyra or house.x|serves|faction.y."
                        },
                        "atom_key": {
                            "type": "string",
                            "description": "Optional full fact atom, e.g. LoreConstraintMISSING_ENTITY(house.house_veyra)."
                        },
                        "action": {
                            "type": "string",
                            "description": "RETCON_SIM to make the world satisfy lore, FLAG_LORE to mark the lore constraint as ignored, or DISMISS to clear this diagnostic once. Default RETCON_SIM."
                        },
                        "note": {
                            "type": "string",
                            "description": "Optional GM note for audit/comment text."
                        },
                        "lore_entry_id": {
                            "type": "integer",
                            "description": "Optional explicit lore entry to annotate when action=FLAG_LORE."
                        },
                        "disable_lore_entry": {
                            "type": "boolean",
                            "description": "For FLAG_LORE only: also disable the lore entry after annotating it. Default false."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "resolve_lore_constraint",
                "Resolve a lore-vs-world consistency diagnostic surfaced by the reasoning graph. Use RETCON_SIM "
                        + "when lore is canonical and the world should be repaired; use FLAG_LORE when the current "
                        + "world is canonical and the compiled lore constraint should stop reappearing; use DISMISS "
                        + "only for a one-off unsupported or irrelevant diagnostic.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldLoreConstraintResolutionCommand request =
                        new WorldLoreConstraintResolutionCommand(
                                null,
                                optionalString(args, "constraint_key"),
                                optionalString(args, "atom_key"),
                                optionalEnum(
                                        args,
                                        "action",
                                        WorldLoreConstraintResolutionCommand.Action.class,
                                        WorldLoreConstraintResolutionCommand.Action.RETCON_SIM),
                                optionalString(args, "note"),
                                safeOptionalLong(args, "lore_entry_id"),
                                McpToolRegistry.getOptionalBoolean(args, "disable_lore_entry")
                        );
                return McpToolRegistry.successResult(
                        compatibilityPayload(
                                loreCommandPort.resolveConstraint(sim.simulationId(), request)),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to resolve lore constraint: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // advance_world_week
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification advanceWeekTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "party_action": {
                            "type": "string",
                            "description": "The party's weekly action, e.g. WaitAndObserve, GatherInformation, AidCommoners, ProtectTarget, TravelToRegion, HuntQuestClue"
                        },
                        "intensity": {
                            "type": "number",
                            "description": "Party commitment 0-1 (default 0.5)"
                        },
                        "target_id": {
                            "type": "string",
                            "description": "Optional target: sim agent/faction/house/region id"
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "advance_world_week",
                "ADVANCES SIMULATED TIME by one week: NPCs plan and act, rumors spread, pressure evolves, and a "
                        + "week chronicle is written to the journal. Only call when the narrative has moved forward "
                        + "about a week or the user asks for downtime to pass. Returns the week's visible events, "
                        + "world changes, and suggested party choices.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String actionInput = McpToolRegistry.getOptionalString(args, "party_action");
                String actionId = actionInput;
                if (actionInput != null && !actionInput.isBlank()) {
                    actionId = actionInput.trim();
                    if (!WorldSimulationAdvanceCommand.ACTION_IDS.contains(actionId)) {
                        return McpToolRegistry.errorResult("Unknown party_action '" + actionInput
                                + "'. Valid: " + WorldSimulationAdvanceCommand.ACTION_IDS);
                    }
                }
                Double intensity = WorldSimMcpTools.optionalDouble(args, "intensity");
                if (intensity != null) {
                    intensity = Math.max(0.0, Math.min(1.0, intensity));
                }
                WorldSimulationAdvanceCommand.PartyActionInput partyAction =
                        new WorldSimulationAdvanceCommand.PartyActionInput(
                                actionId,
                                McpToolRegistry.getOptionalString(args, "target_id"),
                                intensity,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null
                        );
                WorldSimulationAdvanceResult advanceResult = advancePort.advance(
                        sim.simulationId(),
                        new WorldSimulationAdvanceCommand(null, partyAction, 1, null));
                WorldSimulationWeekReport result = advanceResult.weeks().get(0);
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("week", result.week());
                out.put("title", result.title());
                out.put("majorEvents", result.majorEvents());
                out.put("newIncidents", result.newIncidents());
                out.put("worldChanges", result.worldChanges());
                out.put("relationshipChanges", result.relationshipChanges());
                out.put("npcConversationsOverheard", result.npcConversations().stream()
                        .limit(4).toList());
                out.put("suggestedPartyChoices", result.gameplayChoices().stream()
                        .limit(5).toList());
                if (result.oracle() != null) {
                    // Chaos level and this week's table-oracle decrees — narrate these.
                    out.put("oracle", result.oracle());
                }
                return McpToolRegistry.successResult(out, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to advance world week: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // report_world_event
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification reportWorldEventTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "event_type": {
                            "type": "string",
                            "description": "NPC_DEATH | NPC_STATUS_CHANGE | LOCATION_STATUS_CHANGE | FACTION_EVENT | PARTY_MEMBER_DEATH | PARTY_MEMBER_STATUS | CUSTOM_GM_EVENT"
                        },
                        "npc_id": {
                            "type": "integer",
                            "description": "Campaign NPC id for NPC events"
                        },
                        "npc_status": {
                            "type": "string",
                            "description": "For NPC_STATUS_CHANGE: alive | dead | missing | allied | hostile"
                        },
                        "location_ref": {
                            "type": "string",
                            "description": "For LOCATION_STATUS_CHANGE: the settlement/location name as the world knows it"
                        },
                        "location_status": {
                            "type": "string",
                            "description": "For LOCATION_STATUS_CHANGE: destroyed | damaged | intact | discovered"
                        },
                        "faction_ref": {
                            "type": "string",
                            "description": "For FACTION_EVENT: faction id or name"
                        },
                        "character_id": {
                            "type": "integer",
                            "description": "For PARTY_MEMBER_*: the campaign character id of the party member"
                        },
                        "member_name": {
                            "type": "string",
                            "description": "For PARTY_MEMBER_*: the party member's name (used when character_id is unknown)"
                        },
                        "member_status": {
                            "type": "string",
                            "description": "For PARTY_MEMBER_STATUS: alive | dead | dying | missing | retired"
                        },
                        "description": {
                            "type": "string",
                            "description": "What happened, in one sentence"
                        },
                        "severity": {
                            "type": "number",
                            "description": "Impact 0-1 (default 0.5)"
                        }
                    },
                    "required": ["event_type", "description"]
                }
                """;
        Tool tool = new Tool(
                "report_world_event",
                "Report a narrative event to the world simulation. Its local truth lands immediately — the NPC "
                        + "is dead now, the town is ash now, the party member has fallen now — and the world's reaction "
                        + "(grief, succession, rumors, pressure) is worked out deterministically at the next "
                        + "advance_world_week. Use it for deaths, status changes, ruined places, faction shocks, and "
                        + "anything the story produced that has no other channel. NPC deaths recorded through the "
                        + "normal world-status tools already propagate on their own.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String typeRaw = McpToolRegistry.getOptionalString(args, "event_type");
                InboundWorldEvent.Type type;
                try {
                    type = InboundWorldEvent.Type.valueOf(
                            typeRaw == null ? "CUSTOM_GM_EVENT" : typeRaw.trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    return McpToolRegistry.errorResult("Unknown event_type '" + typeRaw + "'.");
                }
                Double severity = WorldSimMcpTools.optionalDouble(args, "severity");
                InboundWorldEvent event = InboundWorldEvent.builder()
                        .type(type)
                        .source(InboundWorldEvent.Source.API)
                        .npcId(McpToolRegistry.getOptionalLong(args, "npc_id"))
                        .npcStatus(McpToolRegistry.getOptionalString(args, "npc_status"))
                        .locationRef(McpToolRegistry.getOptionalString(args, "location_ref"))
                        .locationStatus(McpToolRegistry.getOptionalString(args, "location_status"))
                        .factionRef(McpToolRegistry.getOptionalString(args, "faction_ref"))
                        .characterId(McpToolRegistry.getOptionalLong(args, "character_id"))
                        .memberName(McpToolRegistry.getOptionalString(args, "member_name"))
                        .memberStatus(McpToolRegistry.getOptionalString(args, "member_status"))
                        .description(McpToolRegistry.getOptionalString(args, "description"))
                        .severity(severity == null ? 0.5 : Math.max(0.0, Math.min(1.0, severity)))
                        .build();
                worldSimulationService.queueWorldEvent(sim.simulationId(), event);
                return McpToolRegistry.successResult(Map.of(
                        "recorded", true,
                        "appliedNow", event.isImmediateApplied(),
                        "reactionAt", "next advance_world_week"), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to report world event: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_sim_oracle / inject_world_sim_table / set_world_sim_chaos_factor
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification oracleStateTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_sim_oracle",
                "Read the world simulation's table oracle: the chaos factor (1-9), every "
                        + "injected rollable table (concept, magnitude, weight, scope), and the most recent "
                        + "oracle events (focus, meaning, rolled entry, target). Use this to narrate why the "
                        + "world felt turbulent or calm and which table concepts are currently in play.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(
                        oraclePayload(oracleReadPort.read(sim.simulationId())), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read oracle state: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification injectOracleTableTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "source": {
                            "type": "string",
                            "description": "custom (user-supplied saved table by name) | inline (entries supplied here). Default inline. The legacy mythic alias also resolves only user-supplied saved tables; no commercial tables are bundled."
                        },
                        "name": {
                            "type": "string",
                            "description": "User-supplied saved table name, or a display name for inline entries."
                        },
                        "concept": {
                            "type": "string",
                            "description": "GM concept this table pushes into the world (e.g. 'Betrayal', 'Wild Magic'). Defaults to the table name."
                        },
                        "magnitude": {
                            "type": "number",
                            "description": "How hard results hit the world, 0-1 (default 0.5). Scales pressure magnitude and NPC goal priority."
                        },
                        "weight": {
                            "type": "number",
                            "description": "Selection weight among injected tables (default 1)."
                        },
                        "apply_to": {
                            "type": "string",
                            "description": "world | npc | both (default both): whether results drive world pressure, NPC goals, or both."
                        },
                        "domains": {
                            "type": "array",
                            "items": {"type": "string"},
                            "description": "Optional pressure-source hints: war, famine, debt, rumor, scheme, relationship, deadline, succession, temple, trade_blockade, uprising, corruption, collapse."
                        },
                        "entries": {
                            "type": "array",
                            "items": {
                                "type": "object",
                                "properties": {
                                    "value": {"type": "string"},
                                    "weight": {"type": "integer"}
                                },
                                "required": ["value"]
                            },
                            "description": "Inline entries (source=inline only)."
                        }
                    },
                    "required": ["name"]
                }
                """;
        Tool tool = new Tool(
                "inject_world_sim_table",
                "Inject a rollable table (user-supplied saved table or inline entries) "
                        + "into the world simulation's table oracle. Entries are snapshotted into sim state; from "
                        + "the next advance on, chaos-gated oracle events roll on injected tables and feed the "
                        + "result's concept and magnitude into NPC decisions and world pressure deterministically. "
                        + "No commercial table catalog is bundled. Use source=custom for your own saved tables. "
                        + "Use update_world_sim_table to retune an injected table without re-injecting.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldOracleTableInjectionCommand command = new WorldOracleTableInjectionCommand(
                        null,
                        McpToolRegistry.getOptionalString(args, "source"),
                        McpToolRegistry.getOptionalString(args, "name"),
                        McpToolRegistry.getOptionalString(args, "concept"),
                        optionalDouble(args, "magnitude"),
                        optionalDouble(args, "weight"),
                        McpToolRegistry.getOptionalString(args, "apply_to"),
                        stringListArg(args, "domains"),
                        entryListArg(args)
                );
                return McpToolRegistry.successResult(
                        oracleInjectionPayload(oracleCommandPort.injectTable(
                                sim.simulationId(), command)), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to inject oracle table: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification updateOracleTableTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "table_id": {
                            "type": "string",
                            "description": "Injected table id, e.g. 'oracle.betrayal_omens' (see get_world_sim_oracle)."
                        },
                        "concept": {
                            "type": "string",
                            "description": "New GM concept for the table."
                        },
                        "magnitude": {
                            "type": "number",
                            "description": "New magnitude 0-1."
                        },
                        "weight": {
                            "type": "number",
                            "description": "New selection weight."
                        },
                        "apply_to": {
                            "type": "string",
                            "description": "world | npc | both"
                        },
                        "domains": {
                            "type": "array",
                            "items": {"type": "string"},
                            "description": "Replacement pressure-source hints (war, famine, rumor, scheme, ...)."
                        }
                    },
                    "required": ["table_id"]
                }
                """;
        Tool tool = new Tool(
                "update_world_sim_table",
                "Retune an injected oracle table in place — concept, magnitude, weight, scope, or "
                        + "pressure domains — without re-injecting. Entries stay snapshotted; omitted "
                        + "fields are left unchanged.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String tableId = McpToolRegistry.getOptionalString(args, "table_id");
                WorldOracleTableUpdateCommand command = new WorldOracleTableUpdateCommand(
                        null,
                        McpToolRegistry.getOptionalString(args, "concept"),
                        optionalDouble(args, "magnitude"),
                        optionalDouble(args, "weight"),
                        McpToolRegistry.getOptionalString(args, "apply_to"),
                        args != null && args.get("domains") instanceof List<?>
                                ? stringListArg(args, "domains") : null
                );
                return McpToolRegistry.successResult(
                        oracleUpdatePayload(oracleCommandPort.updateTable(
                                sim.simulationId(), tableId, command)), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to update oracle table: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification setChaosFactorTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "level": {
                            "type": "integer",
                            "description": "Chaos factor 1 (calm) .. 9 (unhinged). Gates weekly oracle events and biases every NPC's planning temperament."
                        },
                        "auto_adjust": {
                            "type": "boolean",
                            "description": "When true the sim nudges chaos up/down each week from world upheaval."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "set_world_sim_chaos_factor",
                "Set the world simulation's chaos factor (1-9) and/or toggle weekly auto-adjust. "
                        + "Higher chaos means more oracle table events per week and more chaotic NPC plan arbitration.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Long level = safeOptionalLong(args, "level");
                Object autoRaw = args == null ? null : args.get("auto_adjust");
                Boolean autoAdjust = autoRaw instanceof Boolean flag ? flag : null;
                if (level == null && autoAdjust == null) {
                    return McpToolRegistry.errorResult("Provide level (1-9) and/or auto_adjust.");
                }
                WorldOracleChaosCommand command = new WorldOracleChaosCommand(
                        null, level == null ? null : level.intValue(), autoAdjust);
                return McpToolRegistry.successResult(
                        oracleChaosPayload(oracleCommandPort.setChaos(
                                sim.simulationId(), command)), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to set chaos factor: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification fateCheckTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "question": {
                            "type": "string",
                            "description": "The yes/no question about the world, e.g. 'Is the guard captain open to a bribe?'"
                        },
                        "odds": {
                            "type": "string",
                            "description": "Your estimate before chaos: Impossible | Nearly Impossible | Very Unlikely | Unlikely | 50/50 | Likely | Very Likely | Nearly Certain | Certain"
                        },
                        "log_as_canon": {
                            "type": "boolean",
                            "description": "Queue the ruling as a world event so the sim reacts at the next advance (default true)."
                        }
                    },
                    "required": ["question", "odds"]
                }
                """;
        Tool tool = new Tool(
                "fate_check",
                "Ask the oracle a yes/no question about the world, resolved with Elthoria's generic percentile policy "
                        + "against the simulation's LIVE chaos factor. Returns YES/NO with EXCEPTIONAL bands, "
                        + "and may trigger a random event (focus + meaning, flavored by injected oracle tables) "
                        + "that MUST enter the scene now. Use this whenever the fiction poses a question the "
                        + "sim state does not answer — never invent the answer yourself. Rulings are logged as "
                        + "canon by default so the world reacts at the next advance_world_week.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String question = McpToolRegistry.getOptionalString(args, "question");
                String odds = McpToolRegistry.getOptionalString(args, "odds");
                Object logRaw = args == null ? null : args.get("log_as_canon");
                boolean logAsCanon = !(logRaw instanceof Boolean flag) || flag;
                WorldOracleFateCheckCommand command = new WorldOracleFateCheckCommand(
                        null, question, odds == null ? "50/50" : odds, logAsCanon);
                return McpToolRegistry.successResult(
                        oracleFatePayload(oracleCommandPort.fateCheck(
                                sim.simulationId(), command)), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Fate check failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification validateNarrationTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "narration": {
                            "type": "string",
                            "description": "The narration text to check against world-simulation truth."
                        }
                    },
                    "required": ["narration"]
                }
                """;
        Tool tool = new Tool(
                "validate_narration",
                "Check a draft narration against world-simulation truth before delivering it: flags "
                        + "dead/missing/departed NPCs described as present, devastated regions described "
                        + "as normal, and settlements on the brink of unrest described as calm. The same "
                        + "check runs automatically after every GM message; use this tool proactively on "
                        + "long or high-stakes narration.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String narration = McpToolRegistry.getOptionalString(args, "narration");
                return McpToolRegistry.successResult(
                        narrationGroundingService.validateAgainstSimulation(sim.simulationId(), narration),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Narration validation failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification generateQuestHooksTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "count": {
                            "type": "integer",
                            "description": "How many hooks to propose (1-8, default 5)."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "generate_quest_hooks",
                "Procedurally generate quest hooks FROM the live world simulation: every hook traces "
                        + "to a real source (active situation, visible incident, guarded secret, a "
                        + "powerful NPC's goal, realm collapse pressure, or an injected oracle concept) "
                        + "and carries an oracle-rolled complication. Deterministic per sim week. Present "
                        + "the ones that fit the fiction; when the party commits to one, call "
                        + "materialize_quest_hook to make it a real campaign thread.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Long count = safeOptionalLong(args, "count");
                return McpToolRegistry.successResult(Map.of(
                        "hooks", questGenerationService.generateHooks(sim.simulationId(),
                                count == null ? 5 : count.intValue()),
                        "note", "Hooks are proposals until materialized. Same week -> same hooks."),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to generate quest hooks: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification materializeQuestHookTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "title": {
                            "type": "string",
                            "description": "Quest/thread title (may be edited from the generated hook)."
                        },
                        "summary": {
                            "type": "string",
                            "description": "Quest pitch. Mention involved NPC names — quest sync links targets by name."
                        },
                        "twist": {
                            "type": "string",
                            "description": "Optional complication line appended to the thread description."
                        },
                        "lead": {
                            "type": "string",
                            "description": "Optional opening-lead line appended to the thread description."
                        },
                        "objective_kind": {
                            "type": "string",
                            "description": "npc | item | place — item objectives are created as real lore objects in the world."
                        },
                        "objective_label": {
                            "type": "string",
                            "description": "Name of the objective (NPC, item to steal, place)."
                        },
                        "hex_coordinate": {
                            "type": "string",
                            "description": "Hex coordinate x,y where the objective manifests (from the generated hook)."
                        },
                        "target_name": {
                            "type": "string",
                            "description": "Primary NPC the quest concerns (for the canon announcement)."
                        },
                        "source_kind": {
                            "type": "string",
                            "description": "Provenance: situation | incident | secret | goal | collapse | concept."
                        },
                        "source_id": {
                            "type": "string",
                            "description": "Sim-local id of the source the hook came from."
                        },
                        "magnitude": {
                            "type": "number",
                            "description": "0-1 weight of the hook (drives the canon event's severity)."
                        }
                    },
                    "required": ["title", "summary"]
                }
                """;
        Tool tool = new Tool(
                "materialize_quest_hook",
                "Turn an accepted quest hook into a REAL campaign thread: creates the Thread, syncs it "
                        + "into the world simulation as a quest node immediately, and queues a canon event "
                        + "so the world reacts to the party taking it up. Call after the party commits.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Double magnitude = optionalDouble(args, "magnitude");
                QuestHook hook = QuestHook.materializationDraft(
                        McpToolRegistry.getOptionalString(args, "title"),
                        McpToolRegistry.getOptionalString(args, "summary"),
                        McpToolRegistry.getOptionalString(args, "twist"),
                        McpToolRegistry.getOptionalString(args, "lead"),
                        McpToolRegistry.getOptionalString(args, "objective_kind"),
                        McpToolRegistry.getOptionalString(args, "objective_label"),
                        McpToolRegistry.getOptionalString(args, "hex_coordinate"),
                        McpToolRegistry.getOptionalString(args, "target_name"),
                        McpToolRegistry.getOptionalString(args, "source_kind"),
                        McpToolRegistry.getOptionalString(args, "source_id"),
                        magnitude == null ? null : Math.max(0.0, Math.min(1.0, magnitude))
                );
                return McpToolRegistry.successResult(
                        questGenerationService.materializeHook(sim.simulationId(), hook), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to materialize quest hook: " + e.getMessage());
            }
        });
    }

    private static List<String> stringListArg(Map<String, Object> args, String key) {
        Object raw = args == null ? null : args.get(key);
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    out.add(String.valueOf(item));
                }
            }
        }
        return out;
    }

    private static List<WorldOracleTableInjectionCommand.Entry> entryListArg(
            Map<String, Object> args
    ) {
        Object raw = args == null ? null : args.get("entries");
        List<WorldOracleTableInjectionCommand.Entry> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Object value = map.get("value");
                    if (value == null || String.valueOf(value).isBlank()) {
                        continue;
                    }
                    Object entryWeight = map.get("weight");
                    int parsedWeight = entryWeight instanceof Number number
                            ? Math.max(1, number.intValue()) : 1;
                    out.add(new WorldOracleTableInjectionCommand.Entry(
                            String.valueOf(value), parsedWeight));
                } else if (item != null && !String.valueOf(item).isBlank()) {
                    out.add(new WorldOracleTableInjectionCommand.Entry(
                            String.valueOf(item), 1));
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // apply_npc_personal_event
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification applyNpcPersonalEventTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "npc": {
                            "type": "string",
                            "description": "NPC name, sim agent id, campaign NPC id, or campaign NpcAgent id."
                        },
                        "type": {
                            "type": "string",
                            "description": "FACTION_ASSIGNMENT | FACTION_PRESSURE | PARTY_ALLY_SUPPORT | PARTY_RIVALRY | RELATIONSHIP_SHIFT | PERSONAL_TRAINING | PERSONAL_SETBACK | PERSONAL_OPPORTUNITY | WORLD_INCIDENT"
                        },
                        "source": {
                            "type": "string",
                            "description": "FACTION | PARTY | RELATIONSHIP | PERSONAL | WORLD"
                        },
                        "week": {
                            "type": "integer",
                            "description": "Optional simulation week. Defaults to current week."
                        },
                        "summary": {
                            "type": "string",
                            "description": "One sentence describing what happened to the NPC."
                        },
                        "target_id": { "type": "string" },
                        "faction_id": { "type": "string" },
                        "region_id": { "type": "string" },
                        "party_related": {
                            "type": "boolean",
                            "description": "Whether the event directly relates to the party."
                        },
                        "severity": {
                            "type": "number",
                            "description": "Impact 0-1. Defaults to 0.3."
                        },
                        "visibility": {
                            "type": "number",
                            "description": "How visible this event is to the world 0-1. Defaults to 0.25."
                        },
                        "skill_deltas": {
                            "type": "object",
                            "description": "Canonical SimKeys skill delta map. Keys are skill names and values are numeric deltas."
                        },
                        "experience_deltas": {
                            "type": "object",
                            "description": "Experience bucket delta map. Keys are bucket names and values are numeric deltas."
                        },
                        "tags": {
                            "type": "array",
                            "items": { "type": "string" }
                        }
                    },
                    "required": ["npc", "summary"]
                }
                """;
        Tool tool = new Tool(
                "apply_npc_personal_event",
                "Record an immediate personal event on a simulated NPC. This persists into the world sim, updates "
                        + "skills/experience/public attention through the simulator's NPC development system, and "
                        + "marks party-related or severe events as important enough for AI GM context.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String npc = firstNonBlank(
                        optionalString(args, "npc"),
                        optionalString(args, "agent_id"),
                        optionalString(args, "npc_id"),
                        optionalString(args, "npc_agent_id"));
                if (npc == null) {
                    return McpToolRegistry.errorResult("Parameter 'npc' is required.");
                }
                Integer week = McpToolRegistry.getOptionalInt(args, "week");
                AgentPersonalEvent.Type type = optionalEnum(args, "type", AgentPersonalEvent.Type.class,
                        AgentPersonalEvent.Type.PERSONAL_OPPORTUNITY);
                AgentPersonalEvent.Source source = optionalEnum(args, "source", AgentPersonalEvent.Source.class,
                        AgentPersonalEvent.Source.PERSONAL);
                boolean partyRelated = Boolean.TRUE.equals(McpToolRegistry.getOptionalBoolean(args, "party_related"))
                        || source == AgentPersonalEvent.Source.PARTY
                        || type == AgentPersonalEvent.Type.PARTY_ALLY_SUPPORT
                        || type == AgentPersonalEvent.Type.PARTY_RIVALRY;
                AgentPersonalEvent event = AgentPersonalEvent.builder()
                        .week(week == null ? -1 : week)
                        .type(type)
                        .source(source)
                        .summary(optionalString(args, "summary"))
                        .targetId(optionalString(args, "target_id"))
                        .factionId(optionalString(args, "faction_id"))
                        .regionId(optionalString(args, "region_id"))
                        .partyRelated(partyRelated)
                        .severity(defaultedDouble(args, "severity", 0.3))
                        .visibility(defaultedDouble(args, "visibility", 0.25))
                        .skillDeltas(optionalDoubleMap(args, "skill_deltas", "skillDeltas"))
                        .experienceDeltas(optionalDoubleMap(args, "experience_deltas", "experienceDeltas"))
                        .tags(optionalStringList(args, "tags"))
                        .build();
                return McpToolRegistry.successResult(
                        worldSimulationService.applyNpcPersonalEvent(sim.simulationId(), npc, event), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to apply NPC personal event: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private SimAgent findAgent(WorldSimState state, String query) {
        String needle = query.trim();
        SimAgent byId = state.getAgents().get(needle);
        if (byId != null) {
            return byId;
        }
        // Campaign NPC id?
        try {
            long npcId = Long.parseLong(needle);
            for (String agentId : state.sortedAgentIds()) {
                SimAgent agent = state.getAgents().get(agentId);
                if ((agent.getSourceNpcId() != null && agent.getSourceNpcId() == npcId)
                        || (agent.getSourceNpcAgentId() != null && agent.getSourceNpcAgentId() == npcId)) {
                    return agent;
                }
            }
        } catch (NumberFormatException ignored) {
            // not a numeric id
        }
        String lower = needle.toLowerCase(Locale.ROOT);
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent.getName() != null && agent.getName().toLowerCase(Locale.ROOT).equals(lower)) {
                return agent;
            }
        }
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent.getName() != null && agent.getName().toLowerCase(Locale.ROOT).contains(lower)) {
                return agent;
            }
        }
        return null;
    }

    private String resolveNodeId(
            WorldSimulationNetwork.NetworkGraph graph,
            String focus
    ) {
        String needle = focus.trim();
        if (graph.nodes().stream().anyMatch(node -> needle.equals(node.id()))) {
            return needle;
        }
        String lower = needle.toLowerCase(Locale.ROOT);
        return graph.nodes().stream()
                .filter(node -> node.label() != null
                        && node.label().toLowerCase(Locale.ROOT).contains(lower))
                .map(WorldSimulationNetwork.Node::id)
                .findFirst()
                .orElse(null);
    }

    private String resolveEntityId(WorldSimState state, String query) {
        SimAgent agent = findAgent(state, query);
        if (agent != null) {
            return agent.getId();
        }
        String lower = query.trim().toLowerCase(Locale.ROOT);
        for (String factionId : state.sortedFactionIds()) {
            var faction = state.getFactions().get(factionId);
            if (faction.getName() != null
                    && faction.getName().toLowerCase(Locale.ROOT).contains(lower)) {
                return factionId;
            }
        }
        return query;
    }

    private boolean rumorMatches(
            WorldSimulationRumorFeed.RumorItem rumor,
            String normalizedAbout
    ) {
        return containsIgnoreCase(rumor.id(), normalizedAbout)
                || containsIgnoreCase(rumor.summary(), normalizedAbout)
                || containsIgnoreCase(rumor.claimType(), normalizedAbout)
                || referenceMatches(rumor.subject(), normalizedAbout)
                || referenceMatches(rumor.target(), normalizedAbout);
    }

    private boolean referenceMatches(
            WorldSimulationRumorFeed.NamedReference reference,
            String normalized
    ) {
        return reference != null
                && (containsIgnoreCase(reference.id(), normalized)
                    || containsIgnoreCase(reference.label(), normalized));
    }

    private boolean containsIgnoreCase(String value, String normalized) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalized);
    }

    private String labelOf(WorldSimState state, String id) {
        if (id == null) {
            return null;
        }
        SimAgent agent = state.getAgents().get(id);
        if (agent != null) {
            return agent.getName();
        }
        var faction = state.getFactions().get(id);
        if (faction != null) {
            return faction.getName();
        }
        var settlement = state.getSettlements().get(id);
        if (settlement != null) {
            return settlement.getName();
        }
        return id;
    }

    private Map<String, Double> topEntries(Map<String, Double> map, int limit) {
        Map<String, Double> result = new LinkedHashMap<>();
        map.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry::getKey))
                .limit(limit)
                .forEach(e -> result.put(e.getKey(), round(e.getValue())));
        return result;
    }

    private List<Map<String, Object>> recentPersonalEventsForMcp(SimAgent agent, int limit) {
        if (agent.getPersonalEvents() == null || agent.getPersonalEvents().isEmpty()) {
            return List.of();
        }
        return agent.getPersonalEvents().stream()
                .filter(event -> event != null)
                .sorted(Comparator.comparingInt(AgentPersonalEvent::getWeek).reversed()
                        .thenComparing(event -> event.getId() == null ? "" : event.getId()))
                .limit(limit)
                .map(event -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", event.getId());
                    item.put("week", event.getWeek());
                    item.put("type", event.getType());
                    item.put("source", event.getSource());
                    item.put("summary", event.getSummary());
                    item.put("targetId", event.getTargetId());
                    item.put("factionId", event.getFactionId());
                    item.put("regionId", event.getRegionId());
                    item.put("partyRelated", event.isPartyRelated());
                    item.put("severity", round(event.getSeverity()));
                    item.put("visibility", round(event.getVisibility()));
                    item.put("skillDeltas", event.getSkillDeltas());
                    item.put("experienceDeltas", event.getExperienceDeltas());
                    item.put("tags", event.getTags());
                    return item;
                })
                .toList();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Long resolveCampaignId(Map<String, Object> args) {
        Long campaignId = McpToolRegistry.getOptionalLong(args, "campaign_id");
        if (campaignId == null) {
            ActiveSessionContext.SessionState state = activeSessionContext.get();
            campaignId = state != null ? state.getCampaignId() : null;
        }
        return campaignId;
    }

    private static String optionalString(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isBlank() ? null : text;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private static double defaultedDouble(Map<String, Object> args, String key, double fallback) {
        Double value = optionalDouble(args, key);
        return value == null ? fallback : Math.max(0.0, Math.min(1.0, value));
    }

    private static <E extends Enum<E>> E optionalEnum(Map<String, Object> args, String key,
                                                     Class<E> enumType, E fallback) {
        String value = optionalString(args, key);
        if (value == null) {
            return fallback;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        try {
            return Enum.valueOf(enumType, normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown " + key + " '" + value + "'. Valid: "
                    + java.util.Arrays.toString(enumType.getEnumConstants()));
        }
    }

    private static Map<String, Double> optionalDoubleMap(Map<String, Object> args, String... keys) {
        Object value = firstPresent(args, keys);
        if (!(value instanceof Map<?, ?> raw)) {
            return new LinkedHashMap<>();
        }
        Map<String, Double> result = new LinkedHashMap<>();
        raw.forEach((k, v) -> {
            if (k == null || v == null) {
                return;
            }
            Double number = null;
            if (v instanceof Number n) {
                number = n.doubleValue();
            } else {
                try {
                    number = Double.parseDouble(String.valueOf(v));
                } catch (NumberFormatException ignored) {
                    number = null;
                }
            }
            if (number != null) {
                result.put(String.valueOf(k), number);
            }
        });
        return result;
    }

    private static List<String> optionalStringList(Map<String, Object> args, String... keys) {
        Object value = firstPresent(args, keys);
        if (value instanceof List<?> raw) {
            List<String> result = new ArrayList<>();
            for (Object item : raw) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    result.add(String.valueOf(item).trim());
                }
            }
            return result;
        }
        if (value instanceof String text && !text.isBlank()) {
            List<String> result = new ArrayList<>();
            for (String part : text.split(",")) {
                if (!part.isBlank()) {
                    result.add(part.trim());
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    private static Object firstPresent(Map<String, Object> args, String... keys) {
        if (args == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (args.containsKey(key)) {
                return args.get(key);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // preview_world_sim_seed
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification previewWorldSimSeedTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "preview_world_sim_seed",
                "Preview the campaign factions, regions, points of interest, registered NPCs, and lore "
                        + "constraints that would seed a new living world. This is read-only and does not create a simulation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = resolveCampaignId(args);
                if (campaignId == null) {
                    return McpToolRegistry.errorResult(
                            "No campaign in scope: pass campaign_id or open a session.");
                }
                return McpToolRegistry.successResult(seedPreviewPort.preview(campaignId), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to preview world seed: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // create_world_sim
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification createWorldSimTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "name": {
                            "type": "string",
                            "description": "Name for the new world (e.g. 'The Shattered Marches')."
                        },
                        "blank_canvas": {
                            "type": "boolean",
                            "description": "Start EMPTY (no generated map, regions, factions, or NPCs) and build the world manually with add_world_entity. Default false."
                        },
                        "difficulty_preset": {
                            "type": "string",
                            "description": "StoryFirst | Balanced | HostileWorld | CruelWorld. Default Balanced."
                        },
                        "world_theme": {
                            "type": "string",
                            "description": "Generated-world flavor: PEACEFUL, BALANCED, WAR_TORN, EXPLORATION, POST_APOCALYPTIC, MYTHIC, GRIM_DARK, FRONTIER. Ignored for blank canvas."
                        },
                        "generate_world_map": {
                            "type": "boolean",
                            "description": "Generate a hex world map when the game has none. Default true. Ignored for blank canvas."
                        },
                        "max_agents": {
                            "type": "integer",
                            "description": "NPC agent cap for seeded worlds (default 60). Ignored for blank canvas."
                        },
                        "include_story_npcs": {
                            "type": "boolean",
                            "description": "Auto-promote story NPCs (backstory journal entries, world-status earned in this game, or companion/character-sheet flags with journal presence) into sim agents without NpcAgent registration; bestiary statblocks stay out. Default true. Ignored for blank canvas."
                        }
                    },
                    "required": ["name"]
                }
                """;
        Tool tool = new Tool(
                "create_world_sim",
                "Create a living world simulation for the campaign. The FIRST world of a game automatically "
                        + "becomes its PRIMARY world: injected into AI GM context, maintained as a 'Living World' "
                        + "lorebook, and paintable onto hex maps. Set blank_canvas=true for an empty world you "
                        + "populate manually with add_world_entity (regions, factions, people, rumors, secrets).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = resolveCampaignId(args);
                if (campaignId == null) {
                    return McpToolRegistry.errorResult("No campaign in scope: pass campaign_id or open a session.");
                }
                String name = optionalString(args, "name");
                boolean blankCanvas = Boolean.TRUE.equals(args.get("blank_canvas"))
                        || "true".equals(String.valueOf(args.get("blank_canvas")));
                String preset = optionalString(args, "difficulty_preset");
                String theme = optionalString(args, "world_theme");
                Object generateMap = args.get("generate_world_map");
                Long maxAgents = McpToolRegistry.getOptionalLong(args, "max_agents");
                Object includeStoryNpcs = args.get("include_story_npcs");
                WorldSimulationCreateCommand command = new WorldSimulationCreateCommand(
                        null,
                        name,
                        null,
                        preset == null ? "Balanced" : preset,
                        maxAgents == null ? 60 : maxAgents.intValue(),
                        true,
                        generateMap == null || Boolean.TRUE.equals(generateMap)
                                || "true".equals(String.valueOf(generateMap)),
                        blankCanvas,
                        true,
                        includeStoryNpcs == null || Boolean.TRUE.equals(includeStoryNpcs)
                                || "true".equals(String.valueOf(includeStoryNpcs)),
                        theme,
                        30,
                        20,
                        null);
                var summary = lifecyclePort.create(campaignId, command);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", summary.id());
                result.put("name", summary.name());
                result.put("primary", summary.primary());
                result.put("blankCanvas", blankCanvas);
                result.put("hint", blankCanvas
                        ? "Empty world created. Use add_world_entity to add regions first, then settlements/factions/people."
                        : "World seeded from the campaign map and data. Use get_world_sim_overview to inspect it.");
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to create world sim: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // set_primary_world
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification setPrimaryWorldTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "simulation_id": {
                            "type": "integer",
                            "description": "The simulation to make primary. Defaults to the campaign's active sim."
                        },
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "primary": {
                            "type": "boolean",
                            "description": "true (default) to flag as the primary world; false to unflag."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "set_primary_world",
                "Flag a world simulation as the campaign's PRIMARY world — the persistent world the game is "
                        + "played in. The primary world is injected into AI GM context, kept in sync as a "
                        + "'Living World' lorebook (keyword-activated lore entries for its factions, regions, "
                        + "settlements, and NPCs), and drives hex-map overlays. Only one primary per campaign.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long simulationId = McpToolRegistry.getOptionalLong(args, "simulation_id");
                if (simulationId == null) {
                    WorldSimulationReference sim = resolveSim(args);
                    if (sim == null) {
                        return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                    }
                    simulationId = sim.simulationId();
                }
                Object primaryArg = args.get("primary");
                boolean primary = primaryArg == null || Boolean.TRUE.equals(primaryArg)
                        || "true".equals(String.valueOf(primaryArg));
                var summary = lifecyclePort.setPrimary(simulationId, primary);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", summary.id());
                result.put("name", summary.name());
                result.put("primary", summary.primary());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to set primary world: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // list_world_entities / add_world_entity / update_world_entity / remove_world_entity
    // ------------------------------------------------------------------

    private static final String ENTITY_CATALOG_SCHEMA = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                    },
                    "simulation_id": {
                        "type": "integer",
                        "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                    }
                },
                "required": []
            }
            """;

    private static final String ENTITY_FIELDS_SCHEMA = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                    },
                    "simulation_id": {
                        "type": "integer",
                        "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                    },
                    "entity_id": {
                        "type": "string",
                        "description": "Sim entity id (required for update/remove; returned by add)."
                    },
                    "kind": {
                        "type": "string",
                        "description": "agent | faction | region | settlement | house | rumor | secret | artifact | deity (required for add)."
                    },
                    "name": {
                        "type": "string",
                        "description": "Display name (required for add of everything except rumor/secret)."
                    },
                    "description": {
                        "type": "string",
                        "description": "Optional flavor text."
                    },
                    "region_id": {
                        "type": "string",
                        "description": "Region sim id for placement (settlements, agents, houses)."
                    },
                    "faction_id": {
                        "type": "string",
                        "description": "Faction sim id for agent membership or rumor/secret subject."
                    },
                    "hex_coordinate": {
                        "type": "string",
                        "description": "Map placement as 'x,y' (settlements, regions)."
                    },
                    "role": {
                        "type": "string",
                        "description": "Agent role: SIDE_NPC (default), ALLY, RIVAL, ANTAGONIST_CANDIDATE, QUEST_TARGET, FACTION_HEAD."
                    },
                    "persistent": {
                        "type": "boolean",
                        "description": "For agents: mark as a recurring/persistent simulator character."
                    },
                    "importance": {
                        "type": "number",
                        "description": "For agents: importance 0..1. Important agents receive offscreen development."
                    },
                    "importance_tags": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "For agents: why the character matters, e.g. party_related, faction_head, rival."
                    },
                    "skills": {
                        "type": "object",
                        "description": "For agents: canonical simulator skill map with values 0..1."
                    },
                    "experience": {
                        "type": "object",
                        "description": "For agents: cumulative experience buckets such as social, faction, party_alliance."
                    },
                    "power": {
                        "type": "number",
                        "description": "Faction/house strength 0..1."
                    },
                    "danger": {
                        "type": "number",
                        "description": "Region/settlement danger 0..1."
                    },
                    "truth_value": {
                        "type": "number",
                        "description": "Rumor truth 0..1 (0 = fabrication, 1 = fact)."
                    },
                    "summary": {
                        "type": "string",
                        "description": "Rumor claim text or the hidden truth of a secret."
                    }
                },
                "required": []
            }
            """;

    private WorldEntityMutationCommand entityCommandFromArgs(Map<String, Object> args) {
        return new WorldEntityMutationCommand(
                null,
                optionalString(args, "kind"),
                optionalString(args, "name"),
                optionalString(args, "description"),
                optionalString(args, "region_id"),
                optionalString(args, "faction_id"),
                optionalString(args, "hex_coordinate"),
                optionalString(args, "role"),
                McpToolRegistry.getOptionalBoolean(args, "persistent"),
                optionalDouble(args, "importance"),
                optionalStringList(args, "importance_tags", "importanceTags"),
                optionalDoubleMap(args, "skills"),
                optionalDoubleMap(args, "experience"),
                optionalDouble(args, "power"),
                optionalDouble(args, "danger"),
                optionalDouble(args, "truth_value"),
                optionalString(args, "summary")
        );
    }

    private McpServerFeatures.SyncToolSpecification listWorldEntitiesTool() {
        Tool tool = new Tool(
                "list_world_entities",
                "List the stable IDs and display names available for world authoring, grouped by entity kind. "
                        + "Use these IDs when updating, removing, or linking entities.",
                ENTITY_CATALOG_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldEntityCatalog catalog = entityReadPort.catalog(sim.simulationId());
                return McpToolRegistry.successResult(catalog, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(
                        "Failed to list world entities: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification addWorldEntityTool() {
        Tool tool = new Tool(
                "add_world_entity",
                "Add an entity to the campaign's world simulation: region, settlement, faction, noble house, "
                        + "person (agent), rumor, secret, artifact, or deity. This is how blank-canvas worlds get built — add "
                        + "regions first, then settlements and factions, then people. Added entities live in the "
                        + "persistent world: they act, spread rumors, and evolve every simulated week. "
                        + "Returns the entity_id for later update/remove.",
                ENTITY_FIELDS_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldEntityMutationResult mutation =
                        entityCommandPort.create(sim.simulationId(), entityCommandFromArgs(args));
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("entityId", mutation.entityId());
                result.put("simulationId", sim.simulationId());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to add world entity: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification updateWorldEntityTool() {
        Tool tool = new Tool(
                "update_world_entity",
                "Update fields of an existing world-sim entity by entity_id (name, placement, faction link, "
                        + "power/danger, rumor truth, secret text). Only provided fields change.",
                ENTITY_FIELDS_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String entityId = optionalString(args, "entity_id");
                if (entityId == null) {
                    return McpToolRegistry.errorResult("entity_id is required.");
                }
                WorldEntityMutationResult mutation =
                        entityCommandPort.update(sim.simulationId(), entityId, entityCommandFromArgs(args));
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("entityId", mutation.entityId());
                result.put("simulationId", sim.simulationId());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to update world entity: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeWorldEntityTool() {
        Tool tool = new Tool(
                "remove_world_entity",
                "Remove a world-sim entity by entity_id (region, settlement, faction, house, agent, rumor, "
                        + "secret, artifact, or deity). Links from other entities are cleaned up. The party cannot be removed.",
                ENTITY_FIELDS_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String entityId = optionalString(args, "entity_id");
                if (entityId == null) {
                    return McpToolRegistry.errorResult("entity_id is required.");
                }
                entityCommandPort.remove(sim.simulationId(), entityId);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("removed", entityId);
                result.put("simulationId", sim.simulationId());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to remove world entity: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_scenes
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification worldScenesTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "week": {
                            "type": "integer",
                            "description": "Only scenes from this week. Omit for the whole retained window."
                        },
                        "location": {
                            "type": "string",
                            "description": "Only scenes staged at this location (name or id), plus that location's current physical state."
                        },
                        "include_turns": {
                            "type": "boolean",
                            "description": "Include the turn-by-turn interaction history. Default true."
                        }
                    }
                }
                """;
        Tool tool = new Tool(
                "get_world_scenes",
                "Read what actually played out between NPCs off-screen: the staged scenes (cast, scenario, "
                        + "turn-by-turn speech/action/thought), the physical state of the locations they happened in "
                        + "(tracked entities and how they changed), the open-schema global world state, and the "
                        + "profile rewrites the scenes caused — for the characters present, for the factions and "
                        + "houses they were there on behalf of, and for the settlements and regions it happened in. "
                        + "Use this to narrate consequences the party is "
                        + "walking into, and to keep NPC behaviour consistent with what they have already been seen doing.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                WorldSimState state = worldSimulationService.getState(sim.simulationId());
                SceneTrajectory trajectory = state.getSceneTrajectory();
                Long week = safeOptionalLong(args, "week");
                String locationQuery = McpToolRegistry.getOptionalString(args, "location");
                Boolean includeTurns = McpToolRegistry.getOptionalBoolean(args, "include_turns");
                boolean withTurns = !Boolean.FALSE.equals(includeTurns);

                List<Scene> scenes = trajectory == null ? List.of()
                        : (week == null ? trajectory.getScenes() : trajectory.scenesForWeek(week.intValue()));
                LocationState location = locationQuery == null ? null
                        : findLocation(state, locationQuery);
                if (location != null) {
                    String locationId = location.getId();
                    scenes = scenes.stream()
                            .filter(scene -> locationId.equals(scene.getLocationId()))
                            .toList();
                }

                List<Map<String, Object>> rendered = new ArrayList<>();
                for (Scene scene : scenes) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("sceneId", scene.getId());
                    entry.put("week", scene.getWeek());
                    entry.put("title", scene.getTitle());
                    entry.put("location", scene.getLocationName());
                    entry.put("locationId", scene.getLocationId());
                    entry.put("scenario", scene.getScenario());
                    entry.put("cast", scene.getCastNames());
                    entry.put("motivations", scene.getMotivations());
                    entry.put("tension", round(scene.getTension()));
                    entry.put("visibleToParty", round(scene.getVisibility()));
                    entry.put("endReason", scene.getEndReason());
                    if (withTurns) {
                        entry.put("turns", scene.getTurns());
                    } else {
                        entry.put("turnCount", scene.getTurns().size());
                    }
                    entry.put("worldChanges", scene.getWorldChanges());
                    entry.put("characterChanges", scene.getCharacterChanges());
                    entry.put("groupChanges", scene.getGroupChanges());
                    entry.put("placeChanges", scene.getPlaceChanges());
                    entry.put("pendingEvidence", scene.getHiddenSignalNotes());
                    entry.put("groundedIn", scene.getSourceRefs());
                    rendered.add(entry);
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("week", state.getWeek());
                result.put("scenes", rendered);
                result.put("totalScenesPlayed", trajectory == null ? 0 : trajectory.getTotalScenes());
                result.put("globalWorldState", state.getGlobalWorldState());
                result.put("groups", groupProfiles(state));
                result.put("places", placeProfiles(state));
                if (location != null) {
                    result.put("location", location);
                } else {
                    result.put("locations", state.getLocationStates());
                }
                result.put("trajectoryMetrics", trajectory == null ? null : trajectory.getMetrics());
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world scenes: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_place_profile
    // ------------------------------------------------------------------

    /** Read one settlement or region profile without transferring the entire scene catalog. */
    private McpServerFeatures.SyncToolSpecification worldPlaceProfileTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                        },
                        "place_id": {
                            "type": "string",
                            "description": "Settlement or region id. Use settlement:<id> or region:<id>; a bare id is also accepted."
                        }
                    },
                    "required": ["place_id"]
                }
                """;
        Tool tool = new Tool(
                "get_world_place_profile",
                "Read one settlement or region's narrative profile and pending scene evidence. "
                        + "Use this focused read when an integration needs a single place instead of the full world-scenes payload.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String placeId = McpToolRegistry.getOptionalString(args, "place_id");
                if (placeId == null || placeId.isBlank()) {
                    return McpToolRegistry.errorResult("place_id is required");
                }
                WorldSimState state = worldSimulationService.getState(sim.simulationId());
                Map<String, Object> place = placeProfileRow(state, placeId);
                if (place == null) {
                    return McpToolRegistry.errorResult("Unknown world place: " + placeId);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("week", state.getWeek());
                result.put("place", place);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world place profile: " + e.getMessage());
            }
        });
    }

    /**
     * The groups an agent acts on behalf of, rendered as the narrative read the scene layer keeps.
     * Deliberately omits the numeric vectors — power, legitimacy, morale, house finances stay owned
     * by the faction, house and collapse systems, and this layer only ever reports what those
     * groups have come to be like.
     */
    private List<Map<String, Object>> speaksFor(WorldSimState state, SimAgent agent) {
        List<Map<String, Object>> groups = new ArrayList<>();
        SimFaction faction = agent.getFactionId() == null ? null : state.getFactions().get(agent.getFactionId());
        if (faction != null) {
            groups.add(groupRow("faction:" + agent.getFactionId(), "faction", faction.getName(),
                    faction.getHeadAgentId(), agent.getId(), faction.getProfile(),
                    faction.getHiddenTracker() == null ? List.of() : faction.getHiddenTracker().pending()));
        }
        SimHouse house = agent.getHouseId() == null ? null : state.getHouses().get(agent.getHouseId());
        if (house != null) {
            groups.add(groupRow("house:" + agent.getHouseId(), "house", house.getName(),
                    house.getHeadAgentId(), agent.getId(), house.getProfile(),
                    house.getHiddenTracker() == null ? List.of() : house.getHiddenTracker().pending()));
        }
        return groups;
    }

    private Map<String, Object> groupRow(String groupId, String kind, String name, String headAgentId,
                                         String viewerAgentId, Object profile, Object pendingEvidence) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("groupId", groupId);
        row.put("kind", kind);
        row.put("name", name);
        row.put("headAgentId", headAgentId);
        if (viewerAgentId != null) {
            row.put("speaksWithItsVoice", headAgentId != null && headAgentId.equals(viewerAgentId));
        }
        row.put("profile", profile);
        row.put("pendingEvidence", pendingEvidence);
        return row;
    }

    /** All factions and houses as acting units, in a stable order. */
    private List<Map<String, Object>> groupProfiles(WorldSimState state) {
        List<Map<String, Object>> groups = new ArrayList<>();
        new TreeMap<>(state.getFactions()).forEach((id, faction) -> {
            if (faction != null) {
                groups.add(groupRow("faction:" + id, "faction", faction.getName(), faction.getHeadAgentId(),
                        null, faction.getProfile(),
                        faction.getHiddenTracker() == null ? List.of() : faction.getHiddenTracker().pending()));
            }
        });
        new TreeMap<>(state.getHouses()).forEach((id, house) -> {
            if (house != null) {
                groups.add(groupRow("house:" + id, "house", house.getName(), house.getHeadAgentId(),
                        null, house.getProfile(),
                        house.getHiddenTracker() == null ? List.of() : house.getHiddenTracker().pending()));
            }
        });
        return groups;
    }

    /**
     * All settlements and regions as acting units. A location state describes the room for the
     * length of a scene; this is what the town and the province have become over all of them.
     * Numeric place vectors stay owned by the settlement and region systems and are not repeated
     * here — this is the narrative read only.
     */
    private List<Map<String, Object>> placeProfiles(WorldSimState state) {
        List<Map<String, Object>> places = new ArrayList<>();
        new TreeMap<>(state.getSettlements()).forEach((id, settlement) -> {
            if (settlement != null) {
                places.add(placeRow("settlement:" + id, "settlement", settlement.getName(),
                        settlement.getRegionId(), settlement.getProfile(),
                        settlement.getHiddenTracker() == null
                                ? List.of() : settlement.getHiddenTracker().pending()));
            }
        });
        new TreeMap<>(state.getRegions()).forEach((id, region) -> {
            if (region != null) {
                places.add(placeRow("region:" + id, "region", region.getName(), null, region.getProfile(),
                        region.getHiddenTracker() == null ? List.of() : region.getHiddenTracker().pending()));
            }
        });
        return places;
    }

    private Map<String, Object> placeRow(String placeId, String kind, String name, String regionId,
                                         Object profile, Object pendingEvidence) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("placeId", placeId);
        row.put("kind", kind);
        row.put("name", name);
        if (regionId != null) {
            row.put("regionId", regionId);
        }
        row.put("profile", profile);
        row.put("pendingEvidence", pendingEvidence);
        return row;
    }

    private Map<String, Object> placeProfileRow(WorldSimState state, String requestedPlaceId) {
        String placeId = requestedPlaceId.trim();
        boolean explicitRegion = placeId.startsWith("region:");
        boolean explicitSettlement = placeId.startsWith("settlement:");
        String key = placeId.contains(":")
                ? placeId.substring(placeId.indexOf(':') + 1)
                : placeId;

        if (!explicitRegion && !explicitSettlement) {
            SimSettlement settlement = state.getSettlements() == null ? null : state.getSettlements().get(key);
            if (settlement != null) {
                return placeRow("settlement:" + key, "settlement", settlement.getName(), settlement.getRegionId(),
                        settlement.getProfile(), settlement.getHiddenTracker() == null
                                ? List.of() : settlement.getHiddenTracker().pending());
            }
        }
        if (!explicitSettlement) {
            SimRegion region = state.getRegions() == null ? null : state.getRegions().get(key);
            if (region != null) {
                return placeRow("region:" + key, "region", region.getName(), null, region.getProfile(),
                        region.getHiddenTracker() == null ? List.of() : region.getHiddenTracker().pending());
            }
        }
        if (!explicitRegion) {
            SimSettlement settlement = state.getSettlements() == null ? null : state.getSettlements().get(key);
            if (settlement != null) {
                return placeRow("settlement:" + key, "settlement", settlement.getName(), settlement.getRegionId(),
                        settlement.getProfile(), settlement.getHiddenTracker() == null
                                ? List.of() : settlement.getHiddenTracker().pending());
            }
        }
        return null;
    }

    /**
     * The settlement and region an agent is standing in, as the narrative read of those places.
     * An agent's locationId keys either map — the same convention the rest of the sim follows —
     * so a settlement hit also pulls in the region around it.
     */
    private List<Map<String, Object>> standsIn(WorldSimState state, SimAgent agent) {
        List<Map<String, Object>> places = new ArrayList<>();
        String locationId = agent.getLocationId();
        if (locationId == null) {
            return places;
        }
        SimSettlement settlement = state.getSettlements() == null
                ? null : state.getSettlements().get(locationId);
        String regionId = locationId;
        if (settlement != null) {
            places.add(placeRow("settlement:" + locationId, "settlement", settlement.getName(),
                    settlement.getRegionId(), settlement.getProfile(),
                    settlement.getHiddenTracker() == null
                            ? List.of() : settlement.getHiddenTracker().pending()));
            regionId = settlement.getRegionId();
        }
        SimRegion region = regionId == null || state.getRegions() == null
                ? null : state.getRegions().get(regionId);
        if (region != null) {
            places.add(placeRow("region:" + regionId, "region", region.getName(), null,
                    region.getProfile(),
                    region.getHiddenTracker() == null ? List.of() : region.getHiddenTracker().pending()));
        }
        return places;
    }

    private LocationState findLocation(WorldSimState state, String query) {
        if (state.getLocationStates() == null || query == null) {
            return null;
        }
        String needle = query.toLowerCase(Locale.ROOT);
        return state.getLocationStates().values().stream()
                .filter(candidate -> candidate != null
                        && ((candidate.getId() != null
                                && candidate.getId().toLowerCase(Locale.ROOT).contains(needle))
                        || (candidate.getName() != null
                                && candidate.getName().toLowerCase(Locale.ROOT).contains(needle))))
                .min(Comparator.comparingInt((LocationState candidate) ->
                                candidate.getName() == null ? Integer.MAX_VALUE : candidate.getName().length())
                        .thenComparing(LocationState::getId))
                .orElse(null);
    }

    // ------------------------------------------------------------------
    // run_sim_command
    // ------------------------------------------------------------------

    private static final String SIM_COMMAND_SCHEMA = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to the active session's campaign)."
                    },
                    "simulation_id": {
                        "type": "integer",
                        "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                    },
                    "command": {
                        "type": "string",
                        "description": "Slash command, e.g. '/rumors thornkeep', '/fate Will they notice? | likely', '/week gather 0.7', '/who Duke Arven', '/help' for the catalog."
                    }
                },
                "required": ["command"]
            }
            """;

    private McpServerFeatures.SyncToolSpecification runSimCommandTool() {
        Tool tool = new Tool(
                "run_sim_command",
                "Run one deterministic world-sim chat command and get a compact card back — the cheap "
                        + "path for simple world questions and actions instead of multiple read tools. "
                        + "Commands: /week /news /rumors /fate /oracle /chaos /hooks /hook take /travel "
                        + "/where /who /factions /faction /scenes /scene /profile /location /trajectory /help.",
                SIM_COMMAND_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String command = optionalString(args, "command");
                if (command == null || command.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'command' is required.");
                }
                return McpToolRegistry.successResult(
                        simCommandService.execute(sim.simulationId(), command), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Sim command failed: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // ingest_world_lore
    // ------------------------------------------------------------------

    private static final String INGEST_LORE_SCHEMA = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to the active session's campaign)."
                    },
                    "simulation_id": {
                        "type": "integer",
                        "description": "Optional explicit world-simulation ID (overrides campaign_id)."
                    },
                    "text": {
                        "type": "string",
                        "description": "Freeform lore. Tagged lines force a kind ('Faction: The Vermilion Accord — a spy network'); plain prose is scanned for fantasy-title names and relation phrases (serves, opposes, located in, worships, owns, descended from)."
                    },
                    "apply": {
                        "type": "boolean",
                        "description": "false (default): return the extraction preview only. true: materialize every extracted entity (except kind 'unknown') and relation into the live world."
                    },
                    "persist_lore": {
                        "type": "boolean",
                        "description": "With apply=true, also save the text as a campaign lorebook entry keyed by the created entity names (default true)."
                    }
                },
                "required": ["text"]
            }
            """;

    private McpServerFeatures.SyncToolSpecification ingestWorldLoreTool() {
        Tool tool = new Tool(
                "ingest_world_lore",
                "Turn pasted campaign lore into living world-sim entities (factions, regions, settlements, "
                        + "houses, people, artifacts, deities, rumors, secrets) and relations between them. "
                        + "Call with apply=false first to review the extraction; then either call again with "
                        + "apply=true to materialize everything, or cherry-pick with add_world_entity. "
                        + "Applied lore also lands in the campaign lorebook so the GM context and future "
                        + "world seeds stay consistent.",
                INGEST_LORE_SCHEMA);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String text = optionalString(args, "text");
                if (text == null || text.isBlank()) {
                    return McpToolRegistry.errorResult("Parameter 'text' is required.");
                }
                WorldLoreIntakePreview preview = loreReadPort.preview(
                        sim.simulationId(), new WorldLorePreviewCommand(null, text));
                boolean apply = Boolean.TRUE.equals(McpToolRegistry.getOptionalBoolean(args, "apply"));
                if (!apply) {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("simulationId", sim.simulationId());
                    result.put("preview", compatibilityPayload(preview));
                    result.put("hint", "Review, then re-call with apply=true or use add_world_entity per item.");
                    return McpToolRegistry.successResult(result, objectMapper);
                }
                Boolean persistLore = McpToolRegistry.getOptionalBoolean(args, "persist_lore");
                List<WorldLoreIntakePreview.Entity> accepted = preview.entities().stream()
                        .filter(entity -> !"unknown".equals(entity.kind()))
                        .toList();
                java.util.Set<String> acceptedKeys = accepted.stream()
                        .map(WorldLoreIntakePreview.Entity::key)
                        .collect(java.util.stream.Collectors.toSet());
                WorldLoreApplyCommand applyRequest = new WorldLoreApplyCommand(
                        null,
                        text,
                        persistLore == null || persistLore,
                        accepted,
                        preview.relations().stream()
                                .filter(relation -> acceptedKeys.contains(relation.subjectKey())
                                        && acceptedKeys.contains(relation.objectKey()))
                                .toList()
                );
                WorldLoreApplyResult applied =
                        loreCommandPort.apply(sim.simulationId(), applyRequest);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("result", compatibilityPayload(applied));
                if (!preview.skippedNames().isEmpty()) {
                    result.put("skippedNames", preview.skippedNames());
                }
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to ingest world lore: " + e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // get_world_event_log
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification worldEventLogTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit simulation ID."
                        },
                        "limit": {
                            "type": "integer",
                            "description": "How many entries to return, newest first (default 25, max 200)."
                        },
                        "since_id": {
                            "type": "integer",
                            "description": "Return only entries after this log id, oldest first. Use the highest id you have already seen."
                        },
                        "unattended_only": {
                            "type": "boolean",
                            "description": "Only weeks the simulation's own clock turned while nobody was at the table."
                        }
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_event_log",
                "Read the world's durable event log: deaths, fallen party members, burned towns, "
                        + "lore folded in, and every week the simulation advanced — including weeks its "
                        + "own clock turned while nobody was at the table. Call this at the start of a "
                        + "session, or whenever the party returns after downtime, to find out what the "
                        + "world did in their absence before narrating. Entries marked source=SCHEDULER "
                        + "happened unattended; type=AUTO_ADVANCE_FAILED means the world's clock jammed "
                        + "and those weeks never happened.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Long limitArg = safeOptionalLong(args, "limit");
                int limit = limitArg != null
                        ? (int) Math.max(1, Math.min(200, limitArg)) : 25;
                Long sinceId = safeOptionalLong(args, "since_id");
                Boolean unattendedOnly = McpToolRegistry.getOptionalBoolean(args, "unattended_only");
                List<WorldEventLogEntry> entries = sinceId != null
                        ? eventLogService.since(sim.simulationId(), sinceId, limit)
                        : eventLogService.recent(sim.simulationId(), limit);
                List<Map<String, Object>> rows = new java.util.ArrayList<>();
                for (WorldEventLogEntry entry : entries) {
                    boolean fromClock = WorldEventLogReadPort.SOURCE_SCHEDULER
                            .equals(entry.source());
                    if (Boolean.TRUE.equals(unattendedOnly) && !fromClock) {
                        continue;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", entry.id());
                    row.put("week", entry.week());
                    row.put("type", entry.type());
                    row.put("source", entry.source());
                    row.put("severity", entry.severity());
                    row.put("summary", entry.summary());
                    row.put("applied", entry.applied());
                    row.put("unattended", fromClock);
                    if (entry.npcId() != null) {
                        row.put("npcId", entry.npcId());
                    }
                    if (entry.characterId() != null) {
                        row.put("characterId", entry.characterId());
                    }
                    if (entry.locationRef() != null) {
                        row.put("locationRef", entry.locationRef());
                    }
                    row.put("at", entry.createdAt());
                    rows.add(row);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("simulationId", sim.simulationId());
                result.put("currentWeek", sim.currentWeek());
                result.put("totalRecorded", eventLogService.count(sim.simulationId()));
                result.put("entries", rows);
                if (!rows.isEmpty()) {
                    // The watermark for the next call, so a returning GM never re-reads a week.
                    result.put("latestId", rows.stream()
                            .map(row -> (Long) row.get("id"))
                            .max(Long::compareTo).orElse(null));
                }
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read the world event log: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification liveGraphQueryTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "intent": {"type": "string", "description": "OVERVIEW, SCHEMA, SEARCH, RELATIONS, DESCRIBE, NEIGHBORS, PATH, TIMELINE, FACTS, RANK, SUBGRAPH, COMMUNITIES, VERIFY, WHY, WHY_NOT, CALCULATE, SCENARIO, or SOLVE_TARGET"},
                        "entity_id": {"type": "string"},
                        "target_id": {"type": "string"},
                        "relation_type": {"type": "string"},
                        "query_text": {"type": "string"},
                        "direction": {"type": "string", "enum": ["OUTGOING", "INCOMING", "BOTH"]},
                        "max_depth": {"type": "integer", "minimum": 1, "maximum": 6},
                        "top_k": {"type": "integer", "minimum": 1, "maximum": 50},
                        "observer_entity_id": {"type": "string", "description": "Optional bot/NPC entity id to restrict results to their non-omniscient epistemic subgraph"},
                        "epistemic_radius": {"type": "integer", "minimum": 1, "maximum": 4},
                        "target_metric_label": {"type": "string"},
                        "control_metric_label": {"type": "string"},
                        "target_value": {"type": "number"},
                        "min_control": {"type": "number"},
                        "max_control": {"type": "number"},
                        "interventions": {"type": "object"}
                    },
                    "required": ["intent"]
                }
                """;
        Tool tool = new Tool(
                "query_world_sim_live_graph",
                "Run a read-only Kompile GraphQueryEngine query against the live world simulation graph, "
                        + "with optional non-omniscient observer_entity_id epistemic scoping and quantitative "
                        + "CALCULATE/SCENARIO/SOLVE_TARGET counterfactuals.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                Map<String, Object> result = graphAndBotFacade.queryLiveGraph(
                        sim.simulationId(),
                        new WorldLiveGraphQueryService.LiveQueryRequest(
                                McpToolRegistry.getOptionalString(args, "intent"),
                                McpToolRegistry.getOptionalString(args, "entity_id"),
                                McpToolRegistry.getOptionalString(args, "target_id"),
                                McpToolRegistry.getOptionalString(args, "relation_type"),
                                McpToolRegistry.getOptionalString(args, "query_text"),
                                McpToolRegistry.getOptionalString(args, "direction"),
                                optionalInt(args, "max_depth"),
                                optionalInt(args, "top_k"),
                                McpToolRegistry.getOptionalString(args, "observer_entity_id"),
                                optionalInt(args, "epistemic_radius"),
                                McpToolRegistry.getOptionalString(args, "target_metric_label"),
                                McpToolRegistry.getOptionalString(args, "control_metric_label"),
                                optionalDouble(args, "target_value"),
                                optionalDouble(args, "min_control"),
                                optionalDouble(args, "max_control"),
                                optionalDoubleMap(args, "interventions")));
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Live graph query failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification analyzeWorldHealthTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"}
                    }
                }
                """;
        Tool tool = new Tool(
                "analyze_world_health",
                "Compute structural world-building diagnostics: Louvain community modularity, disconnected "
                        + "components, isolated entities, top Brandes power brokers, native OWL-RL consistency "
                        + "violations, dangling references, and crisis sensitivity.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.analyzeWorldHealth(sim.simulationId()), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("World health analysis failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification discoverWorldRelationsTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "limit": {"type": "integer", "minimum": 1, "maximum": 50}
                    }
                }
                """;
        Tool tool = new Tool(
                "discover_world_relations",
                "Run Kompile RelationCandidateDiscovery over the live world graph to suggest plausible "
                        + "missing rivalries, allegiances, trade corridors, and artifact claims for world building.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                Integer limit = optionalInt(args, "limit");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.discoverMissingRelations(
                                sim.simulationId(), limit == null ? 15 : limit),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Relation discovery failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification checkWorldEntityAdmissionTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_name": {"type": "string"},
                        "entity_kind": {"type": "string"},
                        "aliases": {"type": "array", "items": {"type": "string"}},
                        "description": {"type": "string"}
                    },
                    "required": ["candidate_name"]
                }
                """;
        Tool tool = new Tool(
                "check_world_entity_admission",
                "Evaluate whether a proposed world entity should REUSE an existing canonical entity or "
                        + "CREATE_PROVISIONAL using Kompile collective entity resolution and graph admission.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.checkEntityAdmission(
                                sim.simulationId(),
                                McpToolRegistry.getOptionalString(args, "candidate_name"),
                                McpToolRegistry.getOptionalString(args, "entity_kind"),
                                optionalStringList(args, "aliases"),
                                McpToolRegistry.getOptionalString(args, "description")),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Entity admission check failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification previewWorldEntityImpactTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "entity_id": {"type": "string"}
                    },
                    "required": ["entity_id"]
                }
                """;
        Tool tool = new Tool(
                "preview_world_entity_impact",
                "Preview the non-mutating blast radius of editing or deleting a world entity (neighbors, "
                        + "2-hop reach, leadership vacancies, affected quests/rumors/secrets, stability baseline).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.previewEntityImpact(
                                sim.simulationId(),
                                McpToolRegistry.getOptionalString(args, "entity_id")),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Entity impact preview failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification submitBotObservationTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "bot_id": {"type": "string"},
                        "observer_entity_id": {"type": "string"},
                        "subject_name": {"type": "string"},
                        "subject_kind": {"type": "string"},
                        "subject_aliases": {"type": "array", "items": {"type": "string"}},
                        "target_id": {"type": "string"},
                        "relation_type": {"type": "string"},
                        "claim_summary": {"type": "string"},
                        "truth_score": {"type": "number"},
                        "source_reliability": {"type": "number"},
                        "severity": {"type": "number"},
                        "event_type": {"type": "string"},
                        "commit_to_state": {"type": "boolean"}
                    },
                    "required": ["bot_id"]
                }
                """;
        Tool tool = new Tool(
                "submit_bot_world_observation",
                "Submit a structured world-state observation from a hooked bot: resolves canonical entity "
                        + "identity, fuses conflicting beliefs with Dempster-Shafer HighConflictFusion (PCR5), "
                        + "and optionally commits the update to live world state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                boolean commit = Boolean.TRUE.equals(args.get("commit_to_state"));
                return McpToolRegistry.successResult(
                        graphAndBotFacade.processBotObservation(
                                sim.simulationId(),
                                new WorldBotStateHookService.BotObservationRequest(
                                        McpToolRegistry.getOptionalString(args, "bot_id"),
                                        McpToolRegistry.getOptionalString(args, "observer_entity_id"),
                                        McpToolRegistry.getOptionalString(args, "subject_name"),
                                        McpToolRegistry.getOptionalString(args, "subject_kind"),
                                        optionalStringList(args, "subject_aliases"),
                                        McpToolRegistry.getOptionalString(args, "target_id"),
                                        McpToolRegistry.getOptionalString(args, "relation_type"),
                                        McpToolRegistry.getOptionalString(args, "claim_summary"),
                                        optionalDouble(args, "truth_score"),
                                        optionalDouble(args, "source_reliability"),
                                        optionalDouble(args, "severity"),
                                        McpToolRegistry.getOptionalString(args, "event_type"),
                                        commit)),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Bot observation failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification evaluateBotActionTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "bot_id": {"type": "string"},
                        "actor_entity_id": {"type": "string"},
                        "target_entity_id": {"type": "string"},
                        "action_gene": {"type": "string"},
                        "action_label": {"type": "string"},
                        "base_plausibility": {"type": "number"},
                        "estimated_risk": {"type": "number"},
                        "risk_tolerance": {"type": "number"},
                        "scenario_metric_label": {"type": "string"},
                        "scenario_interventions": {"type": "object"}
                    },
                    "required": ["bot_id"]
                }
                """;
        Tool tool = new Tool(
                "evaluate_bot_world_action",
                "Evaluate a candidate bot action against live world state without mutating state: checks "
                        + "target-scoped epistemic preconditions (WHY_NOT missing facets), computes nested "
                        + "QeSemantics QBAF dialectical strength, and optionally runs a quantitative SCENARIO.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.evaluateBotAction(
                                sim.simulationId(),
                                new WorldBotStateHookService.BotActionEvaluationRequest(
                                        McpToolRegistry.getOptionalString(args, "bot_id"),
                                        McpToolRegistry.getOptionalString(args, "actor_entity_id"),
                                        McpToolRegistry.getOptionalString(args, "target_entity_id"),
                                        McpToolRegistry.getOptionalString(args, "action_gene"),
                                        McpToolRegistry.getOptionalString(args, "action_label"),
                                        optionalDouble(args, "base_plausibility"),
                                        optionalDouble(args, "estimated_risk"),
                                        optionalDouble(args, "risk_tolerance"),
                                        McpToolRegistry.getOptionalString(args, "scenario_metric_label"),
                                        optionalDoubleMap(args, "scenario_interventions"))),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Bot action evaluation failed: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification botDeltaFeedTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "since_id": {"type": "integer"},
                        "limit": {"type": "integer", "minimum": 1, "maximum": 200},
                        "observer_entity_id": {"type": "string"},
                        "epistemic_radius": {"type": "integer", "minimum": 1, "maximum": 4}
                    }
                }
                """;
        Tool tool = new Tool(
                "get_world_bot_delta",
                "Read cursor-based world-state delta events (since_id) for hooked bots, optionally "
                        + "filtered to events intersecting observer_entity_id's epistemic neighborhood.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) return McpToolRegistry.errorResult("No active world simulation found.");
                return McpToolRegistry.successResult(
                        graphAndBotFacade.readBotDelta(
                                sim.simulationId(),
                                safeOptionalLong(args, "since_id"),
                                optionalInt(args, "limit"),
                                McpToolRegistry.getOptionalString(args, "observer_entity_id"),
                                optionalInt(args, "epistemic_radius")),
                        objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Bot delta feed failed: " + e.getMessage());
            }
        });
    }

    private static Integer optionalInt(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof Number n) return n.intValue();
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static List<String> optionalStringList(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (!(value instanceof List<?> list)) return List.of();
        return list.stream().filter(java.util.Objects::nonNull).map(String::valueOf).toList();
    }

    private static Map<String, Double> optionalDoubleMap(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (!(value instanceof Map<?, ?> map)) return Map.of();
        Map<String, Double> out = new LinkedHashMap<>();
        map.forEach((k, v) -> {
            if (k != null && v instanceof Number n) {
                out.put(String.valueOf(k), n.doubleValue());
            } else if (k != null && v instanceof String s) {
                try {
                    out.put(String.valueOf(k), Double.parseDouble(s.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        });
        return out;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> compatibilityPayload(Object contract) {
        Map<String, Object> payload = objectMapper.convertValue(contract, Map.class);
        removeSchemaVersions(payload);
        return payload;
    }

    private static void removeSchemaVersions(Object value) {
        if (value instanceof Map<?, ?> map) {
            map.remove("schemaVersion");
            map.values().forEach(WorldSimMcpTools::removeSchemaVersions);
        } else if (value instanceof List<?> values) {
            values.forEach(WorldSimMcpTools::removeSchemaVersions);
        }
    }
}
