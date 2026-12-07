package ai.elthoria.worldsim;

import ai.elthoria.worldsim.persistence.WorldSimArtifactRecord;
import ai.elthoria.worldsim.persistence.WorldSimArtifactStore;
import ai.elthoria.worldsim.dto.WorldSimArtifactDTO;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimSolver;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Persists world-sim game artifacts that need to outlive an in-memory engine tick. */
@Slf4j
@Service
public class WorldSimArtifactService {

    public static final String KIND_SIMULATION_STATE = "SIMULATION_STATE";
    public static final String KIND_WEEK_RESULT = "WEEK_RESULT";
    public static final String KIND_UNIFIED_GRAPH = "UNIFIED_GRAPH";
    public static final String KIND_NPC_PLANS = "NPC_PLANS";

    private static final String JSON = "application/json";
    private static final String KGRAPH = "application/vnd.kompile.unified-graph";

    @Autowired
    private WorldSimArtifactStore artifactStore;
    @Autowired
    private GraphReasoningSystem graphReasoningSystem;
    @Autowired
    private ObjectMapper objectMapper;

    @Transactional
    public void persistSimulationState(WorldSimulation simulation, WorldSimState state) {
        upsert(simulation, state.getWeek(), KIND_SIMULATION_STATE,
                key(simulation.getId(), "state", state.getWeek()),
                "World simulation state - week " + state.getWeek(),
                JSON, writeJson(state), null);
    }

    @Transactional
    public void persistWeekArtifacts(WorldSimulation simulation, WorldSimState state, WeekResult result) {
        int week = result.getWeek();
        upsert(simulation, week, KIND_WEEK_RESULT,
                key(simulation.getId(), "week-result", week),
                "Week " + week + " result", JSON, writeJson(result), null);

        List<PolicyArbitration> plans = collectPlans(state, week);
        upsert(simulation, week, KIND_NPC_PLANS,
                key(simulation.getId(), "npc-plans", week),
                "NPC plans - week " + week, JSON, writeJson(planPayload(simulation, week, plans)), null);

        persistUnifiedGraph(simulation, state, result, plans);
    }

    @Transactional(readOnly = true)
    public List<WorldSimArtifactDTO> list(Long simulationId, String kind, Integer week) {
        List<WorldSimArtifactRecord> rows;
        if (kind != null && !kind.isBlank() && week != null) {
            rows = artifactStore.findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(simulationId, kind, week);
        } else if (kind != null && !kind.isBlank()) {
            rows = artifactStore.findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(simulationId, kind);
        } else {
            rows = artifactStore.findBySimulationIdOrderByWeekAscCreatedAtAsc(simulationId);
            if (week != null) {
                rows = rows.stream().filter(row -> week.equals(row.week())).toList();
            }
        }
        return rows.stream().map(row -> toDto(row, false)).toList();
    }

