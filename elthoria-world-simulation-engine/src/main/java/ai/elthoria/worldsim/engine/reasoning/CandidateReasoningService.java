package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.NarrativeCandidate;
import ai.elthoria.worldsim.model.NarrativeCandidate.Choice;
import ai.elthoria.worldsim.model.NarrativeCandidateSet;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.WorldQuestGenerator;
import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.kompile.graph.reasoning.argument.AdjudicatedVerdict;
import ai.kompile.graph.reasoning.argument.AdjudicatorConfig;
import ai.kompile.graph.reasoning.argument.ClaimAdjudicator;
import ai.kompile.graph.reasoning.argument.EvidenceItem;
import ai.kompile.graph.reasoning.fol.MebnInferenceService;
import ai.kompile.graph.reasoning.mebn.MTheory;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.model.ReasoningGraph;
import ai.kompile.graph.reasoning.psl.AtomMarginal;
import ai.kompile.graph.reasoning.psl.GraphPslProgramBuilder;
import ai.kompile.graph.reasoning.psl.PslMarginalInference;
import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import ai.kompile.graph.reasoning.uncertainty.ValueOfInformation;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Deterministic candidate layer over the existing simulation and Kompile graph reasoning.
 *
 * <p>This service does not mutate state and does not invoke an LLM. It combines already
 * authoritative gameplay choices, visible forecasts, quest hooks, active pressures, delayed
 * consequences, and evolving quest signals. Kompile's {@link GraphQueryEngine} supplies a
 * structural relevance signal and nearby-entity context; the existing graph snapshot remains
 * the source of truth for simulation state.</p>
 */
@Component
public class CandidateReasoningService {

    private static final int MAX_CANDIDATES = 24;
    private static final int MAX_HOOKS = 8;
    private static final double MIN_VISIBLE = 0.20;

    private final WorldQuestGenerator questGenerator;
    private final GraphReasoningSystem graphReasoningSystem;
    private final GraphQueryEngine graphQueryEngine;
    private final AdjudicatorConfig adjudicatorConfig = AdjudicatorConfig.qe();

    @Autowired
    public CandidateReasoningService(
            WorldQuestGenerator questGenerator,
            GraphReasoningSystem graphReasoningSystem) {
        this(questGenerator, graphReasoningSystem, new GraphQueryEngine());
    }

    public CandidateReasoningService(
            WorldQuestGenerator questGenerator,
            GraphReasoningSystem graphReasoningSystem,
            GraphQueryEngine graphQueryEngine) {
        this.questGenerator = Objects.requireNonNull(questGenerator, "questGenerator");
        this.graphReasoningSystem = Objects.requireNonNull(graphReasoningSystem, "graphReasoningSystem");
        this.graphQueryEngine = Objects.requireNonNull(graphQueryEngine, "graphQueryEngine");
    }

    /**
     * Generate a bounded deterministic candidate set for a state snapshot.
     *
     * @param state current simulation state; it is never mutated
     * @param simulationId optional persisted simulation id used only in the transport envelope
     * @param latestWeek most recently persisted result, when available
     * @param limit requested result count, bounded to 1..24
     */
    public NarrativeCandidateSet generate(
            WorldSimState state,
            Long simulationId,
            WeekResult latestWeek,
            int limit) {
        Objects.requireNonNull(state, "state");
        int boundedLimit = Math.max(1, Math.min(MAX_CANDIDATES, limit));
        GraphContext graphContext = graphContext(state);
        List<NarrativeCandidate> raw = new ArrayList<>();

        addLatestChoices(state, latestWeek, graphContext, raw);
        addLatestForecasts(state, latestWeek, graphContext, raw);
        addVisibleQuestHooks(state, graphContext, raw);
        addSituations(state, graphContext, raw);
        addDelayedConsequences(state, graphContext, raw);
        addStoryThreads(state, graphContext, raw);
        if (state.getNarrativeCandidateDispositions() != null) {
            raw.removeIf(candidate -> "rejected".equalsIgnoreCase(
                    state.getNarrativeCandidateDispositions().get(candidate.id())));
        }
        Map<String, Double> mebnOutcomes = mebnOutcomes(graphContext, state, raw);
        GraphContext reasoningContext = new GraphContext(
                graphContext.graph(), graphContext.rankedScores(), graphContext.nearby(),
                graphContext.pslUncertainty(), graphContext.valueOfInformation(), mebnOutcomes);
        raw.replaceAll(candidate -> applyGraphEvidence(candidate, reasoningContext));
        raw.replaceAll(candidate -> applyPslUncertainty(candidate, reasoningContext));
        raw.replaceAll(candidate -> applyMebnOutcome(candidate, reasoningContext));

        // The basis is issued from one canonical full set so callers requesting 12 or 24
        // candidates can safely preview/commit against the same snapshot token.
        List<NarrativeCandidate> canonical = selectDiverse(raw, MAX_CANDIDATES);
        List<NarrativeCandidate> selected = canonical.stream().limit(boundedLimit).toList();
        String runId = blank(state.getRunId()) ? "unknown" : state.getRunId();
        String candidateSetId = "story-candidates." + runId + ".w" + state.getWeek();
        String basisToken = basisToken(state, canonical);
        return new NarrativeCandidateSet(
                candidateSetId,
                simulationId,
                state.getRunId(),
                state.getWeek(),
                basisToken,
                selected);
    }

