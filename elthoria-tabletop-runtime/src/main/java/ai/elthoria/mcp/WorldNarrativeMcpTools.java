package ai.elthoria.mcp;

import ai.elthoria.application.port.WorldNarrativeCandidatePort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidateSet;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.worldsim.WorldNarrativeCandidateService;
import ai.elthoria.worldsim.WorldNarrativePreviewService;
import ai.elthoria.worldsim.WorldNarrativeRealizationService;
import ai.elthoria.worldsim.realization.NarrativeRealizationRequest;
import ai.elthoria.worldsim.realization.NarrativeRealizationSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only MCP surface for deterministic world-story candidates.
 *
 * <p>These tools let a primary or secondary LLM inspect possibilities and obtain a bounded
 * realization envelope. They never advance time, materialize quests, assert memory, or report
 * events. Existing explicitly named mutation tools remain the only commit paths.</p>
 */
@Component
public class WorldNarrativeMcpTools {

    private static final String NO_SIM_MESSAGE =
            "No running world simulation exists for this campaign.";

    @Autowired
    private WorldNarrativeCandidatePort candidatePort;

    @Autowired
    private WorldNarrativeCandidateService candidateService;

    @Autowired
    private WorldNarrativePreviewService previewService;

    @Autowired
    private WorldNarrativeRealizationService realizationService;