    @Transactional(readOnly = true)
    public WorldSimArtifactDTO read(Long simulationId, Long artifactId) {
        return artifactStore.findBySimulationIdAndId(simulationId, artifactId)
                .map(row -> toDto(row, true))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public WorldSimArtifactDTO readPlans(Long simulationId, int week) {
        return artifactStore.findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(
                        simulationId, KIND_NPC_PLANS, week)
                .stream()
                .findFirst()
                .map(row -> toDto(row, true))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public byte[] readGraphArchive(Long simulationId, int week) {
        return artifactStore.findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(
                        simulationId, KIND_UNIFIED_GRAPH, week)
                .stream()
                .findFirst()
                .map(WorldSimArtifactRecord::payloadBytes)
                .orElse(null);
    }

    @Transactional
    public void deleteForSimulation(Long simulationId) {
        artifactStore.deleteBySimulationId(simulationId);
    }

    private void persistUnifiedGraph(WorldSimulation simulation, WorldSimState state,
                                     WeekResult result, List<PolicyArbitration> plans) {
        int storedWeek = state.getWeek();
        int resultWeek = result.getWeek();
        try {
            state.setWeek(resultWeek);
            UnifiedGraph graph = graphReasoningSystem.buildUnifiedGraph(state)
                    .meta("gameId", simulation.getGameId())
                    .meta("simulationId", simulation.getId())
                    .meta("week", resultWeek)
                    .putArtifactText("worldsim.state.json", writeJson(state))
                    .putArtifactText("worldsim.weekResult.json", writeJson(result))
                    .putArtifactText("worldsim.npcPlans.json", writeJson(planPayload(simulation, resultWeek, plans)));
            if (state.getGraphSnapshot() != null) {
                graph.putArtifactText("worldsim.graphSnapshot.json", writeJson(state.getGraphSnapshot()));
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
            graph.save(out);
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("gameId", simulation.getGameId());
            meta.put("simulationId", simulation.getId());
            meta.put("week", resultWeek);
            meta.put("graphId", graph.meta().get("graphId"));
            meta.put("entityCount", graph.entities().size());
            meta.put("relationCount", graph.relations().size());
            meta.put("artifactNames", new ArrayList<>(graph.artifacts().keySet()));
            meta.put("meta", graph.meta());
            upsert(simulation, resultWeek, KIND_UNIFIED_GRAPH,
                    key(simulation.getId(), "unified-graph", resultWeek),
                    "Unified graph - week " + resultWeek, KGRAPH, writeJson(meta), out.toByteArray());
        } catch (IOException | RuntimeException e) {
            log.warn("Could not persist unified graph for simulation {} week {}: {}",
                    simulation.getId(), resultWeek, e.getMessage());
        } finally {
            state.setWeek(storedWeek);
        }
    }

    private List<PolicyArbitration> collectPlans(WorldSimState state, int week) {
        return state.getAgents().values().stream()
                .sorted(Comparator.comparing(SimAgent::getId))
                .map(SimAgent::getLastArbitration)
                .filter(arb -> arb != null && arb.getWeek() == week)
                .toList();
    }

    private Map<String, Object> planPayload(WorldSimulation simulation, int week, List<PolicyArbitration> plans) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("gameId", simulation.getGameId());
        payload.put("simulationId", simulation.getId());
        payload.put("week", week);
        payload.put("planCount", plans.size());
        payload.put("geneticProposalCount", plans.stream()
                .flatMap(plan -> plan.getProposals().stream())
                .filter(proposal -> proposal.getSolver() == SimSolver.GENETIC_PLAN_SEARCH)
                .count());
        payload.put("geneticResultCount", plans.stream()
                .flatMap(plan -> plan.getProposals().stream())
                .filter(proposal -> proposal.getGeneticSearchResult() != null)
                .count());
        payload.put("arbitrations", plans);
        return payload;
    }

    private void upsert(WorldSimulation simulation, Integer week, String kind, String artifactKey,
                        String name, String contentType, String payloadJson, byte[] payloadBytes) {
        WorldSimArtifactRecord existing = artifactStore.findBySimulationIdAndArtifactKey(
                        simulation.getId(), artifactKey)
                .orElse(null);
        WorldSimArtifactRecord artifact = new WorldSimArtifactRecord(
                existing == null ? null : existing.id(),
                simulation.getGameId(),
                simulation.getId(),
                week,
                kind,
                artifactKey,
                name,
                contentType,
                payloadJson,
                payloadBytes,
                existing == null ? null : existing.createdAt(),
                existing == null ? null : existing.updatedAt());
        artifactStore.save(artifact);
    }

    private WorldSimArtifactDTO toDto(WorldSimArtifactRecord artifact, boolean includePayload) {
        byte[] bytes = artifact.payloadBytes();
        return WorldSimArtifactDTO.builder()
                .id(artifact.id())
                .gameId(artifact.gameId())
                .simulationId(artifact.simulationId())
                .week(artifact.week())
                .kind(artifact.kind())
                .artifactKey(artifact.artifactKey())
                .name(artifact.name())
                .contentType(artifact.contentType())
                .hasJsonPayload(artifact.payloadJson() != null && !artifact.payloadJson().isBlank())
                .hasBinaryPayload(bytes != null && bytes.length > 0)
                .binarySize(bytes == null ? 0 : bytes.length)
                .binaryPayloadBase64(includePayload && bytes != null ? Base64.getEncoder().encodeToString(bytes) : null)
                .payload(includePayload ? readPayload(artifact.payloadJson()) : null)
                .createdAt(artifact.createdAt())
                .updatedAt(artifact.updatedAt())
                .build();
    }

    private Object readPayload(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            return node;
        } catch (JsonProcessingException e) {
            return json;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("World-sim artifact serialization failed", e);
        }
    }

    private String key(Long simulationId, String type, int week) {
        return "sim." + simulationId + "." + type + ".w" + week;
    }
}