    private void addLatestChoices(
            WorldSimState state,
            WeekResult latestWeek,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        if (latestWeek == null || latestWeek.getGameplayChoices() == null) {
            return;
        }
        for (WeekResult.GameplayChoice choice : latestWeek.getGameplayChoices()) {
            if (choice == null || blank(choice.getId()) || blank(choice.getActionId())) {
                continue;
            }
            String targetName = labelFor(graphContext, choice.getTargetId());
            double graphScore = relevance(graphContext, choice.getTargetId());
            double base = clamp01(choice.getImportanceScore() / 5.0);
            out.add(candidate(
                    "choice." + choice.getId(),
                    NarrativeCandidate.Kind.PLAYER_ACTION,
                    state.getWeek(),
                    choice.getLabel(),
                    choice.getDescription(),
                    "gameplay_choice",
                    choice.getId(),
                    choice.getTargetId(),
                    targetName,
                    state.getParty() == null ? null : state.getParty().getCurrentRegionId(),
                    locationLabel(state, state.getParty() == null ? null : state.getParty().getCurrentRegionId()),
                    score(base, graphScore, isNearby(state, graphContext, choice.getTargetId())),
                    clamp01(choice.getImportanceScore() / 5.0),
                    choice.getRisks() == null || choice.getRisks().isEmpty() ? 0.20 : 0.45,
                    clamp01(choice.getOpportunities() == null ? 0.0 : choice.getOpportunities().size() * 0.15),
                    null,
                    List.of("offered by the current world simulation", "responds to visible pressure"),
                    choice.getDomains(),
                    List.of(new Choice(choice.getId(), "Choose: " + safeLabel(choice.getLabel(), choice.getActionId()),
                            choice.getActionId(), "choice." + choice.getActionId(),
                            List.of("EXISTING_ACTION"), choice.getSourceEventIds(),
                            choice.getSourcePressurePacketIds(), choice.getSourceSituationIds()))));
        }
    }

    private void addLatestForecasts(
            WorldSimState state,
            WeekResult latestWeek,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        if (latestWeek == null || latestWeek.getSignificantEvents() == null) {
            return;
        }
        for (WeekResult.SignificantEvent event : latestWeek.getSignificantEvents()) {
            if (event == null || blank(event.getId()) || event.getImportanceScore() < MIN_VISIBLE) {
                continue;
            }
            String id = "forecast." + event.getId();
            out.add(candidate(
                    id,
                    NarrativeCandidate.Kind.POSSIBLE_EVENT,
                    state.getWeek(),
                    safeLabel(event.getTitle(), "An approaching turn"),
                    safeLabel(event.getDescription(), "Pressure is gathering and may mature soon."),
                    "forecast",
                    event.getId(),
                    null,
                    null,
                    state.getParty() == null ? null : state.getParty().getCurrentRegionId(),
                    locationLabel(state, state.getParty() == null ? null : state.getParty().getCurrentRegionId()),
                    event.getImportanceScore(),
                    event.getMagnitude(),
                    event.getMagnitude(),
                    event.getImportanceScore(),
                    Math.max(1, event.getWeekDue() - state.getWeek()),
                    List.of("visible forecast from the latest simulation week"),
                    event.getDomains(),
                    genericChoices(id,
                            branch("Prepare", "FORTIFY"),
                            branch("Investigate", "GATHER_INFORMATION"),
                            branch("Wait", "DEFER"),
                            branch("Accept the omen", "COMMIT_EVENT"))));
        }
    }

    private void addVisibleQuestHooks(
            WorldSimState state,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        for (QuestHook hook : questGenerator.generateHooks(state, MAX_HOOKS)) {
            if (hook == null || blank(hook.getId()) || !playerSafeSource(hook.getSourceKind())
                    || !visibleQuestSource(state, hook)) {
                continue;
            }
            String id = "quest." + hook.getId();
            double sourceRelevance = Math.max(relevance(graphContext, hook.getTargetAgentId()),
                    relevance(graphContext, hook.getSourceId()));
            out.add(candidate(
                    id,
                    NarrativeCandidate.Kind.QUEST,
                    state.getWeek(),
                    hook.getTitle(),
                    hook.getSummary(),
                    hook.getSourceKind(),
                    hook.getSourceId(),
                    hook.getTargetAgentId(),
                    hook.getTargetName(),
                    hook.getRegionId(),
                    hook.getRegionName(),
                    score(hook.getMagnitude(), sourceRelevance, isNearby(state, graphContext, hook.getTargetAgentId())),
                    hook.getUrgency(),
                    hook.getRisk(),
                    informationValue(hook.getSourceKind(), hook.getRisk()),
                    hook.getExpiresInWeeks(),
                    safeEvidence(hook.getSourceKind(), hook.getLead()),
                    List.of(safeLabel(hook.getQuestType(), "quest"), hook.getSourceKind()),
                    genericChoices(id,
                            branch("Take up this thread", "ACCEPT"),
                            branch("Investigate first", "HUNT_CLUE"),
                            branch("Defer", "DEFER"),
                            branch("Decline", "DECLINE"))));
        }
    }

