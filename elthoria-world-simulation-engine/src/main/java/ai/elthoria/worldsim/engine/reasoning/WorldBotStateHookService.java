package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.policy.ActorKnowledgeGate;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.argument.ArgKind;
import ai.kompile.graph.reasoning.argument.Qbaf;
import ai.kompile.graph.reasoning.argument.QeSemantics;
import ai.kompile.graph.reasoning.confidence.Opinion;
import ai.kompile.graph.reasoning.confidence.ds.HighConflictFusion;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.quantitative.QuantitativeQuery;
import ai.kompile.graph.reasoning.subgraph.SubgraphView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Deterministic bot &amp; external-world hook service for tracking world state and guiding
 * bot decisions through Kompile's graph-reasoning stack:
 * <ul>
 *   <li><b>Observation admission &amp; conflict fusion:</b> resolves incoming bot claims/entities
 *       through {@link WorldBuildingGraphService#checkEntityAdmission} and fuses multi-source
 *       beliefs with Dempster-Shafer {@link HighConflictFusion} (PCR5 under high conflict),
 *       surfacing contradictions rather than silently overwriting world state.</li>
 *   <li><b>Epistemic action evaluation:</b> gates candidate bot actions through
 *       {@link ActorKnowledgeGate} (non-omniscient target-scoped knowledge + {@code WHY_NOT}
 *       missing facets), scores them with a nested {@link Qbaf} under {@link QeSemantics},
 *       and optionally runs counterfactual {@code SCENARIO}/{@code SOLVE_TARGET} checks.</li>
 *   <li><b>Epistemic delta scoping:</b> computes the observable entity neighborhood of a bot
 *       using {@link BeliefWorldService#materializeEpistemicSubgraph}.</li>
 * </ul>
 */
@Component
public class WorldBotStateHookService {

    private static final double HIGH_CONFLICT_THRESHOLD = 0.5;

    private final WorldBuildingGraphService worldBuildingGraphService;
    private final BeliefWorldService beliefWorldService;
    private final WorldQuantitativeScenarioService quantitativeScenarioService;

    @Autowired
    public WorldBotStateHookService(
            WorldBuildingGraphService worldBuildingGraphService,
            BeliefWorldService beliefWorldService,
            WorldQuantitativeScenarioService quantitativeScenarioService) {
        this.worldBuildingGraphService = worldBuildingGraphService;
        this.beliefWorldService = beliefWorldService;
        this.quantitativeScenarioService = quantitativeScenarioService;
    }

    public WorldBotStateHookService() {
        this(new WorldBuildingGraphService(), new BeliefWorldService(), new WorldQuantitativeScenarioService());
    }

    public record BotObservationRequest(
            String botId,
            String observerEntityId,
            String subjectName,
            String subjectKind,
            List<String> subjectAliases,
            String targetId,
            String relationType,
            String claimSummary,
            Double truthScore,
            Double sourceReliability,
            Double severity,
            String eventType,
            boolean commitToState) {
    }

    public record BotActionEvaluationRequest(
            String botId,
            String actorEntityId,
            String targetEntityId,
            String actionGene,
            String actionLabel,
            Double basePlausibility,
            Double estimatedRisk,
            Double riskTolerance,
            String scenarioMetricLabel,
            Map<String, Double> scenarioInterventions) {
    }

    /**
     * Process an incoming observation from an external bot:
     * 1) Resolve/admit the subject entity against the live world graph.
     * 2) Fuse the bot's belief with any matching existing rumor/claim using Dempster-Shafer
     *    {@link HighConflictFusion} (PCR5 when pairwise conflict K >= 0.5).
     * 3) Optionally commit a deterministic rumor/event/inbound-world-event into {@link WorldSimState}.
     */
    public Map<String, Object> processObservation(WorldSimState state, BotObservationRequest req) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        if (req == null || req.botId() == null || req.botId().isBlank()) {
            throw new IllegalArgumentException("botId is required");
        }
        String botId = req.botId().trim();
        double reliability = req.sourceReliability() == null ? 0.75 : clamp01(req.sourceReliability());
        double truth = req.truthScore() == null ? 0.70 : clamp01(req.truthScore());
        double severity = req.severity() == null ? 0.50 : clamp01(req.severity());

        // 1. Entity admission & resolution if subjectName supplied
        Map<String, Object> admission = null;
        String resolvedSubjectId = null;
        if (req.subjectName() != null && !req.subjectName().isBlank()) {
            admission = worldBuildingGraphService.checkEntityAdmission(
                    state, req.subjectName(), req.subjectKind(), req.subjectAliases(), req.claimSummary());
            Object matched = admission.get("matchedEntityId");
            if (matched != null) {
                resolvedSubjectId = String.valueOf(matched);
            }
        }
        if (resolvedSubjectId == null && req.targetId() != null && !req.targetId().isBlank()) {
            resolvedSubjectId = req.targetId().trim();
        }

        // 2. Build incoming Subjective Logic Opinion (uncertainty scales inversely with sourceReliability)
        double incomingUncertainty = clamp01(1.0 - reliability * 0.85);
        double remainingMass = clamp01(1.0 - incomingUncertainty);
        Opinion incomingOpinion = new Opinion(
                clamp01(truth * remainingMass),
                clamp01((1.0 - truth) * remainingMass),
                incomingUncertainty,
                0.5);

        // Find any existing matching rumor for this subject/claim so we can run HighConflictFusion
        List<Opinion> opinionsToFuse = new ArrayList<>();
        Rumor matchedRumor = findMatchingRumor(state, resolvedSubjectId, req.claimSummary());
        if (matchedRumor != null) {
            double existingTruth = clamp01(matchedRumor.getTruthValue());
            double existingUnc = 0.20;
            double existingRem = 1.0 - existingUnc;
            opinionsToFuse.add(new Opinion(
                    clamp01(existingTruth * existingRem),
                    clamp01((1.0 - existingTruth) * existingRem),
                    existingUnc,
                    0.5));
        }
        opinionsToFuse.add(incomingOpinion);

        HighConflictFusion.Result fusion = HighConflictFusion.fuse(
                opinionsToFuse, HIGH_CONFLICT_THRESHOLD, Opinion.FusionMode.CUMULATIVE);
        Opinion fused = fusion.fused();

        // 3. Optional deterministic commit to live WorldSimState
        boolean committed = false;
        String rumorId = null;
        String queuedEventId = null;
        if (req.commitToState()) {
            if (req.claimSummary() != null && !req.claimSummary().isBlank()) {
                if (matchedRumor != null) {
                    matchedRumor.setTruthValue(clamp01(fused.expectation()));
                    rumorId = matchedRumor.getId();
                } else {
                    String slug = slug(botId + "_" + (resolvedSubjectId != null ? resolvedSubjectId : "world")
                            + "_" + state.getWeek() + "_" + state.getRumors().size());
                    rumorId = "rumor.bot." + slug;
                    Rumor created = Rumor.builder()
                            .id(rumorId)
                            .subject(resolvedSubjectId != null ? resolvedSubjectId : botId)
                            .target(req.targetId())
                            .summary("[" + botId + "] " + req.claimSummary().trim())
                            .truthValue(clamp01(fused.expectation()))
                            .virality(clamp01(0.25 + severity * 0.35))
                            .evidenceQuality(clamp01(reliability))
                            .build();
                    state.getRumors().put(rumorId, created);
                }
            }

            if (req.eventType() != null && !req.eventType().isBlank()) {
                InboundWorldEvent.Type parsedType = parseEventType(req.eventType());
                queuedEventId = "bot-evt-" + state.getWeek() + "-" + (state.getPendingWorldEvents().size() + 1);
                InboundWorldEvent inbound = InboundWorldEvent.builder()
                        .id(queuedEventId)
                        .type(parsedType)
                        .source(InboundWorldEvent.Source.API)
                        .factionRef(resolvedSubjectId)
                        .locationRef(req.subjectName())
                        .description("[" + botId + "] "
                                + (req.claimSummary() != null ? req.claimSummary().trim() : parsedType.name()))
                        .severity(severity)
                        .submittedWeek(state.getWeek())
                        .build();
                state.getPendingWorldEvents().add(inbound);
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("botId", botId);
            payload.put("subjectId", resolvedSubjectId != null ? resolvedSubjectId : "");
            payload.put("relationType", req.relationType() != null ? req.relationType() : "");
            payload.put("fusedExpectation", round4(fused.expectation()));
            payload.put("conflictK", round4(fusion.maxPairwiseK()));
            payload.put("pcr5Applied", fusion.pcr5Applied());
            if (rumorId != null) {
                payload.put("rumorId", rumorId);
            }
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.WORLD_EVENT_INGESTED)
                    .severity(severity)
                    .visibility(clamp01(0.4 + reliability * 0.4))
                    .payload(payload)
                    .build());
            committed = true;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("schemaVersion", "elthoria.bot-observation-result.v1");
        result.put("botId", botId);
        result.put("week", state.getWeek());
        result.put("resolvedSubjectId", resolvedSubjectId);
        result.put("admission", admission);
        result.put("matchedExistingRumorId", matchedRumor != null ? matchedRumor.getId() : null);
        Map<String, Object> fusionMap = new LinkedHashMap<>();
        fusionMap.put("fusedBelief", round4(fused.belief()));
        fusionMap.put("fusedDisbelief", round4(fused.disbelief()));
        fusionMap.put("fusedUncertainty", round4(fused.uncertainty()));
        fusionMap.put("fusedExpectation", round4(fused.expectation()));
        fusionMap.put("maxPairwiseConflictK", round4(fusion.maxPairwiseK()));
        fusionMap.put("pcr5Applied", fusion.pcr5Applied());
        fusionMap.put("emptyMass", round4(fusion.emptyMass()));
        fusionMap.put("contested", fusion.maxPairwiseK() >= HIGH_CONFLICT_THRESHOLD);
        result.put("beliefFusion", fusionMap);
        result.put("committed", committed);
        result.put("rumorId", rumorId);
        result.put("queuedEventId", queuedEventId);
        return result;
    }

    /**
     * Evaluate a candidate bot action against the live world graph without mutating state:
     * epistemic readiness ({@link ActorKnowledgeGate} + {@code WHY_NOT} missing facets),
     * nested {@link Qbaf} + {@link QeSemantics} dialectical score, and optional quantitative
     * counterfactual {@code SCENARIO}.
     */
    public Map<String, Object> evaluateBotAction(WorldSimState state, BotActionEvaluationRequest req) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        if (req == null) {
            throw new IllegalArgumentException("BotActionEvaluationRequest is required");
        }

        String actorId = req.actorEntityId() != null ? req.actorEntityId().trim() : null;
        String targetId = req.targetEntityId() != null ? req.targetEntityId().trim() : null;
        SimAgent actor = actorId != null ? state.getAgents().get(actorId) : null;
        PlanGene gene = parsePlanGene(req.actionGene());

        // 1. Target-scoped epistemic gating & WHY_NOT missing facets
        boolean epistemicAuthorized = true;
        List<String> missingFacets = new ArrayList<>();
        List<String> recommendedSetupGenes = new ArrayList<>();
        double targetBetrayalPosterior = 0.0;
        if (actor != null) {
            if (gene != null) {
                ActorKnowledgeGate.Profile profile = ActorKnowledgeGate.profileForTarget(state, actor, targetId);
                epistemicAuthorized = ActorKnowledgeGate.supports(profile, gene);
                for (ActorKnowledgeGate.Facet facet : ActorKnowledgeGate.missingFacetsFor(profile, gene)) {
                    missingFacets.add(facet.name());
                    recommendedSetupGenes.add(setupGeneForFacet(facet));
                }
            }
            if (targetId != null) {
                targetBetrayalPosterior = actor.getLastPosteriors()
                        .getOrDefault("WillBetray(" + targetId + ")", 0.0);
            }
        }

        // 2. Nested QBAF under smooth Quadratic-Energy semantics (QeSemantics)
        double basePlausibility = req.basePlausibility() == null ? 0.55 : clamp01(req.basePlausibility());
        double risk = req.estimatedRisk() == null ? 0.35 : clamp01(req.estimatedRisk());
        double riskTolerance = req.riskTolerance() == null ? 0.40 : clamp01(req.riskTolerance());
        double epistemicPenalty = epistemicAuthorized ? 0.0 : 0.65;

        Qbaf.Builder qbafBuilder = Qbaf.builder()
                .argument("action", req.actionLabel() != null ? req.actionLabel() : "bot_action",
                        basePlausibility, ArgKind.CLAIM)
                .argument("plausibility", "baseline capability", basePlausibility, ArgKind.PRO)
                .support("plausibility", "action")
                .argument("risk", "execution risk", risk, ArgKind.CON)
                .attack("risk", "action")
                .argument("riskTolerance", "bot risk tolerance", clamp01(riskTolerance * 0.5), ArgKind.PRO)
                .support("riskTolerance", "action")
                .attack("riskTolerance", "risk");
        if (epistemicPenalty > 0.0) {
            qbafBuilder.argument("epistemicGap", "missing target-scoped knowledge facets",
                            epistemicPenalty, ArgKind.CON)
                    .attack("epistemicGap", "action");
        }
        if (targetBetrayalPosterior > 0.35) {
            qbafBuilder.argument("betrayalRisk", "inferred target betrayal posterior",
                            clamp01(targetBetrayalPosterior), ArgKind.CON)
                    .attack("betrayalRisk", "action");
        }
        Qbaf qbaf = qbafBuilder.build();
        QeSemantics.Result qeResult = QeSemantics.evaluate(qbaf);
        double finalStrength = clamp01(qeResult.claimStrength(qbaf));

        // 3. Optional quantitative counterfactual SCENARIO
        Map<String, Object> scenarioOutcome = null;
        if (req.scenarioMetricLabel() != null && !req.scenarioMetricLabel().isBlank()) {
            List<QuantitativeQuery.Intervention> interventions = new ArrayList<>();
            if (req.scenarioInterventions() != null) {
                req.scenarioInterventions().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .forEach(entry -> {
                            if (entry.getKey() != null && entry.getValue() != null
                                    && Double.isFinite(entry.getValue())) {
                                interventions.add(new QuantitativeQuery.Intervention(
                                        QuantitativeQuery.MeasureSelector.text(entry.getKey()),
                                        QuantitativeQuery.Operation.SET,
                                        entry.getValue()));
                            }
                        });
            }
            scenarioOutcome = quantitativeScenarioService.scenario(
                    state, req.scenarioMetricLabel().trim(), interventions);
        }

        String verdict = !epistemicAuthorized
                ? "BLOCKED_BY_EPISTEMIC_GAP"
                : finalStrength >= 0.60 ? "RECOMMEND"
                : finalStrength >= 0.40 ? "CAUTIOUS"
                : "DISCOURAGE";

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.bot-action-evaluation.v1");
        response.put("botId", req.botId());
        response.put("actorEntityId", actorId);
        response.put("targetEntityId", targetId);
        response.put("actionGene", gene != null ? gene.name() : req.actionGene());
        response.put("verdict", verdict);
        response.put("dialecticalStrength", round4(finalStrength));
        response.put("epistemicAuthorized", epistemicAuthorized);
        response.put("missingFacets", missingFacets);
        response.put("recommendedSetupActions", recommendedSetupGenes.stream().distinct().toList());
        response.put("targetBetrayalPosterior", round4(targetBetrayalPosterior));
        response.put("quantitativeScenario", scenarioOutcome);
        response.put("mutatedLiveState", false);
        return response;
    }

    /**
     * Compute the deterministic set of entity IDs visible inside an observer's epistemic
     * neighborhood for scoping bot delta feeds.
     */
    public Set<String> visibleEntityIdsForObserver(WorldSimState state, String observerEntityId, int radius) {
        Set<String> visible = new TreeSet<>();
        if (state == null || observerEntityId == null || observerEntityId.isBlank()) {
            return visible;
        }
        String observer = observerEntityId.trim();
        visible.add(observer);
        int boundedRadius = Math.max(1, Math.min(4, radius));
        SubgraphView ego = beliefWorldService.materializeEpistemicSubgraph(state, observer, boundedRadius);
        if (ego != null) {
            for (GraphEntity e : ego.graph().entities()) {
                visible.add(e.id());
            }
        }
        SimAgent agent = state.getAgents().get(observer);
        if (agent != null) {
            if (agent.getLocationId() != null) visible.add(agent.getLocationId());
            if (agent.getFactionId() != null) visible.add(agent.getFactionId());
            if (agent.getHouseId() != null) visible.add(agent.getHouseId());
            visible.addAll(agent.getFactionIds());
        }
        return visible;
    }

    private static Rumor findMatchingRumor(WorldSimState state, String subjectId, String claimSummary) {
        if (state == null || state.getRumors().isEmpty()) {
            return null;
        }
        String normClaim = claimSummary == null ? "" : claimSummary.trim().toLowerCase(Locale.ROOT);
        for (String rid : state.sortedRumorIds()) {
            Rumor r = state.getRumors().get(rid);
            if (subjectId != null && !subjectId.isBlank() && !subjectId.equals(r.getSubject())) {
                continue;
            }
            if (normClaim.isEmpty()) {
                return r;
            }
            String existing = r.getSummary() == null ? "" : r.getSummary().toLowerCase(Locale.ROOT);
            if (existing.contains(normClaim) || normClaim.contains(existing)
                    || tokenOverlap(existing, normClaim) >= 0.45) {
                return r;
            }
        }
        return null;
    }

    private static double tokenOverlap(String a, String b) {
        Set<String> ta = tokens(a);
        Set<String> tb = tokens(b);
        if (ta.isEmpty() || tb.isEmpty()) {
            return 0.0;
        }
        long common = ta.stream().filter(tb::contains).count();
        return (double) common / Math.min(ta.size(), tb.size());
    }

    private static Set<String> tokens(String text) {
        Set<String> out = new TreeSet<>();
        for (String part : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (part.length() >= 3) {
                out.add(part);
            }
        }
        return out;
    }

    private static InboundWorldEvent.Type parseEventType(String value) {
        try {
            return InboundWorldEvent.Type.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return InboundWorldEvent.Type.CUSTOM_GM_EVENT;
        }
    }

    private static PlanGene parsePlanGene(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (PlanGene gene : PlanGene.values()) {
            if (gene.name().equalsIgnoreCase(value.trim())) {
                return gene;
            }
        }
        return null;
    }

    private static String setupGeneForFacet(ActorKnowledgeGate.Facet facet) {
        return switch (facet) {
            case SPY -> PlanGene.SpyOnFaction.name();
            case EVIDENCE, RECORD -> PlanGene.VerifyEvidence.name();
            case WITNESS -> PlanGene.PlaceInformant.name();
            case COURIER, DANGER -> PlanGene.OpenBackchannel.name();
            default -> PlanGene.GatherInformation.name();
        };
    }

    private static String slug(String input) {
        String s = input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "obs" : s;
    }

    private static double round4(double value) {
        return Double.isFinite(value) ? Math.round(value * 10_000.0) / 10_000.0 : 0.0;
    }
}
