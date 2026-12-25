package ai.elthoria.worldsim;

import ai.elthoria.worldsim.engine.reasoning.WorldBotStateHookService;
import ai.elthoria.worldsim.engine.reasoning.WorldBuildingGraphService;
import ai.elthoria.worldsim.engine.reasoning.WorldLiveGraphQueryService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Application-layer coordinator exposing live graph queries, world-building graph diagnostics,
 * and external bot world-state hooks (observation admission/conflict fusion, epistemic action
 * evaluation, and cursor-based delta streams) for REST controllers and MCP tools.
 */
@Service
public class WorldSimGraphAndBotFacadeService {

    @Autowired
    private WorldSimulationService simulationService;

    @Autowired
    private WorldSimEventLogService eventLogService;

    @Autowired
    private WorldLiveGraphQueryService liveGraphQueryService;

    @Autowired
    private WorldBuildingGraphService worldBuildingGraphService;

    @Autowired
    private WorldBotStateHookService botStateHookService;

    @Transactional(readOnly = true)
    public Map<String, Object> queryLiveGraph(Long simulationId,
                                              WorldLiveGraphQueryService.LiveQueryRequest request) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = liveGraphQueryService.query(state, request);
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> analyzeWorldHealth(Long simulationId) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = worldBuildingGraphService.analyzeWorldHealth(state);
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> discoverMissingRelations(Long simulationId, int limit) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = worldBuildingGraphService.discoverMissingRelations(state, limit);
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> checkEntityAdmission(Long simulationId,
                                                    String candidateName,
                                                    String entityKind,
                                                    List<String> aliases,
                                                    String description) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = worldBuildingGraphService.checkEntityAdmission(
                state, candidateName, entityKind, aliases, description);
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> previewEntityImpact(Long simulationId, String entityId) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = worldBuildingGraphService.previewEntityImpact(state, entityId);
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional
    public Map<String, Object> processBotObservation(
            Long simulationId,
            WorldBotStateHookService.BotObservationRequest request) {
        WorldSimulation simulation = simulationService.simulation(simulationId);
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = botStateHookService.processObservation(state, request);
        result.put("simulationId", simulationId);
        if (Boolean.TRUE.equals(result.get("committed"))) {
            simulationService.saveState(simulationId, state);
            String summary = "[" + request.botId() + "] "
                    + (request.claimSummary() != null && !request.claimSummary().isBlank()
                            ? request.claimSummary().trim()
                            : "Bot world observation on " + result.get("resolvedSubjectId"));
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("botId", request.botId());
            details.put("resolvedSubjectId", result.get("resolvedSubjectId"));
            details.put("rumorId", result.get("rumorId"));
            details.put("queuedEventId", result.get("queuedEventId"));
            details.put("beliefFusion", result.get("beliefFusion"));
            eventLogService.recordChange(simulation, "BOT_OBSERVATION", summary, details);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> evaluateBotAction(
            Long simulationId,
            WorldBotStateHookService.BotActionEvaluationRequest request) {
        WorldSimState state = simulationService.getState(simulationId);
        Map<String, Object> result = botStateHookService.evaluateBotAction(state, request);
        result.put("simulationId", simulationId);
        return result;
    }

    /**
     * Cursor-based delta feed for external bots tracking world-state updates.
     * When {@code observerEntityId} is provided, entries are filtered to events intersecting
     * the observer's epistemic neighborhood (or global world ticks).
     */
    @Transactional(readOnly = true)
    public Map<String, Object> readBotDelta(Long simulationId,
                                            Long sinceId,
                                            Integer limit,
                                            String observerEntityId,
                                            Integer epistemicRadius) {
        WorldSimulation simulation = simulationService.simulation(simulationId);
        int boundedLimit = limit == null ? 50 : Math.max(1, Math.min(200, limit));
        List<WorldSimEventLogRecord> raw = (sinceId != null && sinceId > 0)
                ? eventLogService.since(simulationId, sinceId, boundedLimit)
                : eventLogService.recent(simulationId, boundedLimit);

        boolean scoped = observerEntityId != null && !observerEntityId.isBlank();
        Set<String> visibleTokens = Set.of();
        if (scoped) {
            WorldSimState state = simulationService.getState(simulationId);
            int radius = epistemicRadius == null ? 2 : Math.max(1, Math.min(4, epistemicRadius));
            visibleTokens = botStateHookService.visibleEntityIdsForObserver(
                    state, observerEntityId.trim(), radius);
        }

        List<Map<String, Object>> entries = new ArrayList<>();
        Long latestId = sinceId;
        for (WorldSimEventLogRecord rec : raw) {
            if (rec.id() != null && (latestId == null || rec.id() > latestId)) {
                latestId = rec.id();
            }
            if (scoped && !matchesObserverScope(rec, visibleTokens)) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", rec.id());
            row.put("week", rec.week());
            row.put("type", rec.type());
            row.put("source", rec.source());
            row.put("severity", rec.severity());
            row.put("summary", rec.summary());
            row.put("applied", rec.applied());
            row.put("detailsJson", rec.detailsJson());
            row.put("createdAt", rec.createdAt());
            entries.add(row);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-bot-delta.v1");
        response.put("simulationId", simulationId);
        response.put("currentWeek", simulation.getCurrentWeek());
        response.put("sinceId", sinceId);
        response.put("latestId", latestId);
        response.put("epistemicScoped", scoped);
        if (scoped) {
            response.put("observerEntityId", observerEntityId.trim());
            response.put("visibleEntityCount", visibleTokens.size());
        }
        response.put("entryCount", entries.size());
        response.put("entries", entries);
        return response;
    }

    private static boolean matchesObserverScope(WorldSimEventLogRecord rec, Set<String> visibleIds) {
        if (WorldSimEventLogService.TYPE_WEEK_ADVANCED.equals(rec.type())) {
            return true;
        }
        String haystack = ((rec.summary() == null ? "" : rec.summary())
                + " " + (rec.detailsJson() == null ? "" : rec.detailsJson())
                + " " + (rec.locationRef() == null ? "" : rec.locationRef()))
                .toLowerCase(Locale.ROOT);
        for (String id : visibleIds) {
            if (haystack.contains(id.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