    private void addSituations(
            WorldSimState state,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        if (state.getActiveSituations() == null) {
            return;
        }
        for (CharacterSituation situation : state.getActiveSituations()) {
            if (situation == null || blank(situation.getId()) || situation.getVisibility() < MIN_VISIBLE) {
                continue;
            }
            String id = "event.situation." + situation.getId();
            String summary = safeLabel(situation.getSummary(), "The pressure may worsen if nobody responds.");
            if (!blank(situation.getStakes())) {
                summary += " Stakes: " + situation.getStakes();
            }
            String locationId = first(situation.getAffectedRegions());
            out.add(candidate(
                    id,
                    NarrativeCandidate.Kind.POSSIBLE_EVENT,
                    state.getWeek(),
                    "Possible turn: " + safeLabel(situation.getTitle(), "An unresolved pressure"),
                    summary,
                    "situation",
                    situation.getId(),
                    first(situation.getAffectedCharacterIds()),
                    labelFor(graphContext, first(situation.getAffectedCharacterIds())),
                    locationId,
                    locationLabel(state, locationId),
                    score(situation.getIntensity(), relevance(graphContext, first(situation.getAffectedCharacterIds())),
                            isNearby(state, graphContext, locationId)),
                    situation.getUrgency(),
                    situation.getVolatility(),
                    clamp01(situation.getMoralWeight() * 0.5 + situation.getPoliticalWeight() * 0.5),
                    2,
                    List.of("visible character situation", "active world pressure"),
                    situation.getSourcePressureTags(),
                    genericChoices(id,
                            branch("Respond", "PROTECT"),
                            branch("Learn more", "GATHER_INFORMATION"),
                            branch("Wait", "DEFER"),
                            branch("Leave it alone", "DECLINE"))));
        }
    }

    private void addDelayedConsequences(
            WorldSimState state,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        if (state.getDelayedConsequences() == null) {
            return;
        }
        for (DelayedConsequence consequence : state.getDelayedConsequences()) {
            if (consequence == null || consequence.getStatus() != DelayedConsequence.Status.Pending
                    || consequence.getVisibility() < MIN_VISIBLE) {
                continue;
            }
            String id = "event.consequence." + consequence.getId();
            String summary = "A " + humanize(consequence.getKind() == null ? null : consequence.getKind().name())
                    + " may mature in week " + consequence.getMaturesWeek() + ".";
            out.add(candidate(
                    id,
                    NarrativeCandidate.Kind.POSSIBLE_EVENT,
                    state.getWeek(),
                    "Approaching consequence: " + humanize(consequence.getKind() == null ? null : consequence.getKind().name()),
                    summary,
                    "delayed_consequence",
                    consequence.getId(),
                    consequence.getTargetId(),
                    labelFor(graphContext, consequence.getTargetId()),
                    first(consequence.getAffectedRegionIds()),
                    locationLabel(state, first(consequence.getAffectedRegionIds())),
                    score(consequence.getMagnitude(), relevance(graphContext, consequence.getTargetId()),
                            isNearby(state, graphContext, first(consequence.getAffectedRegionIds()))),
                    consequence.getUrgency(),
                    consequence.getVolatility(),
                    clamp01(consequence.getMagnitude() * 0.7),
                    Math.max(1, consequence.getMaturesWeek() - state.getWeek()),
                    List.of("scheduled consequence visible to the player"),
                    consequence.getTags(),
                    genericChoices(id,
                            branch("Prepare", "FORTIFY"),
                            branch("Investigate", "GATHER_INFORMATION"),
                            branch("Wait", "DEFER"))));
        }
    }

