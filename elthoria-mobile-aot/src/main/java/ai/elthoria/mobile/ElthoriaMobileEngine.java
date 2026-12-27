package ai.elthoria.mobile;

import ai.elthoria.oracle.MythicFateChart;
import ai.elthoria.rules.CombatTacticalDecisionService;
import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.dto.LoreIntakePreview;
import ai.elthoria.worldsim.dto.LoreIntakeRequest;
import ai.elthoria.worldsim.dto.WorldEntityRequest;
import ai.elthoria.worldsim.engine.WorldSimEngine;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.engine.reasoning.BeliefWorldService;
import ai.elthoria.worldsim.engine.reasoning.WorldBotStateHookService;
import ai.elthoria.worldsim.engine.reasoning.WorldBuildingGraphService;
import ai.elthoria.worldsim.engine.reasoning.WorldInsightService;
import ai.elthoria.worldsim.engine.reasoning.WorldLiveGraphQueryService;
import ai.elthoria.worldsim.engine.reasoning.WorldQuantitativeScenarioService;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.lore.WorldLoreIntakePolicy;
import ai.elthoria.worldsim.lore.WorldLoreReconciliationPolicy;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java, zero-Spring, zero-JPA embedded Elthoria Mobile Harness engine.
 *
 * <p>Designed to run identically on a JVM (unit tests) and inside a stock-GraalVM 21 AOT
 * mobile native library ({@code libelthoria_harness_android.so} on Android arm64-v8a and
 * {@code ElthoriaHarness.xcframework} on iOS arm64 + Simulator).</p>
 *
 * <p>Persists each world atomically under {@code <dataDir>/worlds/<worldId>.json}, exports
 * weekly {@code .kgraph} archives under {@code <dataDir>/worlds/<worldId>-week-<N>.kgraph},
 * and records cursor-addressable bot delta logs in {@code <dataDir>/worlds/<worldId>.events.jsonl}.</p>
 */
public final class ElthoriaMobileEngine implements AutoCloseable {

    private static final ObjectMapper MAPPER = createMapper();

    private final Path dataDir;
    private final Path worldsDir;
    private final WorldSimEngine worldSimEngine;
    private final GraphReasoningSystem graphReasoningSystem;
    private final WorldLiveGraphQueryService liveGraphQueryService;
    private final WorldBuildingGraphService worldBuildingGraphService;
    private final WorldBotStateHookService botStateHookService;
    private final WorldSimManualEditor manualEditor;
    private final WorldLoreIntakePolicy loreIntakePolicy;
    private final CombatTacticalDecisionService combatDecisionService;
    private final MobileBoardVisionBridge boardVisionBridge;
    private final MobilePlayWorkspaceBridge playWorkspaceBridge;
    private final Map<String, WorldSimState> loadedWorlds = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> eventSequences = new ConcurrentHashMap<>();
    private volatile String lastActiveWorldId;

    public ElthoriaMobileEngine(Path dataDir) throws IOException {
        this.dataDir = dataDir.toAbsolutePath().normalize();
        this.worldsDir = this.dataDir.resolve("worlds");
        Files.createDirectories(this.worldsDir);

        this.worldSimEngine = WorldSimEngine.createStandalone();
        this.graphReasoningSystem = new GraphReasoningSystem();
        BeliefWorldService beliefWorldService = new BeliefWorldService();
        WorldInsightService worldInsightService = new WorldInsightService();
        WorldQuantitativeScenarioService quantitativeScenarioService = new WorldQuantitativeScenarioService();
        this.liveGraphQueryService = new WorldLiveGraphQueryService(
                graphReasoningSystem, beliefWorldService, quantitativeScenarioService);
        this.worldBuildingGraphService = new WorldBuildingGraphService(
                graphReasoningSystem, worldInsightService, quantitativeScenarioService);
        this.botStateHookService = new WorldBotStateHookService(
                worldBuildingGraphService, beliefWorldService, quantitativeScenarioService);
        this.manualEditor = new WorldSimManualEditor();
        LoreConstraintCompiler compiler = new LoreConstraintCompiler();
        LoreConstraintValidator validator = new LoreConstraintValidator();
        WorldLoreReconciliationPolicy reconciliationPolicy = new WorldLoreReconciliationPolicy(validator, manualEditor);
        this.loreIntakePolicy = new WorldLoreIntakePolicy(compiler, validator, manualEditor, reconciliationPolicy);
        this.combatDecisionService = new CombatTacticalDecisionService();
        this.boardVisionBridge = new MobileBoardVisionBridge(this.dataDir, MAPPER);
        this.playWorkspaceBridge = new MobilePlayWorkspaceBridge(this.dataDir, MAPPER);
    }