    @Autowired
    private WorldSimulationReferencePort simulationReferencePort;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listCandidatesTool(),
                explainCandidateTool(),
                prepareRealizationTool(),
                realizeCandidateTool(),
                previewChoiceTool(),
                chooseCandidateTool(),
                rejectCandidateTool());
    }

    private McpServerFeatures.SyncToolSpecification listCandidatesTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer", "minimum": 1, "maximum": 9007199254740991},
                        "simulation_id": {"type": "integer", "minimum": 1, "maximum": 9007199254740991},
                        "limit": {"type": "integer", "minimum": 1, "maximum": 24}
                    },
                    "required": []
                }
                """;
        Tool tool = new Tool(
                "get_world_story_candidates",
                "Read deterministic, player-safe possible actions, events, quests, and story-thread "
                        + "continuations derived from the live simulation. The result is grounded by the "
                        + "Kompile graph-reasoning layer and includes explicit choices. This tool never mutates state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Long requested = optionalPositiveInteger(args, "limit", 24);
                WorldNarrativeCandidateSet set = candidatePort.candidates(
                        sim.simulationId(), requested == null ? 12 : requested.intValue());
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("candidateSet", set);
                result.put("reasoning", Map.of(
                        "authoritative", true,
                        "engine", "kompile-graph-reasoning",
                        "modes", List.of("graph-rank", "path-locality", "deterministic-source-policy"),
                        "mutation", "none"));
                result.put("nextStep", "Use prepare_world_story_realization for bounded prose, or use an existing explicit action/quest commit tool after player approval.");
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to read world story candidates: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification explainCandidateTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_id": {"type": "string"}
                    },
                    "required": ["candidate_id"]
                }
                """;
        Tool tool = new Tool(
                "explain_world_story_candidate",
                "Explain why one deterministic world-story candidate is available using only its "
                        + "player-safe evidence labels, source kind, scores, and choices. Hidden graph traces "
                        + "and private facts are not returned. This tool never mutates state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String candidateId = McpToolRegistry.getOptionalString(args, "candidate_id");
                if (candidateId == null || candidateId.isBlank()) {
                    return McpToolRegistry.errorResult("candidate_id is required");
                }
                WorldNarrativeCandidateSet set = candidatePort.candidates(sim.simulationId(), 24);
                WorldNarrativeCandidate candidate = set.candidates().stream()
                        .filter(value -> value.id().equals(candidateId))
                        .findFirst().orElse(null);
                if (candidate == null) {
                    return McpToolRegistry.errorResult("Unknown or expired candidate: " + candidateId);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("candidateSetId", set.candidateSetId());
                result.put("basisToken", set.basisToken());
                result.put("candidate", candidate);
                Map<String, Object> explanation = new LinkedHashMap<>();
                explanation.put("summary", "This possibility follows from the visible source and current world pressure.");
                explanation.put("evidence", candidate.evidenceLabels());
                explanation.put("sourceKind", candidate.sourceKind());
                explanation.put("sourceId", candidate.sourceId());
                explanation.put("scores", Map.of(
                        "plausibility", candidate.plausibility(),
                        "urgency", candidate.urgency(),
                        "risk", candidate.risk(),
                        "informationValue", candidate.informationValue()));
                result.put("explanation", explanation);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to explain world story candidate: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification prepareRealizationTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_set_id": {"type": "string"},
                        "candidate_id": {"type": "string"},
                        "audience": {"type": "string", "enum": ["PLAYER", "GM"]}
                    },
                    "required": ["candidate_id"]
                }
                """;
        Tool tool = new Tool(
                "prepare_world_story_realization",
                "Prepare a strict JSON realization envelope for a secondary LLM. The model may rewrite "
                        + "presentation only; it cannot change facts, mechanics, sources, choices, or commit state. "
                        + "This tool returns the canonical request and performs no mutation or model invocation.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String candidateId = McpToolRegistry.getOptionalString(args, "candidate_id");
                if (candidateId == null || candidateId.isBlank()) {
                    return McpToolRegistry.errorResult("candidate_id is required");
                }
                String candidateSetId = McpToolRegistry.getOptionalString(args, "candidate_set_id");
                String audience = McpToolRegistry.getOptionalString(args, "audience");
                NarrativeRealizationRequest request = candidateService.realizationRequest(
                        sim.simulationId(), candidateSetId, candidateId, audience);
                return McpToolRegistry.successResult(Map.of(
                        "request", request,
                        "canonicalJson", NarrativeRealizationSerializer.toCanonicalJson(request),
                        "mutationAuthority", false,
                        "acceptedOutput", "presentation-only strict JSON"), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to prepare narrative realization: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification realizeCandidateTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_set_id": {"type": "string"},
                        "candidate_id": {"type": "string"},
                        "audience": {"type": "string", "enum": ["PLAYER", "GM"]}
                    },
                    "required": ["candidate_id"]
                }
                """;
        Tool tool = new Tool(
                "realize_world_story_candidate",
                "Ask the optional secondary Kompile chat model to turn one authoritative candidate into "
                        + "player-safe presentation text. The result is strict-JSON, validated, and draft-only. "
                        + "If the provider is unavailable, the canonical request is returned instead. This never mutates state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String candidateId = McpToolRegistry.getOptionalString(args, "candidate_id");
                if (candidateId == null || candidateId.isBlank()) {
                    return McpToolRegistry.errorResult("candidate_id is required");
                }
                NarrativeRealizationRequest request = candidateService.realizationRequest(
                        sim.simulationId(),
                        McpToolRegistry.getOptionalString(args, "candidate_set_id"),
                        candidateId,
                        McpToolRegistry.getOptionalString(args, "audience"));
                return McpToolRegistry.successResult(Map.of(
                        "request", request,
                        "result", realizationService.realize(request),
                        "mutationAuthority", false), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to realize world story candidate: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification previewChoiceTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_set_id": {"type": "string"},
                        "basis_token": {"type": "string"},
                        "candidate_id": {"type": "string"},
                        "choice_id": {"type": "string"},
                        "intensity": {"type": "number", "minimum": 0, "maximum": 1},
                        "horizon_weeks": {"type": "integer", "minimum": 1, "maximum": 3}
                    },
                    "required": ["candidate_set_id", "basis_token", "candidate_id", "choice_id"]
                }
                """;
        Tool tool = new Tool(
                "preview_world_story_choice",
                "Run one candidate action through an isolated clone of the living simulation for up to "
                        + "three weeks. This uses the real deterministic engine, returns player-safe week reports, "
                        + "and never writes live state.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                String candidateSetId = McpToolRegistry.getOptionalString(args, "candidate_set_id");
                String basisToken = McpToolRegistry.getOptionalString(args, "basis_token");
                String candidateId = McpToolRegistry.getOptionalString(args, "candidate_id");
                String choiceId = McpToolRegistry.getOptionalString(args, "choice_id");
                Integer horizon = McpToolRegistry.getOptionalInt(args, "horizon_weeks");
                Double intensity = optionalDouble(args, "intensity");
                return McpToolRegistry.successResult(previewService.preview(
                        sim.simulationId(), candidateSetId, basisToken, candidateId, choiceId,
                        intensity == null ? 0.5 : intensity,
                        horizon == null ? 1 : horizon), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to preview world story choice: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification chooseCandidateTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_set_id": {"type": "string"},
                        "basis_token": {"type": "string"},
                        "candidate_id": {"type": "string"},
                        "choice_id": {"type": "string"},
                        "intensity": {"type": "number", "minimum": 0, "maximum": 1}
                    },
                    "required": ["candidate_set_id", "basis_token", "candidate_id", "choice_id"]
                }
                """;
        Tool tool = new Tool(
                "choose_world_story_candidate",
                "Commit an explicitly selected, still-current story candidate. The server re-resolves the "
                        + "candidate and basis token; action choices route through the existing advance command, "
                        + "and quest acceptance routes through authoritative hook materialization. Caller prose and "
                        + "mechanics are ignored.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                Double intensity = optionalDouble(args, "intensity");
                return McpToolRegistry.successResult(candidateService.choose(
                        sim.simulationId(),
                        McpToolRegistry.getOptionalString(args, "candidate_set_id"),
                        McpToolRegistry.getOptionalString(args, "basis_token"),
                        McpToolRegistry.getOptionalString(args, "candidate_id"),
                        McpToolRegistry.getOptionalString(args, "choice_id"),
                        intensity == null ? 0.5 : intensity), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to commit world story choice: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification rejectCandidateTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {"type": "integer"},
                        "simulation_id": {"type": "integer"},
                        "candidate_set_id": {"type": "string"},
                        "basis_token": {"type": "string"},
                        "candidate_id": {"type": "string"}
                    },
                    "required": ["candidate_set_id", "basis_token", "candidate_id"]
                }
                """;
        Tool tool = new Tool(
                "reject_world_story_candidate",
                "Record that the player declines a current possibility. This does not retract graph facts, "
                        + "invalidate rumors, or train the reasoning layer negatively; it only records a bounded "
                        + "player disposition and removes the candidate from the current set.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference sim = resolveSim(args);
                if (sim == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }
                return McpToolRegistry.successResult(candidateService.reject(
                        sim.simulationId(),
                        McpToolRegistry.getOptionalString(args, "candidate_set_id"),
                        McpToolRegistry.getOptionalString(args, "basis_token"),
                        McpToolRegistry.getOptionalString(args, "candidate_id")), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult("Failed to reject world story candidate: " + e.getMessage());
            }
        });
    }

    private static Double optionalDouble(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Double.parseDouble(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    /** Reject malformed explicit scope rather than silently truncating or falling back to a session. */
    private static Long optionalPositiveInteger(Map<String, Object> args, String key, long maximum) {
        if (args == null || !args.containsKey(key)) {
            return null;
        }
        Object value = args.get(key);
        if (value instanceof Number number) {
            try {
                long integer = new BigDecimal(number.toString()).longValueExact();
                if (integer > 0 && integer <= maximum) {
                    return integer;
                }
            } catch (NumberFormatException | ArithmeticException invalid) {
                // Fractions, non-finite numbers, and overflow are not valid scope/limit values.
            }
        }
        throw new IllegalArgumentException(key + " must be an integer from 1 to " + maximum);
    }

    private WorldSimulationReference resolveSim(Map<String, Object> args) {
        Long simulationId = optionalPositiveInteger(args, "simulation_id", 9_007_199_254_740_991L);
        Long campaignId = optionalPositiveInteger(args, "campaign_id", 9_007_199_254_740_991L);
        if (simulationId != null) {
            WorldSimulationReference simulation;
            try {
                simulation = simulationReferencePort.simulation(simulationId);
            } catch (IllegalArgumentException missing) {
                return null;
            }
            // Scope consistency only; not authenticated player authorization.
            return simulation != null && (campaignId == null || campaignId.equals(simulation.gameId()))
                    ? simulation : null;
        }
        if (campaignId == null) {
            ActiveSessionContext.SessionState state = activeSessionContext.get();
            campaignId = state == null ? null : state.getCampaignId();
        }
        return campaignId == null ? null : simulationReferencePort.activeForGame(campaignId);
    }
}