    private void addStoryThreads(
            WorldSimState state,
            GraphContext graphContext,
            List<NarrativeCandidate> out) {
        if (state.getQuests() == null) {
            return;
        }
        for (QuestNode quest : state.getQuests().values()) {
            if (quest == null || blank(quest.getId()) || !"ongoing".equalsIgnoreCase(quest.getStatus())) {
                continue;
            }
            QuestStorySignal signal = topVisibleSignal(quest.getStorySignals());
            // currentStoryBeat is an internal aggregate and has no independent visibility
            // contract. Only a visible signal may create a player-facing continuation.
            if (signal == null || blank(signal.getDescription())) {
                continue;
            }
            String id = "thread." + quest.getId() + ".w" + state.getWeek();
            String summary = signal.getDescription();
            String sourceId = signal == null ? quest.getId() : firstNonBlank(
                    signal.getId(), signal.getSourceEventId(), signal.getSourceRumorId());
            double pressure = Math.max(quest.getStoryPressure(), signal == null ? 0.0 : signal.getPressure());
            out.add(candidate(
                    id,
                    NarrativeCandidate.Kind.STORY_THREAD,
                    state.getWeek(),
                    "The thread moves: " + safeLabel(quest.getName(), quest.getId()),
                    safeLabel(summary, "New pressure is gathering around this thread."),
                    "quest_story",
                    sourceId,
                    quest.getTargetAgentId(),
                    labelFor(graphContext, quest.getTargetAgentId()),
                    quest.getLocationSettlementId(),
                    locationLabel(state, quest.getLocationSettlementId()),
                    score(pressure, relevance(graphContext, quest.getTargetAgentId()),
                            isNearby(state, graphContext, quest.getLocationSettlementId())),
                    Math.max(pressure, signal == null ? 0.0 : signal.getUrgency()),
                    clamp01(1.0 - pressure),
                    signal == null ? quest.getInformationPressure() : signal.getVisibility(),
                    3,
                    List.of("ongoing campaign thread", "new story pressure or information flow"),
                    signal == null ? List.of("thread") : signal.getTags(),
                    genericChoices(id,
                            branch("Pursue the thread", "HUNT_CLUE"),
                            branch("Investigate the lead", "GATHER_INFORMATION"),
                            branch("Defer", "DEFER"),
                            branch("Decline", "DECLINE"),
                            branch("Commit to the thread", "COMMIT_THREAD"))));
        }
    }

    private List<NarrativeCandidate> selectDiverse(
            List<NarrativeCandidate> candidates,
            int limit) {
        candidates.sort(Comparator.comparingDouble(this::candidateScore).reversed()
                .thenComparing(NarrativeCandidate::id));
        List<NarrativeCandidate> selected = new ArrayList<>();
        Set<NarrativeCandidate.Kind> kinds = new LinkedHashSet<>();
        for (NarrativeCandidate candidate : candidates) {
            if (selected.size() >= limit) {
                break;
            }
            if (kinds.add(candidate.kind()) || selected.size() >= Math.min(limit, 4)) {
                selected.add(candidate);
            }
        }
        if (selected.size() < limit) {
            for (NarrativeCandidate candidate : candidates) {
                if (selected.size() >= limit || selected.contains(candidate)) {
                    continue;
                }
                selected.add(candidate);
            }
        }
        return List.copyOf(selected);
    }

    private NarrativeCandidate applyGraphEvidence(
            NarrativeCandidate candidate,
            GraphContext context) {
        if (context == null || context.graph() == null
                || blank(candidate.sourceId()) || blank(candidate.targetId())
                || !context.graph().containsEntity(candidate.sourceId())
                || !context.graph().containsEntity(candidate.targetId())) {
            return candidate;
        }
        List<EvidenceItem> evidence = new ArrayList<>();
        GraphRelation direct = context.graph().outgoing(candidate.sourceId()).stream()
                .filter(relation -> candidate.targetId().equals(relation.targetId()))
                .sorted(Comparator.comparing(GraphRelation::type).thenComparing(GraphRelation::id))
                .findFirst().orElse(null);
        List<String> extraLabels = new ArrayList<>();
        if (direct != null) {
            GraphQueryEngine.Result why = graphQueryEngine.query(
                    context.graph(),
                    GraphQueryEngine.Query.claim(
                            GraphQueryEngine.Intent.WHY,
                            candidate.sourceId(), direct.type(), candidate.targetId()));
            double confidence = clamp01(Math.min(direct.weight(), direct.confidence()));
            if (why.status() == GraphQueryEngine.Status.SUPPORTED) {
                evidence.add(EvidenceItem.pro(
                        "The world graph contains a corroborating relationship.",
                        confidence,
                        "graph-claim",
                        List.of(direct.id())));
            } else if (why.status() == GraphQueryEngine.Status.REFUTED) {
                evidence.add(EvidenceItem.con(
                        "The world graph contains counter-evidence for this relationship.",
                        confidence,
                        "graph-counter-evidence",
                        List.of(direct.id())));
            } else {
                GraphQueryEngine.Result whyNot = graphQueryEngine.query(
                        context.graph(),
                        GraphQueryEngine.Query.claim(
                                GraphQueryEngine.Intent.WHY_NOT,
                                candidate.sourceId(), direct.type(), candidate.targetId()));
                if (whyNot.summary() != null && !whyNot.summary().isBlank()) {
                    extraLabels.add("graph gap: " + whyNot.summary());
                }
            }
        } else {
            GraphQueryEngine.Result whyNot = graphQueryEngine.query(
                    context.graph(),
                    GraphQueryEngine.Query.claim(
                            GraphQueryEngine.Intent.WHY_NOT,
                            candidate.sourceId(), "relationship", candidate.targetId()));
            if (whyNot.status() == GraphQueryEngine.Status.REFUTED) {
                evidence.add(EvidenceItem.con(
                        "World graph explicitly refutes direct link.",
                        0.45,
                        "graph-why-not",
                        List.of(candidate.sourceId(), candidate.targetId())));
            }
            if (whyNot.summary() != null && !whyNot.summary().isBlank()) {
                extraLabels.add("graph gap: " + whyNot.summary());
            }
        }
        GraphQueryEngine.Result path = graphQueryEngine.query(
                context.graph(), GraphQueryEngine.Query.path(candidate.sourceId(), candidate.targetId()));
        if (path.status() == GraphQueryEngine.Status.OK && !path.relations().isEmpty()) {
            double confidence = clamp01(0.35 + path.relations().stream()
                    .mapToDouble(GraphQueryEngine.RelationView::confidence)
                    .average().orElse(0.0) * 0.65);
            evidence.add(EvidenceItem.pro(
                    "A bounded graph path connects the candidate source and target.",
                    confidence,
                    "graph-path",
                    path.relations().stream().map(GraphQueryEngine.RelationView::id).sorted().toList()));
        }
        if (evidence.isEmpty() && extraLabels.isEmpty()) {
            return candidate;
        }
        List<String> labels = new ArrayList<>(candidate.evidenceLabels());
        labels.addAll(extraLabels);
        double adjusted = candidate.plausibility();
        if (!evidence.isEmpty()) {
            AdjudicatedVerdict verdict = adjudicatorConfig.adjudicate(
                    candidate.title(), candidate.plausibility(), evidence);
            labels.add("graph evidence: " + verdict.status().name().toLowerCase(Locale.ROOT));
            adjusted = clamp01(candidate.plausibility() * 0.65 + verdict.strength() * 0.35);
        }
        return new NarrativeCandidate(
                candidate.id(), candidate.kind(), candidate.week(), candidate.title(), candidate.summary(),
                candidate.sourceKind(), candidate.sourceId(), candidate.targetId(), candidate.targetName(),
                candidate.locationId(), candidate.locationLabel(), adjusted, candidate.urgency(), candidate.risk(),
                candidate.informationValue(), candidate.expiresInWeeks(), labels, candidate.tags(), candidate.choices());
    }

