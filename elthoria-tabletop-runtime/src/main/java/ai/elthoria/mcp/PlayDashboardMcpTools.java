package ai.elthoria.mcp;

import ai.elthoria.application.port.CombatSessionPort;
import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.application.port.InitiativeTrackerReadPort;
import ai.elthoria.application.port.SceneExperiencePort;
import ai.elthoria.application.port.WorldSimulationCatalogPort;
import ai.elthoria.application.port.WorldSimulationLatestWeekPort;
import ai.elthoria.application.port.WorldSimulationOverviewPort;
import ai.elthoria.contracts.combat.CombatSessionSummary;
import ai.elthoria.contracts.game.GameSummary;
import ai.elthoria.contracts.combat.InitiativeTrackerSnapshot;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.models.dto.CharacterListItemDTO;
import ai.elthoria.services.CharacterService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static ai.elthoria.mcp.McpToolRegistry.getOptionalLong;
import static ai.elthoria.mcp.McpToolRegistry.successResult;

/**
 * Supplies the compact, player-safe state card rendered by the Kompile TUI.
 *
 * <p>The projection is deliberately assembled from application ports and an allowlist of
 * visible fields. In particular, it never serializes world aggregates, simulation summaries,
 * combat entities, rule configuration, or any other object that can carry GM-only state.</p>
 */
@Slf4j
@Component
public class PlayDashboardMcpTools {

    static final String SCHEMA_VERSION = "kompile.dashboard.v1";
    private static final int MAX_TITLE_LENGTH = 80;
    private static final int MAX_LINE_LENGTH = 100;
    private static final int MAX_METADATA_TEXT_LENGTH = 160;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private GameLifecyclePort gameLifecyclePort;

    @Autowired
    private WorldSimulationCatalogPort worldSimulationCatalogPort;

    @Autowired
    private WorldSimulationOverviewPort worldSimulationOverviewPort;

    @Autowired
    private WorldSimulationLatestWeekPort worldSimulationLatestWeekPort;

    @Autowired
    private SceneExperiencePort sceneExperiencePort;

    @Autowired
    private CombatSessionPort combatSessionPort;