    /** Dispatch a JSON-RPC method and return a JSON envelope {@code {"ok":true,"data":...}}. */
    public String callJson(String method, String paramsJson) {
        try {
            String normalized = method == null ? "" : method.trim();
            JsonNode params = (paramsJson == null || paramsJson.isBlank())
                    ? MAPPER.createObjectNode()
                    : MAPPER.readTree(paramsJson);
            Object data = dispatch(normalized, params);
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("ok", true);
            envelope.put("method", normalized);
            envelope.put("data", data);
            return MAPPER.writeValueAsString(envelope);
        } catch (Throwable t) {
            try {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("ok", false);
                error.put("method", method);
                error.put("error", t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
                error.put("errorType", t.getClass().getName());
                return MAPPER.writeValueAsString(error);
            } catch (Exception fallback) {
                return "{\"ok\":false,\"error\":\"serialization failure\"}";
            }
        }
    }

    private Object dispatch(String method, JsonNode params) throws Exception {
        return switch (method) {
            case "harness.info" -> harnessInfo();
            case "tools.list" -> listTools(params);
            case "tools.search", "mcp_tool_search" -> searchTools(params);
            case "tools.call", "mcp_tool_call" -> invokeDiscoveredTool(params);
            case "world.create" -> createWorld(params);
            case "world.list" -> listWorlds();
            case "world.get", "world.overview" -> getWorldOverview(params);
            case "world.delete" -> deleteWorld(params);
            case "world.advance" -> advanceWorld(params);
            case "world.entity.add" -> addEntity(params);
            case "world.entity.update" -> updateEntity(params);
            case "world.entity.remove" -> removeEntity(params);
            case "world.lore.preview" -> previewLore(params);
            case "world.health" -> worldHealth(params);
            case "world.discover_relations" -> discoverRelations(params);
            case "world.entity.admission" -> checkEntityAdmission(params);
            case "world.entity.impact" -> previewEntityImpact(params);
            case "graph.query" -> queryLiveGraph(params);
            case "bot.observe" -> processBotObservation(params);
            case "bot.evaluate_action" -> evaluateBotAction(params);
            case "bot.delta" -> readBotDelta(params);
            case "combat.recommend" -> recommendCombatAction(params);
            case "oracle.fate_check" -> fateCheck(params);
            case "dice.roll" -> rollDiceExpression(params);
            case "board.create" -> boardVisionBridge.createBoard(params);
            case "board.generate" -> boardVisionBridge.generateBoard(params);
            case "board.list" -> Map.of("boards", boardVisionBridge.listBoards());
            case "board.get", "board.state" -> boardVisionBridge.getBoard(params);
            case "board.move_token" -> boardVisionBridge.moveToken(params);
            case "board.toggle_fog" -> boardVisionBridge.toggleFog(params);
            case "board.calibrate" -> boardVisionBridge.calibrate(params);
            case "board.mini.register", "board.register_mini" -> boardVisionBridge.registerMini(params);
            case "board.mini.list" -> boardVisionBridge.listMinis(params);
            case "board.observe" -> boardVisionBridge.observe(params);
            case "board.commit" -> commitMobileBoard(params);
            case "board.session_log" -> boardVisionBridge.sessionLog(params);
            case "hex_map.generate" -> playWorkspaceBridge.generateHexMap(params);
            case "hex_map.get" -> playWorkspaceBridge.getHexMap(params);
            case "hex_map.list" -> Map.of("maps", playWorkspaceBridge.listHexMaps());
            case "hex_map.update_hex" -> playWorkspaceBridge.updateHex(params);
            case "hero.upsert" -> playWorkspaceBridge.upsertHero(params);
            case "hero.get" -> {
                MobilePlayWorkspaceBridge.HeroState h = playWorkspaceBridge.getHero();
                yield h != null ? h : Map.of("status", "IDLE");
            }
            case "hero.hp" -> playWorkspaceBridge.adjustHeroHp(params);
            case "combat.start" -> playWorkspaceBridge.startCombat(params);
            case "combat.next_turn" -> playWorkspaceBridge.nextTurn();
            case "combat.end" -> playWorkspaceBridge.endCombat();
            case "combat.status" -> playWorkspaceBridge.getCombat();
            case "play.dashboard", "get_play_dashboard" -> playDashboard(params);
            default -> throw new IllegalArgumentException("Unknown Elthoria mobile method: " + method);
        };
    }

    private Map<String, Object> playDashboard(JsonNode params) throws IOException {
        String worldId = textOr(params, "worldId", lastActiveWorldId);
        if (worldId == null || worldId.isBlank()) {
            List<String> worlds = listWorldIds();
            if (!worlds.isEmpty()) worldId = worlds.get(0);
        }
        String worldName = null;
        Integer worldWeek = null;
        if (worldId != null && !worldId.isBlank()) {
            try {
                WorldSimState ws = loadWorld(worldId);
                worldName = worldId;
                worldWeek = ws.getWeek();
                lastActiveWorldId = worldId;
            } catch (Exception ignored) {
            }
        }
        return playWorkspaceBridge.buildPlayDashboard(
                worldId, worldName, worldWeek,
                boardVisionBridge.lastActiveBoardId(),
                boardVisionBridge.lastActiveBoardName());
    }

    private Map<String, Object> harnessInfo() throws IOException {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("product", "elthoria-mobile-aot");
        info.put("abiVersion", 1);
        info.put("dataDir", dataDir.toString());
        info.put("worlds", listWorldIds());
        info.put("methods", ElthoriaMobileToolCatalog.allMethodNames());
        info.put("toolCount", ElthoriaMobileToolCatalog.all().size());
        return info;
    }

    private Map<String, Object> listTools(JsonNode params) {
        String category = textOr(params, "category", "");
        List<Map<String, Object>> tools = category.isBlank()
                ? ElthoriaMobileToolCatalog.toCatalogEntries()
                : ElthoriaMobileToolCatalog.search("", category, 50);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("toolCount", tools.size());
        out.put("tools", tools);
        return out;
    }

    private Map<String, Object> searchTools(JsonNode params) {
        String query = textOr(params, "query", "");
        String category = textOr(params, "category", "");
        int limit = intOr(params, "limit", 8);
        List<Map<String, Object>> matches = ElthoriaMobileToolCatalog.search(query, category, limit);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", query);
        out.put("matchCount", matches.size());
        out.put("totalTools", ElthoriaMobileToolCatalog.all().size());
        out.put("tools", matches);
        return out;
    }

    private Object invokeDiscoveredTool(JsonNode params) throws Exception {
        String target = textOr(params, "name", textOr(params, "tool", textOr(params, "method", "")));
        if (target.isBlank()) {
            throw new IllegalArgumentException("Missing required 'name' parameter for tools.call");
        }
        if ("tools.call".equals(target) || "mcp_tool_call".equals(target)) {
            throw new IllegalArgumentException("Recursive tools.call is not allowed");
        }
        JsonNode argsNode = params.has("arguments") ? params.get("arguments")
                : (params.has("params") ? params.get("params") : MAPPER.createObjectNode());
        if (argsNode != null && argsNode.isTextual()) {
            String raw = argsNode.asText().trim();
            argsNode = raw.isEmpty() ? MAPPER.createObjectNode() : MAPPER.readTree(raw);
        }
        if (argsNode == null || argsNode.isNull()) {
            argsNode = MAPPER.createObjectNode();
        }
        return dispatch(target.trim(), argsNode);
    }

    private Map<String, Object> fateCheck(JsonNode params) {
        String question = textOr(params, "question", "");
        String oddsRaw = textOr(params, "likelihood", textOr(params, "odds", "FIFTY_FIFTY"));
        int chaos = Math.max(1, Math.min(9, intOr(params, "chaosFactor", 5)));
        int roll = params.has("roll") && params.get("roll").isNumber()
                ? params.get("roll").asInt()
                : ThreadLocalRandom.current().nextInt(1, 101);
        MythicFateChart.Result res = MythicFateChart.resolve(oddsRaw, chaos, roll);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("question", question);
        out.put("odds", res.odds().name());
        out.put("chaosFactor", res.chaosFactor());
        out.put("roll", res.roll());
        out.put("yesTarget", res.yesTarget());
        out.put("exceptionalYesAt", res.exceptionalYesAt());
        out.put("exceptionalNoFrom", res.exceptionalNoFrom());
        out.put("answer", res.answer());
        out.put("yes", res.yes());
        out.put("exceptional", res.exceptional());
        out.put("randomEvent", res.randomEvent());
        return out;
    }

    private static final Pattern DICE_PATTERN = Pattern.compile(
            "^\\s*(\\d*)d(\\d+)(?:(kh|kl)(\\d+))?([+-]\\d+)?\\s*$", Pattern.CASE_INSENSITIVE);

    private Map<String, Object> rollDiceExpression(JsonNode params) {
        String expr = textOr(params, "expression", textOr(params, "dice", "1d20"));
        String label = textOr(params, "label", "");
        Matcher m = DICE_PATTERN.matcher(expr);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "Invalid dice expression '" + expr + "'. Examples: 1d20+5, 2d6+3, 4d6kh3, 2d20kl1.");
        }
        int count = m.group(1).isEmpty() ? 1 : Integer.parseInt(m.group(1));
        int sides = Integer.parseInt(m.group(2));
        if (count < 1 || count > 100 || sides < 2 || sides > 1000) {
            throw new IllegalArgumentException("Dice bounds out of range (1..100 dice, d2..d1000).");
        }
        String keepMode = m.group(3) != null ? m.group(3).toLowerCase(Locale.ROOT) : "";
        int keepCount = m.group(4) != null ? Integer.parseInt(m.group(4)) : count;
        int modifier = m.group(5) != null ? Integer.parseInt(m.group(5)) : 0;