    private double candidateScore(NarrativeCandidate candidate) {
        return candidate.plausibility() * 0.45
                + candidate.urgency() * 0.30
                + candidate.informationValue() * 0.15
                + (1.0 - candidate.risk()) * 0.10;
    }

    private GraphContext graphContext(WorldSimState state) {
        try {
            UnifiedGraph graph = graphReasoningSystem.buildGraph(state).unifiedGraph();
            GraphQueryEngine.Result ranked = graphQueryEngine.query(graph, GraphQueryEngine.Query.rank(32));
            Map<String, Double> scores = new LinkedHashMap<>();
            for (GraphQueryEngine.EntityView entity : safeList(ranked.entities())) {
                if (entity != null && entity.id() != null) {
                    scores.put(entity.id(), clamp01(entity.score()));
                }
            }
            Set<String> nearby = new LinkedHashSet<>();
            String partyId = state.getParty() == null ? null : state.getParty().getPartyAgentId();
            if (partyId != null && graph.containsEntity(partyId)) {
                GraphQueryEngine.Result neighbors = graphQueryEngine.query(
                        graph, GraphQueryEngine.Query.neighbors(partyId));
                for (GraphQueryEngine.EntityView entity : safeList(neighbors.entities())) {
                    if (entity != null && entity.id() != null) {
                        nearby.add(entity.id());
                    }
                }
            }
                PslAnalysis psl = pslAnalysis(graph, state);
            return new GraphContext(graph, scores, nearby, psl.uncertainty(), psl.valueOfInformation(), Map.of());
        } catch (RuntimeException ignored) {
            // Candidate generation remains usable for a blank/unreasoned world. The simulation
            // snapshot and deterministic source collectors are still authoritative.
            return new GraphContext(null, Map.of(), Set.of(), Map.of(), Map.of(), Map.of());
        }
    }