    @Autowired
    private InitiativeTrackerReadPort initiativeTrackerReadPort;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(playDashboardTool());
    }

    private McpServerFeatures.SyncToolSpecification playDashboardTool() {
        String schema = """
                {
                  "type": "object",
                  "properties": {
                    "campaign_id": {
                      "type": "integer",
                      "description": "Optional campaign/game ID; overrides the active session snapshot."
                    },
                    "character_id": {
                      "type": "integer",
                      "description": "Optional player-character ID; overrides the active session snapshot."
                    },
                    "simulation_id": {
                      "type": "integer",
                      "description": "Optional world-simulation ID for the selected campaign."
                    }
                  },
                  "required": []
                }
                """;
        Tool tool = new Tool(
                "get_play_dashboard",
                "Read a compact player-safe dashboard for the active Elthoria campaign. "
                        + "This tool never selects or mutates campaign state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                return successResult(buildDashboard(args == null ? Map.of() : args), objectMapper);
            } catch (Exception exception) {
                log.warn("Failed to compose the Elthoria play dashboard", exception);
                return successResult(fallbackDashboard(), objectMapper);
            }
        });
    }

    private Map<String, Object> buildDashboard(Map<String, Object> args) {
        SessionSnapshot session = snapshotSession();
        boolean campaignOverride = args.containsKey("campaign_id") && args.get("campaign_id") != null;
        boolean characterOverride = args.containsKey("character_id") && args.get("character_id") != null;
        Long campaignId = campaignOverride
                ? getOptionalLong(args, "campaign_id") : session.campaignId();
        boolean sameSessionCampaign = campaignId != null
                && Objects.equals(campaignId, session.campaignId());
        Long characterId = characterOverride
                ? getOptionalLong(args, "character_id")
                : sameSessionCampaign ? session.characterId() : null;
        Long simulationId = getOptionalLong(args, "simulation_id");
        List<String> issues = new ArrayList<>();

        Map<String, Object> game = section("SETUP");
        Map<String, Object> character = section("IDLE");
        Map<String, Object> world = section("IDLE");
        Map<String, Object> scene = section("IDLE");
        Map<String, Object> combat = section("IDLE");
        Map<String, Object> map = section("IDLE");
        Map<String, Object> setup = new LinkedHashMap<>();

        if (campaignId == null) {
            GameSummary suggested = findOnlyGame(issues);
            if (suggested != null) {
                game = visibleGame(suggested, "SUGGESTED");
                setup.put("suggestedCampaign", Map.of(
                        "id", suggested.id(),
                        "name", visibleText(suggested.name(), "Untitled campaign")));
            }
            setup.put("required", true);
            setup.put("campaignRequired", true);
            setup.put("guidance", suggested == null
                    ? "Choose a campaign, then establish it with set_session_context."
                    : "Establish the suggested campaign with set_session_context to begin play.");
            setup.put("issues", List.copyOf(issues));
            String campaignLine = suggested == null
                    ? "Campaign: No campaign selected"
                    : "Campaign: " + visibleText(suggested.name(), "Untitled campaign") + " (suggested)";
            List<String> lines = List.of(
                    boundedLine(campaignLine),
                    "Hero: Waiting for a campaign",
                    "World: Waiting for a campaign",
                    "Scene: Idle",
                    "Combat: Idle",
                    "Map: Idle",
                    boundedLine(suggested == null
                            ? "Next: Choose a campaign and establish session context."
                            : "Next: Establish the suggested campaign; it was not selected automatically."));
            return finish(issues.isEmpty() ? "SETUP" : "PARTIAL",
                    "Elthoria Play — Setup", lines, game, character, world, scene, combat, map, setup);
        }

        Optional<GameSummary> selectedGame;
        try {
            selectedGame = gameLifecyclePort.find(campaignId);
        } catch (Exception exception) {
            recordIssue(issues, "Campaign details are temporarily unavailable.", exception);
            selectedGame = Optional.empty();
        }
        if (selectedGame == null || selectedGame.isEmpty()) {
            game.put("status", "INVALID");
            game.put("id", campaignId);
            if (issues.isEmpty()) {
                issues.add("The selected campaign is unavailable.");
            }
            setup.put("required", true);
            setup.put("campaignRequired", true);
            setup.put("guidance", "Choose an available campaign and reset session context.");
            setup.put("issues", List.copyOf(issues));
            return finish("PARTIAL", "Elthoria Play — Setup", List.of(
                            boundedLine("Campaign: Unavailable (#" + campaignId + ")"),
                            "Hero: Waiting for a valid campaign",
                            "World: Waiting for a valid campaign",
                            "Scene: Idle",
                            "Combat: Idle",
                            "Map: Idle",
                            "Next: Choose an available campaign and reset session context."),
                    game, character, world, scene, combat, map, setup);
        }

        GameSummary selected = selectedGame.get();
        if (selected.id() != null && !Objects.equals(selected.id(), campaignId)) {
            game.put("status", "INVALID");
            game.put("id", campaignId);
            issues.add("The selected campaign could not be verified.");
            setup.put("required", true);
            setup.put("campaignRequired", true);
            setup.put("guidance", "Choose an available campaign and reset session context.");
            setup.put("issues", List.copyOf(issues));
            return finish("PARTIAL", "Elthoria Play — Setup", List.of(
                            boundedLine("Campaign: Unavailable (#" + campaignId + ")"),
                            "Hero: Waiting for a valid campaign",
                            "World: Waiting for a valid campaign",
                            "Scene: Idle",
                            "Combat: Idle",
                            "Map: Idle",
                            "Next: Choose an available campaign and reset session context."),
                    game, character, world, scene, combat, map, setup);
        }
        game = visibleGame(selected, "ACTIVE");
        character = loadCharacter(campaignId, characterId, issues);
        WorldSelection worldSelection = loadWorld(campaignId, simulationId, issues);
        world = worldSelection.section();
        WorldSimulationOverview overview = worldSelection.overview();
        if (worldSelection.summary() != null) {
            scene = loadScene(
                    worldSelection.summary().id(), integerValue(world.get("latestWeek")), issues);
        }
        combat = loadCombat(campaignId, issues);
        map = loadMap(sameSessionCampaign ? session : SessionSnapshot.empty(),
                worldSelection.summary(), overview);

        boolean heroNeeded = characterId == null;
        boolean selectionRepair = "INVALID".equals(character.get("status"))
                || "INVALID".equals(world.get("status"))
                || "INVALID".equals(combat.get("status"));
        setup.put("required", selectionRepair);
        setup.put("campaignRequired", false);
        setup.put("heroRecommended", heroNeeded);
        setup.put("worldOptional", worldSelection.summary() == null);
        setup.put("issues", List.copyOf(issues));
        if (heroNeeded) {
            setup.put("guidance", "Choose a hero when play needs character-specific state.");
        } else if (!issues.isEmpty()) {
            setup.put("guidance", "Review the dashboard issues before the next stateful action.");
        } else {
            setup.put("guidance", "The campaign context is ready for play.");
        }

        String campaignName = visibleText(selected.name(), "Untitled campaign");
        List<String> lines = List.of(
                boundedLine("Campaign: " + campaignName),
                boundedLine(characterLine(character)),
                boundedLine(worldLine(world)),
                boundedLine(sceneLine(scene)),
                boundedLine(combatLine(combat)),
                boundedLine(mapLine(map)),
                boundedLine(nextLine(character, world, scene, combat, issues)));
        return finish(issues.isEmpty() ? "READY" : "PARTIAL",
                bounded("Elthoria Play — " + campaignName, MAX_TITLE_LENGTH), lines,
                game, character, world, scene, combat, map, setup);
    }

    private GameSummary findOnlyGame(List<String> issues) {
        try {
            List<GameSummary> games = gameLifecyclePort.list("lastPlayed");
            if (games == null) {
                return null;
            }
            List<GameSummary> visible = games.stream().filter(Objects::nonNull).toList();
            return visible.size() == 1 ? visible.get(0) : null;
        } catch (Exception exception) {
            recordIssue(issues, "Campaign choices are temporarily unavailable.", exception);
            return null;
        }
    }

    private Map<String, Object> loadCharacter(
            Long campaignId, Long characterId, List<String> issues) {
        Map<String, Object> result = section(characterId == null ? "IDLE" : "INVALID");
        if (characterId == null) {
            return result;
        }
        result.put("id", characterId);
        try {
            List<CharacterListItemDTO> characters = characterService
                    .getCharacterListItemsByGameId(campaignId);
            CharacterListItemDTO selected = characters == null ? null : characters.stream()
                    .filter(Objects::nonNull)
                    .filter(candidate -> candidate.getId() == characterId)
                    .findFirst()
                    .orElse(null);
            if (selected == null || (selected.getGameId() != null
                    && !Objects.equals(selected.getGameId(), campaignId))) {
                issues.add("The selected hero does not belong to this campaign.");
                return result;
            }
            result.put("status", "ACTIVE");
            result.put("name", visibleText(selected.getName(), "Unnamed hero"));
            result.put("level", Math.max(0, selected.getLevel()));
            result.put("currentHp", Math.max(0, selected.getCurrentHitPoints()));
            result.put("maxHp", Math.max(0, selected.getHitPoints()));
            if (selected.getRaceName() != null && !selected.getRaceName().isBlank()) {
                result.put("ancestry", bounded(cleanText(selected.getRaceName()), 60));
            }
        } catch (Exception exception) {
            result.put("status", "UNAVAILABLE");
            recordIssue(issues, "Hero details are temporarily unavailable.", exception);
        }
        return result;
    }

    private WorldSelection loadWorld(Long campaignId, Long requestedSimulationId, List<String> issues) {
        Map<String, Object> result = section("IDLE");
        WorldSimulationSummary summary;
        try {
            if (requestedSimulationId != null) {
                summary = worldSimulationCatalogPort.summary(requestedSimulationId);
                if (summary == null || !Objects.equals(summary.id(), requestedSimulationId)) {
                    result.put("status", "INVALID");
                    result.put("id", requestedSimulationId);
                    issues.add("The selected world simulation is unavailable.");
                    return new WorldSelection(result, null, null);
                }
                if (summary.gameId() != null && !Objects.equals(summary.gameId(), campaignId)) {
                    result.put("status", "INVALID");
                    result.put("id", requestedSimulationId);
                    issues.add("The selected world simulation does not belong to this campaign.");
                    return new WorldSelection(result, null, null);
                }
            } else {
                List<WorldSimulationSummary> simulations = worldSimulationCatalogPort.listForGame(campaignId);
                summary = chooseWorld(simulations);
                if (summary == null) {
                    return new WorldSelection(result, null, null);
                }
                if (summary.gameId() != null && !Objects.equals(summary.gameId(), campaignId)) {
                    result.put("status", "INVALID");
                    result.put("id", summary.id());
                    issues.add("The selected world simulation does not belong to this campaign.");
                    return new WorldSelection(result, null, null);
                }
            }
        } catch (Exception exception) {
            result.put("status", "UNAVAILABLE");
            recordIssue(issues, "World details are temporarily unavailable.", exception);
            return new WorldSelection(result, null, null);
        }

        result.put("status", "RUNNING".equalsIgnoreCase(summary.status())
                ? "ACTIVE" : "INACTIVE");
        result.put("id", summary.id());
        result.put("name", visibleText(summary.name(), "Unnamed world"));
        result.put("week", Math.max(0, summary.currentWeek()));
        result.put("season", visibleText(summary.season(), "Unknown season"));
        result.put("simulationStatus", safeStatus(summary.status()));
        result.put("primary", summary.primary());

        WorldSimulationOverview overview = null;
        try {
            WorldSimulationOverview candidate = worldSimulationOverviewPort.read(summary.id());
            if (candidate != null && Objects.equals(candidate.simulationId(), summary.id())) {
                overview = candidate;
                result.put("week", Math.max(0, candidate.week()));
                result.put("season", visibleText(candidate.season(), "Unknown season"));
                result.put("partyReputation", rounded(candidate.partyReputation()));
            } else if (candidate != null) {
                issues.add("The world overview did not match the selected simulation.");
            }
        } catch (Exception exception) {
            recordIssue(issues, "The world overview is temporarily unavailable.", exception);
        }

        try {
            WorldSimulationLatestWeek latest = worldSimulationLatestWeekPort.read(summary.id());
            if (latest != null && (latest.simulationId() == null
                    || Objects.equals(latest.simulationId(), summary.id()))) {
                if (latest.week() != null) {
                    result.put("latestWeek", Math.max(0, latest.week()));
                }
                if (latest.title() != null && !latest.title().isBlank()) {
                    result.put("latestWeekTitle", bounded(cleanText(latest.title()), MAX_METADATA_TEXT_LENGTH));
                }
                if (latest.majorEvents() != null && !latest.majorEvents().isEmpty()
                        && latest.majorEvents().get(0) != null
                        && latest.majorEvents().get(0).summary() != null) {
                    result.put("latestVisibleEvent", bounded(
                            cleanText(latest.majorEvents().get(0).summary()), MAX_METADATA_TEXT_LENGTH));
                }
            } else if (latest != null) {
                issues.add("The latest world report did not match the selected simulation.");
            }
        } catch (Exception exception) {
            recordIssue(issues, "The latest world report is temporarily unavailable.", exception);
        }
        return new WorldSelection(result, summary, overview);
    }

    private static WorldSimulationSummary chooseWorld(List<WorldSimulationSummary> simulations) {
        if (simulations == null || simulations.isEmpty()) {
            return null;
        }
        List<WorldSimulationSummary> available = simulations.stream()
                .filter(Objects::nonNull)
                .filter(value -> "RUNNING".equalsIgnoreCase(value.status()))
                .sorted(Comparator.comparing(WorldSimulationSummary::id,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return available.stream().filter(WorldSimulationSummary::primary).findFirst()
                .or(() -> available.stream().findFirst())
                .orElse(available.isEmpty() ? null : available.get(0));
    }

    private Map<String, Object> loadScene(
            Long simulationId, Integer latestWeek, List<String> issues) {
        Map<String, Object> result = section("IDLE");
        if (latestWeek == null) {
            return result;
        }
        try {
            List<SceneExperience> scenes = sceneExperiencePort.forWeek(simulationId, latestWeek);
            SceneExperience latest = scenes == null ? null : scenes.stream()
                    .filter(Objects::nonNull)
                    .filter(scene -> Double.isFinite(scene.visibility()) && scene.visibility() > 0.0)
                    .max(Comparator.comparingInt(SceneExperience::week)
                            .thenComparingInt(SceneExperience::index)
                            .thenComparing(SceneExperience::id,
                                    Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElse(null);
            if (latest == null) {
                return result;
            }
            result.put("status", "ACTIVE");
            result.put("id", bounded(cleanText(latest.id()), 80));
            result.put("title", visibleText(latest.title(), "Untitled scene"));
            result.put("week", Math.max(0, latest.week()));
            if (latest.locationName() != null && !latest.locationName().isBlank()) {
                result.put("location", bounded(cleanText(latest.locationName()), 80));
            }
            if (latest.endReason() != null && !latest.endReason().isBlank()) {
                result.put("endReason", bounded(cleanText(latest.endReason()), 80));
            }
        } catch (Exception exception) {
            result.put("status", "UNAVAILABLE");
            recordIssue(issues, "Scene details are temporarily unavailable.", exception);
        }
        return result;
    }

    private Map<String, Object> loadCombat(Long campaignId, List<String> issues) {
        Map<String, Object> result = section("IDLE");
        try {
            Optional<InitiativeTrackerSnapshot> trackerLookup =
                    initiativeTrackerReadPort.activeForGame(campaignId);
            InitiativeTrackerSnapshot tracker = trackerLookup == null
                    ? null : trackerLookup.orElse(null);
            if (tracker != null && tracker.active()) {
                if (!Objects.equals(tracker.gameId(), campaignId)) {
                    result.put("status", "INVALID");
                    issues.add("The active initiative tracker does not belong to this campaign.");
                    return result;
                }
                result.put("status", "ACTIVE");
                result.put("source", "INITIATIVE_TRACKER");
                result.put("id", tracker.trackerId());
                result.put("name", "Initiative");
                result.put("round", Math.max(1, tracker.round()));
                result.put("turn", Math.max(
                        1, tracker.combatantOffset() + tracker.currentTurnIndex() + 1));
                result.put("combatants", tracker.totalCombatants());
                if (tracker.currentActor() != null && !tracker.currentActor().isBlank()) {
                    String actor = tracker.currentActorPlayer()
                            ? tracker.currentActor() : "NPC combatant";
                    result.put("currentActor", bounded(
                            cleanText(actor), MAX_METADATA_TEXT_LENGTH));
                }
                return result;
            }
        } catch (Exception exception) {
            recordIssue(issues, "Initiative details are temporarily unavailable.", exception);
        }
        try {
            Optional<CombatSessionSummary> lookup = combatSessionPort.mostRecent(campaignId);
            CombatSessionSummary session = lookup == null ? null : lookup.orElse(null);
            if (session == null || !Boolean.TRUE.equals(session.isActive())) {
                return result;
            }
            if (session.gameId() != null && !Objects.equals(session.gameId(), campaignId)) {
                result.put("status", "INVALID");
                issues.add("The active combat session does not belong to this campaign.");
                return result;
            }
            result.put("status", "ACTIVE");
            result.put("id", session.id());
            result.put("name", visibleText(session.name(), "Combat encounter"));
            result.put("round", positiveOrDefault(session.currentRound(), 1));
            result.put("turn", positiveOrDefault(session.currentTurn(), 1));
            if (session.entityCount() != null) {
                result.put("combatants", Math.max(0, session.entityCount()));
            }
        } catch (Exception exception) {
            result.put("status", "UNAVAILABLE");
            recordIssue(issues, "Combat details are temporarily unavailable.", exception);
        }
        return result;
    }

    private Map<String, Object> loadMap(
            SessionSnapshot session,
            WorldSimulationSummary simulation,
            WorldSimulationOverview overview) {
        Map<String, Object> result = section("IDLE");
        if (session.campaignMapId() != null) {
            result.put("campaignMapId", session.campaignMapId());
        }
        if (session.gridId() != null && !session.gridId().isBlank()) {
            result.put("tacticalGridId", bounded(cleanText(session.gridId()), 80));
        }
        Long worldMapId = simulation == null ? null : simulation.mapEntityId();
        if (overview != null && overview.map() != null && overview.map().mapEntityId() != null) {
            worldMapId = overview.map().mapEntityId();
        }
        if (worldMapId != null) {
            result.put("worldMapId", worldMapId);
        }

        String hex = session.hexX() == null || session.hexY() == null
                ? null : session.hexX() + "," + session.hexY();
        if (hex == null && overview != null && overview.travel() != null) {
            hex = cleanText(overview.travel().currentHexCoordinate());
        }
        if (hex != null && !hex.isBlank()) {
            result.put("hex", bounded(hex, 40));
        }
        if (session.terrain() != null && !session.terrain().isBlank()) {
            result.put("terrain", bounded(cleanText(session.terrain()), 60));
        }
        if (Boolean.TRUE.equals(session.explored())
                && session.poiName() != null && !session.poiName().isBlank()) {
            result.put("location", bounded(cleanText(session.poiName()), 80));
        } else {
            String settlement = currentSettlementName(overview, hex);
            if (settlement != null) {
                result.put("location", settlement);
            }
        }
        if (result.size() > 1) {
            result.put("status", "ACTIVE");
        }
        return result;
    }

    private static String currentSettlementName(WorldSimulationOverview overview, String hex) {
        if (overview == null || overview.map() == null || hex == null
                || overview.map().settlements() == null) {
            return null;
        }
        return overview.map().settlements().stream()
                .filter(Objects::nonNull)
                .filter(settlement -> hex.equals(cleanText(settlement.hex())))
                .map(WorldSimulationOverview.SettlementSummary::name)
                .filter(Objects::nonNull)
                .map(PlayDashboardMcpTools::cleanText)
                .filter(value -> !value.isBlank())
                .map(value -> bounded(value, 80))
                .findFirst()
                .orElse(null);
    }

    private Map<String, Object> finish(
            String status,
            String title,
            List<String> lines,
            Map<String, Object> game,
            Map<String, Object> character,
            Map<String, Object> world,
            Map<String, Object> scene,
            Map<String, Object> combat,
            Map<String, Object> map,
            Map<String, Object> setup) {
        Map<String, Object> visibleState = new LinkedHashMap<>();
        visibleState.put("schemaVersion", SCHEMA_VERSION);
        visibleState.put("title", bounded(cleanText(title), MAX_TITLE_LENGTH));
        visibleState.put("lines", lines.stream().limit(8)
                .map(PlayDashboardMcpTools::boundedLine).toList());
        visibleState.put("status", status);
        visibleState.put("game", game);
        visibleState.put("character", character);
        visibleState.put("world", world);
        visibleState.put("scene", scene);
        visibleState.put("combat", combat);
        visibleState.put("map", map);
        visibleState.put("setup", setup);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("schemaVersion", SCHEMA_VERSION);
        result.put("title", visibleState.get("title"));
        result.put("lines", visibleState.get("lines"));
        result.put("status", status);
        result.put("contextVersion", contextVersion(visibleState));
        result.put("game", game);
        result.put("character", character);
        result.put("world", world);
        result.put("scene", scene);
        result.put("combat", combat);
        result.put("map", map);
        result.put("setup", setup);
        return result;
    }

    private Map<String, Object> fallbackDashboard() {
        Map<String, Object> setup = new LinkedHashMap<>();
        setup.put("required", true);
        setup.put("campaignRequired", true);
        setup.put("guidance", "Dashboard state is temporarily unavailable; establish context and try again.");
        setup.put("issues", List.of("Dashboard state is temporarily unavailable."));
        return finish("PARTIAL", "Elthoria Play — Setup", List.of(
                        "Campaign: Temporarily unavailable",
                        "Hero: Idle",
                        "World: Idle",
                        "Scene: Idle",
                        "Combat: Idle",
                        "Map: Idle",
                        "Next: Establish session context and try again."),
                section("UNAVAILABLE"), section("IDLE"), section("IDLE"),
                section("IDLE"), section("IDLE"), section("IDLE"), setup);
    }

    private SessionSnapshot snapshotSession() {
        ActiveSessionContext.SessionState state = activeSessionContext.get();
        if (state == null) {
            return SessionSnapshot.empty();
        }
        return new SessionSnapshot(
                state.getCampaignId(),
                state.characterId,
                state.getActiveCampaignMapId(),
                state.getActiveGridId(),
                state.getHexX(),
                state.getHexY(),
                state.getHexTerrainType(),
                state.getHexPoiName(),
                state.getHexExplored());
    }

    private String contextVersion(Map<String, Object> visibleState) {
        byte[] source;
        try {
            source = objectMapper.writeValueAsBytes(visibleState);
        } catch (JsonProcessingException exception) {
            source = visibleState.toString().getBytes(StandardCharsets.UTF_8);
        }
        try {
            return "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static Map<String, Object> visibleGame(GameSummary game, String status) {
        Map<String, Object> result = section(status);
        result.put("id", game.id());
        result.put("name", visibleText(game.name(), "Untitled campaign"));
        if (game.gameSystem() != null && !game.gameSystem().isBlank()) {
            result.put("system", bounded(cleanText(game.gameSystem()), 60));
        }
        return result;
    }

    private static Map<String, Object> section(String status) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", status);
        return result;
    }

    private static void recordIssue(List<String> issues, String safeIssue, Exception exception) {
        issues.add(safeIssue);
        log.debug("Play dashboard section unavailable: {}", safeIssue, exception);
    }

    private static String characterLine(Map<String, Object> character) {
        if (!"ACTIVE".equals(character.get("status"))) {
            return "INVALID".equals(character.get("status"))
                    ? "Hero: Selected hero is unavailable" : "Hero: Not selected";
        }
        return "Hero: " + character.get("name") + " — L" + character.get("level")
                + " — HP " + character.get("currentHp") + "/" + character.get("maxHp");
    }

    private static String worldLine(Map<String, Object> world) {
        if (!"ACTIVE".equals(world.get("status"))) {
            return "UNAVAILABLE".equals(world.get("status"))
                    || "INVALID".equals(world.get("status"))
                    ? "World: Temporarily unavailable" : "World: No living world selected";
        }
        return "World: " + world.get("name") + " — Week " + world.get("week")
                + " — " + world.get("season");
    }

    private static String sceneLine(Map<String, Object> scene) {
        if (!"ACTIVE".equals(scene.get("status"))) {
            return "UNAVAILABLE".equals(scene.get("status"))
                    ? "Scene: Temporarily unavailable" : "Scene: Idle";
        }
        String location = scene.containsKey("location") ? " — " + scene.get("location") : "";
        return "Scene: " + scene.get("title") + location;
    }

    private static String combatLine(Map<String, Object> combat) {
        if (!"ACTIVE".equals(combat.get("status"))) {
            return "UNAVAILABLE".equals(combat.get("status"))
                    ? "Combat: Temporarily unavailable" : "Combat: Idle";
        }
        String actor = combat.containsKey("currentActor")
                ? " — " + combat.get("currentActor") + " acting" : "";
        return "Combat: " + combat.get("name") + " — Round " + combat.get("round")
                + ", turn " + combat.get("turn") + actor;
    }

    private static String mapLine(Map<String, Object> map) {
        if (!"ACTIVE".equals(map.get("status"))) {
            return "Map: Idle";
        }
        if (map.containsKey("location") && map.containsKey("hex")) {
            return "Map: " + map.get("location") + " — Hex " + map.get("hex");
        }
        if (map.containsKey("hex")) {
            return "Map: Hex " + map.get("hex");
        }
        if (map.containsKey("tacticalGridId")) {
            return "Map: Tactical grid " + map.get("tacticalGridId");
        }
        Object id = map.containsKey("campaignMapId")
                ? map.get("campaignMapId") : map.get("worldMapId");
        return "Map: Map #" + id;
    }

    private static String nextLine(
            Map<String, Object> character,
            Map<String, Object> world,
            Map<String, Object> scene,
            Map<String, Object> combat,
            List<String> issues) {
        if (!issues.isEmpty()) {
            return "Next: Review setup guidance, then retry the affected read.";
        }
        if (!"ACTIVE".equals(character.get("status"))) {
            return "Next: Choose a hero or continue with campaign-level play.";
        }
        if ("ACTIVE".equals(combat.get("status"))) {
            return "Next: Resolve the current combat turn.";
        }
        if ("ACTIVE".equals(scene.get("status"))) {
            return "Next: Continue the current scene.";
        }
        if (!"ACTIVE".equals(world.get("status"))) {
            return "Next: Frame the next scene; a living world is optional.";
        }
        return "Next: Ask what the hero does next.";
    }

    private static int positiveOrDefault(Integer value, int fallback) {
        return value == null || value < 1 ? fallback : value;
    }

    private static Integer integerValue(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private static double rounded(double value) {
        if (!Double.isFinite(value)) {
            return 0.0;
        }
        return Math.round(value * 100.0) / 100.0;
    }

    private static String safeStatus(String value) {
        String cleaned = cleanText(value).toUpperCase();
        return cleaned.matches("[A-Z][A-Z0-9_ -]{0,31}") ? cleaned : "UNKNOWN";
    }

    private static String visibleText(String value, String fallback) {
        String cleaned = cleanText(value);
        return cleaned.isBlank() ? fallback : bounded(cleaned, MAX_METADATA_TEXT_LENGTH);
    }

    private static String cleanText(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
    }

    private static String boundedLine(String value) {
        return bounded(cleanText(value), MAX_LINE_LENGTH);
    }

    private static String bounded(String value, int limit) {
        if (value == null || value.length() <= limit) {
            return value == null ? "" : value;
        }
        return value.substring(0, Math.max(0, limit - 1)).stripTrailing() + "…";
    }

    private record WorldSelection(
            Map<String, Object> section,
            WorldSimulationSummary summary,
            WorldSimulationOverview overview) {
    }

    private record SessionSnapshot(
            Long campaignId,
            Long characterId,
            Long campaignMapId,
            String gridId,
            Integer hexX,
            Integer hexY,
            String terrain,
            String poiName,
            Boolean explored) {

        private static SessionSnapshot empty() {
            return new SessionSnapshot(null, null, null, null, null, null, null, null, null);
        }
    }
}