        Random rng = params.has("seed") && params.get("seed").isNumber()
                ? new Random(params.get("seed").asLong())
                : ThreadLocalRandom.current();
        List<Integer> rolls = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rolls.add(rng.nextInt(sides) + 1);
        }
        List<Integer> kept = new ArrayList<>(rolls);
        if (!keepMode.isEmpty() && keepCount > 0 && keepCount < kept.size()) {
            kept.sort("kh".equals(keepMode) ? Comparator.reverseOrder() : Comparator.naturalOrder());
            kept = new ArrayList<>(kept.subList(0, keepCount));
        }
        int subtotal = 0;
        for (int v : kept) subtotal += v;
        int total = subtotal + modifier;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("expression", expr.trim());
        if (!label.isBlank()) out.put("label", label);
        out.put("rolls", rolls);
        out.put("kept", kept);
        out.put("modifier", modifier);
        out.put("total", total);
        return out;
    }

    private Object commitMobileBoard(JsonNode params) throws IOException {
        return boardVisionBridge.commit(params, (worldId, entityId, displayName, subjectId, to, distFeet, conf, utterance) -> {
            WorldSimState state = loadWorld(worldId);
            String claim = displayName + " moved " + distFeet + " ft to square (" + to.x() + "," + to.y() + ")"
                    + (utterance != null && !utterance.isBlank() ? ": \"" + utterance.trim() + "\"" : "");
            var req = new WorldBotStateHookService.BotObservationRequest(
                    "elthoria-mobile-board", entityId, displayName, "agent",
                    List.of(subjectId), null, "observed_at_position", claim,
                    Math.max(0.5, Math.min(1.0, conf)), 0.95, 0.25, "BOARD_OBSERVATION", true);
            Map<String, Object> res = botStateHookService.processObservation(state, req);
            if (Boolean.TRUE.equals(res.get("committed"))) {
                saveWorld(worldId, state);
                appendDeltaEvent(worldId, state.getWeek(), "BOARD_OBSERVATION", "mobile-board", claim,
                        Map.of("entityId", entityId, "x", to.x(), "y", to.y(), "distanceFeet", distFeet));
                return true;
            }
            return false;
        });
    }

    private Map<String, Object> createWorld(JsonNode params) throws IOException {
        String worldId = sanitizeWorldId(textOr(params, "worldId", "world-" + System.currentTimeMillis()));
        String seed = textOr(params, "seed", worldId);
        WorldSimState state = WorldSimState.builder()
                .runId(worldId)
                .seed(seed)
                .week(0)
                .build();
        state.getParty().setReputation(doubleOr(params, "partyReputation", 0.55));
        PolityState crown = PolityState.builder()
                .id("polity.crown")
                .legitimacy(doubleOr(params, "crownLegitimacy", 0.65))
                .debt(doubleOr(params, "crownDebt", 0.25))
                .build();
        state.getMacro().getPolities().put(crown.getId(), crown);
        state.getMacro().setFaminePressure(doubleOr(params, "faminePressure", 0.15));
        state.getMacro().setWarPrevalence(doubleOr(params, "warPrevalence", 0.15));
        state.getMacro().setTradeConnectivity(doubleOr(params, "tradeConnectivity", 0.65));

        saveWorld(worldId, state);
        appendDeltaEvent(worldId, state.getWeek(), "WORLD_CREATED", "mobile",
                "Created world '" + worldId + "' (seed=" + seed + ")", Map.of("worldId", worldId, "seed", seed));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("worldId", worldId);
        out.put("seed", seed);
        out.put("week", state.getWeek());
        return out;
    }

    private Map<String, Object> listWorlds() throws IOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String worldId : listWorldIds()) {
            WorldSimState state = loadWorld(worldId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("worldId", worldId);
            row.put("seed", state.getSeed());
            row.put("week", state.getWeek());
            row.put("agentCount", state.getAgents().size());
            row.put("factionCount", state.getFactions().size());
            row.put("regionCount", state.getRegions().size());
            row.put("settlementCount", state.getSettlements().size());
            row.put("rumorCount", state.getRumors().size());
            rows.add(row);
        }
        return Map.of("worlds", rows);
    }

    private Map<String, Object> getWorldOverview(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldSimState state = loadWorld(worldId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("worldId", worldId);
        out.put("seed", state.getSeed());
        out.put("week", state.getWeek());
        out.put("season", state.getSeason() != null ? state.getSeason().name() : null);
        out.put("partyReputation", state.getParty().getReputation());
        out.put("agentCount", state.getAgents().size());
        out.put("factionCount", state.getFactions().size());
        out.put("houseCount", state.getHouses().size());
        out.put("regionCount", state.getRegions().size());
        out.put("settlementCount", state.getSettlements().size());
        out.put("rumorCount", state.getRumors().size());
        out.put("secretCount", state.getIntrigueSecrets().size());
        out.put("pendingWorldEvents", state.getPendingWorldEvents().size());
        return out;
    }

    private Map<String, Object> deleteWorld(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        loadedWorlds.remove(worldId);
        eventSequences.remove(worldId);
        boolean deleted = Files.deleteIfExists(worldJsonPath(worldId));
        Files.deleteIfExists(worldEventsPath(worldId));
        return Map.of("worldId", worldId, "deleted", deleted);
    }

    private Map<String, Object> advanceWorld(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldSimState state = loadWorld(worldId);
        PartyAction action = new PartyAction();
        if (params.has("partyAction") && params.get("partyAction").isObject()) {
            action = MAPPER.treeToValue(params.get("partyAction"), PartyAction.class);
        }
        int weeks = Math.max(1, Math.min(12, intOr(params, "weeks", 1)));
        WeekResult lastResult = null;
        for (int i = 0; i < weeks; i++) {
            lastResult = worldSimEngine.simulateWeek(state, action);
            if (boolOr(params, "exportKgraph", true)) {
                exportKgraphArchive(worldId, state, lastResult.getWeek());
            }
            int weekEventCount = lastResult.getMajorEvents().size() + lastResult.getNewIncidents().size();
            appendDeltaEvent(worldId, lastResult.getWeek(), "WEEK_ADVANCED", "sim",
                    "Advanced world '" + worldId + "' through week " + lastResult.getWeek(),
                    Map.of("week", lastResult.getWeek(),
                            "eventCount", weekEventCount,
                            "significantEventCount", lastResult.getSignificantEvents().size(),
                            "rumorCount", state.getRumors().size()));
        }
        saveWorld(worldId, state);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("worldId", worldId);
        out.put("currentWeek", state.getWeek());
        out.put("weeksAdvanced", weeks);
        if (lastResult != null) {
            out.put("lastSimulatedWeek", lastResult.getWeek());
            out.put("eventCount", lastResult.getMajorEvents().size() + lastResult.getNewIncidents().size());
            out.put("significantEventCount", lastResult.getSignificantEvents().size());
            out.put("worldSensitivity", lastResult.getWorldSensitivity());
            out.put("terminalForecasts", lastResult.getTerminalForecasts());
        }
        return out;
    }

    private Map<String, Object> addEntity(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldSimState state = loadWorld(worldId);
        WorldEntityRequest req = MAPPER.treeToValue(params.has("entity") ? params.get("entity") : params,
                WorldEntityRequest.class);
        String entityId = manualEditor.addEntity(state, req);
        saveWorld(worldId, state);
        appendDeltaEvent(worldId, state.getWeek(), "ENTITY_ADDED", "authoring",
                "Added " + req.getKind() + " '" + req.getName() + "' (" + entityId + ")",
                Map.of("entityId", entityId, "kind", String.valueOf(req.getKind())));
        return Map.of("worldId", worldId, "entityId", entityId);
    }

    private Map<String, Object> updateEntity(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        String entityId = requiredText(params, "entityId");
        WorldSimState state = loadWorld(worldId);
        WorldEntityRequest req = MAPPER.treeToValue(params.has("entity") ? params.get("entity") : params,
                WorldEntityRequest.class);
        manualEditor.updateEntity(state, entityId, req);
        saveWorld(worldId, state);
        appendDeltaEvent(worldId, state.getWeek(), "ENTITY_UPDATED", "authoring",
                "Updated entity " + entityId, Map.of("entityId", entityId));
        return Map.of("worldId", worldId, "entityId", entityId);
    }

    private Map<String, Object> removeEntity(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        String entityId = requiredText(params, "entityId");
        WorldSimState state = loadWorld(worldId);
        manualEditor.removeEntity(state, entityId);
        saveWorld(worldId, state);
        appendDeltaEvent(worldId, state.getWeek(), "ENTITY_REMOVED", "authoring",
                "Removed entity " + entityId, Map.of("entityId", entityId));
        return Map.of("worldId", worldId, "entityId", entityId, "removed", true);
    }

    private LoreIntakePreview previewLore(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldSimState state = loadWorld(worldId);
        LoreIntakeRequest req = LoreIntakeRequest.builder()
                .text(requiredText(params, "text"))
                .build();
        return loreIntakePolicy.preview(state, req);
    }

    private Map<String, Object> worldHealth(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        Map<String, Object> report = worldBuildingGraphService.analyzeWorldHealth(loadWorld(worldId));
        report.put("worldId", worldId);
        return report;
    }

    private Map<String, Object> discoverRelations(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        int limit = intOr(params, "limit", 15);
        Map<String, Object> res = worldBuildingGraphService.discoverMissingRelations(loadWorld(worldId), limit);
        res.put("worldId", worldId);
        return res;
    }

    private Map<String, Object> checkEntityAdmission(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        Map<String, Object> res = worldBuildingGraphService.checkEntityAdmission(
                loadWorld(worldId),
                requiredText(params, "candidateName"),
                textOr(params, "entityKind", "agent"),
                stringList(params, "aliases"),
                textOr(params, "description", null));
        res.put("worldId", worldId);
        return res;
    }

    private Map<String, Object> previewEntityImpact(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        Map<String, Object> res = worldBuildingGraphService.previewEntityImpact(
                loadWorld(worldId), requiredText(params, "entityId"));
        res.put("worldId", worldId);
        return res;
    }

    private Map<String, Object> queryLiveGraph(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldLiveGraphQueryService.LiveQueryRequest req = new WorldLiveGraphQueryService.LiveQueryRequest(
                textOr(params, "intent", "OVERVIEW"),
                textOr(params, "entityId", null),
                textOr(params, "targetId", null),
                textOr(params, "relationType", null),
                textOr(params, "queryText", null),
                textOr(params, "direction", "BOTH"),
                nullableInt(params, "maxDepth"),
                nullableInt(params, "topK"),
                textOr(params, "observerEntityId", null),
                nullableInt(params, "epistemicRadius"),
                textOr(params, "targetMetricLabel", null),
                textOr(params, "controlMetricLabel", null),
                nullableDouble(params, "targetValue"),
                nullableDouble(params, "minControl"),
                nullableDouble(params, "maxControl"),
                doubleMap(params, "interventions"));
        Map<String, Object> res = liveGraphQueryService.query(loadWorld(worldId), req);
        res.put("worldId", worldId);
        return res;
    }

    private Map<String, Object> processBotObservation(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldSimState state = loadWorld(worldId);
        WorldBotStateHookService.BotObservationRequest req = new WorldBotStateHookService.BotObservationRequest(
                requiredText(params, "botId"),
                textOr(params, "observerEntityId", null),
                textOr(params, "subjectName", null),
                textOr(params, "subjectKind", "agent"),
                stringList(params, "subjectAliases"),
                textOr(params, "targetId", null),
                textOr(params, "relationType", null),
                textOr(params, "claimSummary", null),
                nullableDouble(params, "truthScore"),
                nullableDouble(params, "sourceReliability"),
                nullableDouble(params, "severity"),
                textOr(params, "eventType", null),
                boolOr(params, "commitToState", false));
        Map<String, Object> res = botStateHookService.processObservation(state, req);
        res.put("worldId", worldId);
        if (Boolean.TRUE.equals(res.get("committed"))) {
            saveWorld(worldId, state);
            appendDeltaEvent(worldId, state.getWeek(), "BOT_OBSERVATION", req.botId(),
                    "[" + req.botId() + "] " + (req.claimSummary() != null ? req.claimSummary() : "observation"),
                    Map.of("botId", req.botId(),
                            "resolvedSubjectId", String.valueOf(res.get("resolvedSubjectId")),
                            "rumorId", String.valueOf(res.get("rumorId"))));
        }
        return res;
    }

    private Map<String, Object> evaluateBotAction(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        WorldBotStateHookService.BotActionEvaluationRequest req =
                new WorldBotStateHookService.BotActionEvaluationRequest(
                        textOr(params, "botId", "mobile-bot"),
                        textOr(params, "actorEntityId", null),
                        textOr(params, "targetEntityId", null),
                        textOr(params, "actionGene", null),
                        textOr(params, "actionLabel", null),
                        nullableDouble(params, "basePlausibility"),
                        nullableDouble(params, "estimatedRisk"),
                        nullableDouble(params, "riskTolerance"),
                        textOr(params, "scenarioMetricLabel", null),
                        doubleMap(params, "scenarioInterventions"));
        Map<String, Object> res = botStateHookService.evaluateBotAction(loadWorld(worldId), req);
        res.put("worldId", worldId);
        return res;
    }

    private Map<String, Object> readBotDelta(JsonNode params) throws IOException {
        String worldId = requiredWorldId(params);
        long sinceId = params.has("sinceId") && params.get("sinceId").isNumber()
                ? params.get("sinceId").asLong() : 0L;
        int limit = Math.max(1, Math.min(200, intOr(params, "limit", 50)));
        String observerId = textOr(params, "observerEntityId", null);
        int radius = intOr(params, "epistemicRadius", 2);

        boolean scoped = observerId != null && !observerId.isBlank();
        Set<String> visible = scoped
                ? botStateHookService.visibleEntityIdsForObserver(loadWorld(worldId), observerId, radius)
                : Set.of();

        Path logPath = worldEventsPath(worldId);
        List<Map<String, Object>> entries = new ArrayList<>();
        long latestId = sinceId;
        if (Files.isRegularFile(logPath)) {
            for (String line : Files.readAllLines(logPath, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                @SuppressWarnings("unchecked")
                Map<String, Object> row = MAPPER.readValue(line, Map.class);
                long id = ((Number) row.getOrDefault("id", 0L)).longValue();
                if (id <= sinceId) continue;
                if (id > latestId) latestId = id;
                if (scoped && !matchesScope(row, visible)) continue;
                entries.add(row);
                if (entries.size() >= limit) break;
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schemaVersion", "elthoria.world-bot-delta.v1");
        out.put("worldId", worldId);
        out.put("sinceId", sinceId);
        out.put("latestId", latestId);
        out.put("epistemicScoped", scoped);
        out.put("entryCount", entries.size());
        out.put("entries", entries);
        return out;
    }

    private Map<String, Object> recommendCombatAction(JsonNode params) {
        List<CombatTacticalDecisionService.TacticalCandidate> candidates = new ArrayList<>();
        if (params.has("candidates") && params.get("candidates").isArray()) {
            for (JsonNode item : params.get("candidates")) {
                candidates.add(new CombatTacticalDecisionService.TacticalCandidate(
                        textOr(item, "id", "cand-" + candidates.size()),
                        textOr(item, "label", "Action"),
                        doubleOr(item, "expectedDamage", 0.5),
                        doubleOr(item, "controlValue", 0.2),
                        doubleOr(item, "allyProtection", 0.1),
                        doubleOr(item, "targetThreat", 0.5),
                        doubleOr(item, "exposureRisk", 0.3),
                        doubleOr(item, "resourceCost", 0.2),
                        doubleOr(item, "successProbability", 0.65),
                        doubleOr(item, "evidenceConfidence", 0.8)));
            }
        }
        CombatTacticalDecisionService.TacticalContext ctx = CombatTacticalDecisionService.TacticalContext.neutral();
        if (params.has("context") && params.get("context").isObject()) {
            JsonNode c = params.get("context");
            ctx = new CombatTacticalDecisionService.TacticalContext(
                    doubleOr(c, "aggression", 0.5),
                    doubleOr(c, "protectiveness", 0.5),
                    doubleOr(c, "riskTolerance", 0.5),
                    doubleOr(c, "resourceAbundance", 0.5));
        }
        CombatTacticalDecisionService.Recommendation rec = combatDecisionService.recommend(candidates, ctx);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("selectedId", rec.candidate().id());
        out.put("selectedLabel", rec.candidate().label());
        out.put("score", rec.score());
        out.put("converged", rec.converged());
        out.put("rationale", rec.rationale());
        return out;
    }

    private void exportKgraphArchive(String worldId, WorldSimState state, int week) {
        try {
            UnifiedGraph graph = graphReasoningSystem.buildUnifiedGraph(state)
                    .meta("worldId", worldId)
                    .meta("week", week);
            Path archive = worldsDir.resolve(worldId + "-week-" + week + ".kgraph");
            try (OutputStream os = Files.newOutputStream(archive)) {
                graph.save(os);
            }
        } catch (Exception ignored) {
            // Best-effort offline archive export on mobile
        }
    }

    private synchronized void appendDeltaEvent(String worldId, int week, String type, String source,
                                               String summary, Map<String, Object> details) throws IOException {
        AtomicLong seq = eventSequences.computeIfAbsent(worldId, this::initEventSequence);
        long id = seq.incrementAndGet();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("week", week);
        row.put("type", type);
        row.put("source", source);
        row.put("summary", summary);
        row.put("details", details == null ? Map.of() : details);
        row.put("createdAt", Instant.now().toString());
        String line = MAPPER.writeValueAsString(row) + "\n";
        Files.writeString(worldEventsPath(worldId), line, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private AtomicLong initEventSequence(String worldId) {
        Path path = worldEventsPath(worldId);
        long max = 0L;
        if (Files.isRegularFile(path)) {
            try {
                for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                    if (line.isBlank()) continue;
                    JsonNode node = MAPPER.readTree(line);
                    max = Math.max(max, node.path("id").asLong(0L));
                }
            } catch (Exception ignored) {
            }
        }
        return new AtomicLong(max);
    }

    private static boolean matchesScope(Map<String, Object> row, Set<String> visibleIds) {
        if ("WEEK_ADVANCED".equals(row.get("type")) || "WORLD_CREATED".equals(row.get("type"))) {
            return true;
        }
        String text = (String.valueOf(row.get("summary")) + " " + String.valueOf(row.get("details")))
                .toLowerCase(Locale.ROOT);
        for (String id : visibleIds) {
            if (text.contains(id.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private WorldSimState loadWorld(String worldId) throws IOException {
        WorldSimState cached = loadedWorlds.get(worldId);
        if (cached != null) {
            return cached;
        }
        Path file = worldJsonPath(worldId);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("World not found: " + worldId);
        }
        WorldSimState loaded = MAPPER.readValue(Files.readString(file, StandardCharsets.UTF_8), WorldSimState.class);
        loadedWorlds.put(worldId, loaded);
        return loaded;
    }

    private void saveWorld(String worldId, WorldSimState state) throws IOException {
        loadedWorlds.put(worldId, state);
        Path target = worldJsonPath(worldId);
        Path tmp = worldsDir.resolve(worldId + ".json.tmp");
        Files.writeString(tmp, MAPPER.writeValueAsString(state), StandardCharsets.UTF_8);
        Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private List<String> listWorldIds() throws IOException {
        if (!Files.isDirectory(worldsDir)) {
            return List.of();
        }
        try (var stream = Files.list(worldsDir)) {
            return stream
                    .filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"))
                    .map(p -> {
                        String name = p.getFileName().toString();
                        return name.substring(0, name.length() - ".json".length());
                    })
                    .sorted(Comparator.naturalOrder())
                    .toList();
        }
    }

    private Path worldJsonPath(String worldId) {
        return worldsDir.resolve(sanitizeWorldId(worldId) + ".json");
    }

    private Path worldEventsPath(String worldId) {
        return worldsDir.resolve(sanitizeWorldId(worldId) + ".events.jsonl");
    }

    private static String requiredWorldId(JsonNode params) {
        return sanitizeWorldId(requiredText(params, "worldId"));
    }

    private static String sanitizeWorldId(String raw) {
        String cleaned = raw == null ? "" : raw.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isEmpty() || cleaned.equals(".") || cleaned.equals("..")) {
            throw new IllegalArgumentException("Invalid worldId: " + raw);
        }
        return cleaned;
    }

    private static String requiredText(JsonNode node, String field) {
        String val = textOr(node, field, null);
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return val;
    }

    private static String textOr(JsonNode node, String field, String fallback) {
        if (node == null || !node.has(field) || node.get(field).isNull()) return fallback;
        String value = node.get(field).asText();
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static int intOr(JsonNode node, String field, int fallback) {
        return (node != null && node.has(field) && node.get(field).isNumber())
                ? node.get(field).asInt() : fallback;
    }

    private static Integer nullableInt(JsonNode node, String field) {
        return (node != null && node.has(field) && node.get(field).isNumber())
                ? node.get(field).asInt() : null;
    }

    private static double doubleOr(JsonNode node, String field, double fallback) {
        return (node != null && node.has(field) && node.get(field).isNumber())
                ? node.get(field).asDouble() : fallback;
    }

    private static Double nullableDouble(JsonNode node, String field) {
        return (node != null && node.has(field) && node.get(field).isNumber())
                ? node.get(field).asDouble() : null;
    }

    private static boolean boolOr(JsonNode node, String field, boolean fallback) {
        return (node != null && node.has(field) && node.get(field).isBoolean())
                ? node.get(field).asBoolean() : fallback;
    }

    private static List<String> stringList(JsonNode node, String field) {
        if (node == null || !node.has(field) || !node.get(field).isArray()) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonNode item : node.get(field)) {
            if (!item.isNull()) out.add(item.asText());
        }
        return out;
    }

    private static Map<String, Double> doubleMap(JsonNode node, String field) {
        if (node == null || !node.has(field) || !node.get(field).isObject()) return Map.of();
        Map<String, Double> out = new LinkedHashMap<>();
        node.get(field).fields().forEachRemaining(entry -> {
            if (entry.getValue().isNumber()) {
                out.put(entry.getKey(), entry.getValue().asDouble());
            }
        });
        return out;
    }

    private static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return mapper;
    }

    @Override
    public void close() {
        loadedWorlds.clear();
        eventSequences.clear();
    }
}