    private Map<String, Double> mebnOutcomes(
            GraphContext context,
            WorldSimState state,
            List<NarrativeCandidate> candidates) {
        if (!(context.graph() instanceof UnifiedGraph graph)
                || graph.isEmpty() || state.getParty() == null
                || blank(state.getParty().getPartyAgentId())) {
            return Map.of();
        }
        String partyId = state.getParty().getPartyAgentId();
        if (!graph.containsEntity(partyId)) {
            return Map.of();
        }
        List<String> targets = candidates.stream()
                .map(NarrativeCandidate::targetId)
                .filter(id -> id != null && !id.equals(partyId) && graph.containsEntity(id))
                .distinct()
                .sorted()
                .limit(8)
                .toList();
        if (targets.isEmpty()) {
            return Map.of();
        }
        try {
            List<String> scopeIds = new ArrayList<>();
            scopeIds.add(partyId);
            scopeIds.addAll(targets);
            UnifiedGraph scoped = graph.inducedSubgraph(scopeIds);
            String entityType = scoped.entity(partyId).map(entity -> entity.type()).orElse("agent");
            MTheory theory = MebnInferenceService.buildPropagationTheory(
                    scoped, entityType, "relationship", "candidateRisk", 0.55);
            List<String> queries = targets.stream()
                    .map(id -> "candidateRiskProp(" + id + ")")
                    .toList();
            Map<String, Double> posteriors = new MebnInferenceService().inferVariables(
                    scoped, theory, Map.of("candidateRisk(" + partyId + ")", 1), queries);
            Map<String, Double> outcomes = new LinkedHashMap<>();
            for (String target : targets) {
                String key = "candidateRiskProp(" + target + ")";
                if (posteriors.containsKey(key)) {
                    outcomes.put(target, clamp01(posteriors.get(key)));
                }
            }
            return outcomes;
        } catch (RuntimeException ignored) {
            return Map.of();
        }
    }

    private NarrativeCandidate applyMebnOutcome(
            NarrativeCandidate candidate,
            GraphContext context) {
        Double outcome = candidate.targetId() == null
                ? null : context.mebnOutcomes().get(candidate.targetId());
        if (outcome == null) {
            return candidate;
        }
        List<String> labels = new ArrayList<>(candidate.evidenceLabels());
        labels.add("bounded MEBN outcome considered");
        double uncertainty = 1.0 - Math.abs(outcome - 0.5) * 2.0;
        return new NarrativeCandidate(
                candidate.id(), candidate.kind(), candidate.week(), candidate.title(), candidate.summary(),
                candidate.sourceKind(), candidate.sourceId(), candidate.targetId(), candidate.targetName(),
                candidate.locationId(), candidate.locationLabel(), candidate.plausibility(), candidate.urgency(),
                candidate.risk(), clamp01(candidate.informationValue() + uncertainty * 0.15),
                candidate.expiresInWeeks(), labels, candidate.tags(), candidate.choices());
    }

    private PslAnalysis pslAnalysis(UnifiedGraph graph, WorldSimState state) {
        if (graph == null || graph.isEmpty() || graph.relations().isEmpty()) {
            return PslAnalysis.empty();
        }
        try {
            GraphPslProgramBuilder builder = new GraphPslProgramBuilder();
            var program = builder.build(graph);
            if (program.targetKeys().isEmpty()) {
                return PslAnalysis.empty();
            }
            long seed = (String.valueOf(state.getSeed()) + ":candidate-psl:" + state.getWeek()).hashCode();
            PslMarginalInference.Result result = PslMarginalInference.solve(
                    program, 8, 2, 0.1, new Random(seed));
            Map<String, Double> uncertainty = new LinkedHashMap<>();
            Map<String, String> constantToEntity = builder.constantToEntityId();
            constantToEntity.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> {
                        AtomMarginal marginal = result.get(
                                GraphPslProgramBuilder.STATE + "(" + entry.getKey() + ")");
                        uncertainty.put(entry.getValue(), clamp01(marginal.stdDev()));
                    });

            String partyId = state.getParty() == null ? null : state.getParty().getPartyAgentId();
            String partyConstant = partyId == null ? null : builder.entityIdToConstant().get(partyId);
            String targetAtom = partyConstant == null
                    ? GraphPslProgramBuilder.STATE + "(n0)"
                    : GraphPslProgramBuilder.STATE + "(" + partyConstant + ")";
            Map<String, Double> valueOfInformation = new LinkedHashMap<>();
            ValueOfInformation.forPslResult(result, targetAtom).stream()
                    .filter(value -> value.variableKey().startsWith(GraphPslProgramBuilder.STATE + "("))
                    .sorted(Comparator.comparingDouble(ValueOfInformation.VoIResult::expectedInformationGain)
                            .reversed().thenComparing(ValueOfInformation.VoIResult::variableKey))
                    .limit(8)
                    .forEach(value -> {
                        String constant = value.variableKey()
                                .replace(GraphPslProgramBuilder.STATE + "(", "")
                                .replace(")", "");
                        String entityId = constantToEntity.get(constant);
                        if (entityId != null) {
                            valueOfInformation.put(entityId,
                                    clamp01(value.expectedInformationGain()));
                        }
                    });
            return new PslAnalysis(uncertainty, valueOfInformation);
        } catch (RuntimeException ignored) {
            return PslAnalysis.empty();
        }
    }

    private NarrativeCandidate applyPslUncertainty(
            NarrativeCandidate candidate,
            GraphContext context) {
        String anchor = !blank(candidate.targetId()) ? candidate.targetId() : candidate.sourceId();
        Double uncertainty = anchor == null ? null : context.pslUncertainty().get(anchor);
        double valueOfInformation = anchor == null
                ? 0.0 : context.valueOfInformation().getOrDefault(anchor, 0.0);
        if ((uncertainty == null || uncertainty <= 0.0) && valueOfInformation <= 0.0) {
            return candidate;
        }
        List<String> labels = new ArrayList<>(candidate.evidenceLabels());
        if (uncertainty != null && uncertainty > 0.0) {
            labels.add("PSL uncertainty assessed");
        }
        if (valueOfInformation > 0.0) {
            labels.add("high information value");
        }
        return new NarrativeCandidate(
                candidate.id(), candidate.kind(), candidate.week(), candidate.title(), candidate.summary(),
                candidate.sourceKind(), candidate.sourceId(), candidate.targetId(), candidate.targetName(),
                candidate.locationId(), candidate.locationLabel(), candidate.plausibility(), candidate.urgency(),
                candidate.risk(), clamp01(candidate.informationValue()
                        + (uncertainty == null ? 0.0 : uncertainty * 0.20)
                        + valueOfInformation * 0.10),
                candidate.expiresInWeeks(), labels, candidate.tags(), candidate.choices());
    }

    private NarrativeCandidate candidate(
            String id,
            NarrativeCandidate.Kind kind,
            int week,
            String title,
            String summary,
            String sourceKind,
            String sourceId,
            String targetId,
            String targetName,
            String locationId,
            String locationLabel,
            double plausibility,
            double urgency,
            double risk,
            double informationValue,
            Integer expiresInWeeks,
            List<String> evidenceLabels,
            List<String> tags,
            List<Choice> choices) {
        return new NarrativeCandidate(
                id,
                kind,
                week,
                safeLabel(title, "A possible turn"),
                safeLabel(summary, "The living world offers an unresolved possibility."),
                sourceKind,
                sourceId,
                targetId,
                targetName,
                locationId,
                locationLabel,
                plausibility,
                urgency,
                risk,
                informationValue,
                expiresInWeeks,
                evidenceLabels,
                tags,
                choices);
    }

    private List<Choice> genericChoices(String candidateId, Branch... branches) {
        List<Choice> choices = new ArrayList<>();
        for (Branch branch : branches) {
            choices.add(new Choice(
                    candidateId + "." + branch.key(),
                    branch.label(),
                    actionForTraits(branch.traits()),
                    branch.key(),
                    branch.traits()));
        }
        return choices;
    }

    /** Branch semantics are stable traits; labels remain freely editable presentation text. */
    private static Branch branch(String label, String... traits) {
        String key = traitKey(traits);
        return new Branch(label, key, List.of(traits));
    }

    private static final Map<String, PartyAction.ActionId> TRAIT_ACTIONS = Map.of(
            "GATHER_INFORMATION", PartyAction.ActionId.GatherInformation,
            "HUNT_CLUE", PartyAction.ActionId.HuntQuestClue,
            "PROTECT", PartyAction.ActionId.ProtectTarget,
            "FORTIFY", PartyAction.ActionId.FortifyBase,
            "DEFER", PartyAction.ActionId.WaitAndObserve);

    private static String actionForTraits(List<String> traits) {
        if (traits == null) {
            return null;
        }
        for (String trait : traits) {
            PartyAction.ActionId action = TRAIT_ACTIONS.get(trait);
            if (action != null) {
                return action.name();
            }
        }
        return null;
    }

    private static String traitKey(String... traits) {
        if (traits == null || traits.length == 0) {
            return "option";
        }
        return traits[0].trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private record Branch(String label, String key, List<String> traits) {
    }

    /** GM quest hooks may use hidden sources; classification must survive projection via a hook. */
    private static boolean visibleQuestSource(WorldSimState state, QuestHook hook) {
        if ("situation".equalsIgnoreCase(hook.getSourceKind())) {
            if (state.getActiveSituations() == null || blank(hook.getSourceId())) return false;
            var matches = state.getActiveSituations().stream().filter(value -> value != null
                    && hook.getSourceId().equals(value.getId())).toList();
            return matches.size() == 1 && matches.get(0).getVisibility() >= MIN_VISIBLE;
        }
        if ("incident".equalsIgnoreCase(hook.getSourceKind())) {
            if (state.getActiveIncidents() == null || blank(hook.getSourceId())) return false;
            var matches = state.getActiveIncidents().stream().filter(value -> value != null
                    && hook.getSourceId().equals(value.getId())).toList();
            return matches.size() == 1 && matches.get(0).getVisibility() >= MIN_VISIBLE
                    && matches.get(0).getPresentationMode() != null
                    && matches.get(0).getPresentationMode() != ai.elthoria.worldsim.model.ObservableIncident.PresentationMode.Hidden;
        }
        return true;
    }

    private static boolean playerSafeSource(String sourceKind) {
        if (blank(sourceKind)) {
            return true;
        }
        return !Set.of("secret", "goal").contains(sourceKind.toLowerCase(Locale.ROOT));
    }

    private static List<String> safeEvidence(String sourceKind, String lead) {
        List<String> evidence = new ArrayList<>();
        evidence.add("derived from a visible " + safeLabel(sourceKind, "world") + " source");
        if (!blank(lead)) {
            evidence.add("has a concrete opening lead");
        }
        return evidence;
    }

    private static double informationValue(String sourceKind, double risk) {
        double base = "claim".equalsIgnoreCase(sourceKind) || "forecast".equalsIgnoreCase(sourceKind)
                ? 0.75 : 0.35;
        return clamp01(base + risk * 0.10);
    }

    private static double score(double source, double graphScore, boolean nearby) {
        return clamp01(source * 0.65 + graphScore * 0.25 + (nearby ? 0.10 : 0.0));
    }

    private static double relevance(GraphContext context, String id) {
        return id == null ? 0.0 : context.rankedScores().getOrDefault(id, 0.0);
    }

    private static boolean isNearby(WorldSimState state, GraphContext context, String id) {
        if (id == null) {
            return false;
        }
        if (context != null && context.nearby().contains(id)) {
            return true;
        }
        if (state.getParty() == null) {
            return false;
        }
        return id.equals(state.getParty().getCurrentRegionId())
                || id.equals(state.getParty().getCurrentSettlementId());
    }

    private static String labelFor(GraphContext context, String id) {
        if (id == null || context.graph() == null) {
            return null;
        }
        return context.graph().entity(id).map(entity -> entity.label()).orElse(null);
    }

    private static String locationLabel(WorldSimState state, String locationId) {
        if (locationId == null) {
            return null;
        }
        if (state.getRegions().containsKey(locationId)) {
            return state.getRegions().get(locationId).getName();
        }
        if (state.getSettlements().containsKey(locationId)) {
            return state.getSettlements().get(locationId).getName();
        }
        return locationId;
    }

    private static QuestStorySignal topVisibleSignal(List<QuestStorySignal> signals) {
        if (signals == null) {
            return null;
        }
        return signals.stream()
                .filter(signal -> signal != null && signal.getVisibility() >= MIN_VISIBLE)
                .sorted(Comparator.comparingDouble(QuestStorySignal::getPressure).reversed()
                        .thenComparing(signal -> safeLabel(signal.getId(), "")))
                .findFirst().orElse(null);
    }

    private static String basisToken(WorldSimState state, List<NarrativeCandidate> candidates) {
        StringBuilder basis = new StringBuilder()
                .append(safeLabel(state.getRunId(), "unknown")).append('|')
                .append(state.getWeek()).append('|').append(state.getSeed()).append('|');
        for (NarrativeCandidate candidate : candidates) {
            basis.append(candidate.id()).append('|')
                    .append(candidate.kind()).append('|')
                    .append(candidate.week()).append('|')
                    .append(candidate.sourceKind()).append('|')
                    .append(candidate.sourceId()).append('|')
                    .append(candidate.title()).append('|')
                    .append(candidate.summary()).append('|')
                    .append(candidate.targetId()).append('|')
                    .append(candidate.targetName()).append('|')
                    .append(candidate.locationId()).append('|')
                    .append(candidate.locationLabel()).append('|')
                    .append(candidate.plausibility()).append('|')
                    .append(candidate.urgency()).append('|')
                    .append(candidate.risk()).append('|')
                    .append(candidate.informationValue()).append('|')
                    .append(candidate.expiresInWeeks()).append('|')
                    .append(candidate.evidenceLabels()).append('|')
                    .append(candidate.tags()).append('|');
            for (Choice choice : candidate.choices()) {
                basis.append(choice.id()).append(':')
                        .append(choice.label()).append(':')
                        .append(choice.actionId()).append(':')
                        .append(choice.branchKey()).append(':')
                        .append(choice.traits()).append(':')
                        .append(choice.sourceEventIds()).append(':')
                        .append(choice.sourcePressurePacketIds()).append(':')
                        .append(choice.sourceSituationIds()).append(';');
            }
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(basis.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(String.format(Locale.ROOT, "%02x", value));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required for candidate basis tokens", e);
        }
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static String first(List<String> values) {
        return values == null || values.isEmpty() ? null : values.get(0);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (!blank(value)) {
                return value;
            }
        }
        return null;
    }

    private static String safeLabel(String value, String fallback) {
        return blank(value) ? fallback : value.trim();
    }

    private static String humanize(String value) {
        return safeLabel(value, "unresolved pressure").replace('_', ' ').toLowerCase(Locale.ROOT);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private record GraphContext(
            ReasoningGraph graph,
            Map<String, Double> rankedScores,
            Set<String> nearby,
            Map<String, Double> pslUncertainty,
            Map<String, Double> valueOfInformation,
            Map<String, Double> mebnOutcomes) {
    }

    private record PslAnalysis(
            Map<String, Double> uncertainty,
            Map<String, Double> valueOfInformation) {
        private static PslAnalysis empty() {
            return new PslAnalysis(Map.of(), Map.of());
        }
    }
}
