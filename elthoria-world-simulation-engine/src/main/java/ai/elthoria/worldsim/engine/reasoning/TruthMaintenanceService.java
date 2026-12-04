package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.explain.ReasoningTrace;
import ai.kompile.graph.reasoning.explain.ReasoningTraceGapAnalyzer;
import ai.kompile.graph.reasoning.explain.ReasoningTraceRenderer;
import ai.kompile.graph.reasoning.fol.Fact;
import ai.kompile.graph.reasoning.fol.FactStore;
import ai.kompile.graph.reasoning.fol.InMemoryInferredFactStore;
import ai.kompile.graph.reasoning.fol.InferredFact;
import ai.kompile.graph.reasoning.psl.HlMrfMapInference;
import ai.kompile.graph.reasoning.psl.PslAtom;
import ai.kompile.graph.reasoning.psl.PslProgram;
import ai.kompile.graph.reasoning.tms.BeliefReviser;
import ai.kompile.graph.reasoning.tms.JustificationIndex;
import ai.kompile.graph.reasoning.tms.atms.Atms;
import org.springframework.stereotype.Component;

import java.time.Instant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Truth maintenance over the rumor ecology. Rumor claims and incident evidence are
 * projected into the world-fact store; contradictions (claim vs. negated evidence, and
 * functional-predicate clashes) surface as CONTRADICTION_DETECTED events, raise believer
 * suspicion, and — when hard evidence lands against a weak claim — trigger a belief
 * revision cascade: the rumor is debunked, believers' opinions flip toward disbelief,
 * and the subject's scandal partially recovers. Load-bearing facts (sole support for
 * other facts) are marked for the policy layer's expose/blackmail genes.
 */
@Component
public class TruthMaintenanceService {

    private static final String NEGATION_PREFIX = "NOT_";

    public void maintainTruth(WorldSimState state) {
        if (!state.getGameSettings().getGraphReasoning().isTmsEnabled()) {
            return;
        }
        refreshObservedFacts(state);
        Atms atms = buildAtms(state);
        detectAndRevise(state, atms);
        markLoadBearingFacts(state, atms);
    }

    /**
     * Assumption-based TMS over the fact store: leaf support keys (Rumor(...), Incident(...),
     * claim nodes) become assumptions; every supported fact becomes a justification. Retraction
     * impact then tells us exactly which conclusions die when a rumor is debunked.
     */
    private Atms buildAtms(WorldSimState state) {
        Set<String> factKeys = new TreeSet<>();
        for (WorldFact fact : state.getWorldFacts()) {
            if (fact.getAtomKey() != null) {
                factKeys.add(fact.getAtomKey());
            }
        }
        Atms atms = new Atms();
        List<WorldFact> sorted = state.getWorldFacts().stream()
                .filter(fact -> fact.getAtomKey() != null)
                .sorted(Comparator.comparing(WorldFact::getAtomKey))
                .toList();
        for (WorldFact fact : sorted) {
            for (String support : supportsOf(fact)) {
                if (!factKeys.contains(support)) {
                    atms.addAssumption(support);
                }
            }
        }
        for (WorldFact fact : sorted) {
            List<String> supports = supportsOf(fact);
            if (!supports.isEmpty()) {
                atms.addJustification(fact.getAtomKey(), supports,
                        fact.getSupportingRuleIds() == null || fact.getSupportingRuleIds().isEmpty()
                                ? "worldFact" : fact.getSupportingRuleIds().get(0));
            }
        }
        return atms;
    }

    private List<String> supportsOf(WorldFact fact) {
        return fact.getSupportingFactKeys() == null ? List.of()
                : fact.getSupportingFactKeys().stream()
                .filter(support -> support != null && !support.isBlank())
                .toList();
    }

    /** Project rumor claims and this week's incident evidence into observed world facts. */
    private void refreshObservedFacts(WorldSimState state) {
        List<WorldFact> facts = new ArrayList<>(state.getWorldFacts().stream()
                .filter(f -> !f.isObserved())
                .toList());
        String runId = state.getSeed() + ":" + state.getWeek();
        for (String rumorId : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor.getSubject() == null) {
                continue;
            }
            facts.add(WorldFact.builder()
                    .atomKey("Claim_" + rumor.getClaimType() + "(" + rumor.getSubject() + ")")
                    .value(clamp01(rumor.getTruthValue()))
                    .confidence(clamp01(rumor.getEvidenceQuality()))
                    .supportingFactKeys(List.of("Rumor(" + rumorId + ")"))
                    .supportingRuleIds(List.of("tms.rumorClaim"))
                    .runId(runId)
                    .week(rumor.getCreatedWeek())
                    .observed(true)
                    .build());
        }
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getWeek() != state.getWeek() || incident.getVisibility() < 0.4
                    || incident.getParticipants().isEmpty()) {
                continue;
            }
            String subject = incident.getParticipants().get(0);
            // High-visibility exculpatory incidents refute low-truth claims about participants.
            String refutes = refutedClaimFor(incident.getType());
            if (refutes != null) {
                facts.add(WorldFact.builder()
                        .atomKey(NEGATION_PREFIX + "Claim_" + refutes + "(" + subject + ")")
                        .value(clamp01(incident.getVisibility()))
                        .confidence(clamp01(incident.getVisibility() * 0.9))
                        .supportingFactKeys(List.of("Incident(" + incident.getId() + ")"))
                        .supportingRuleIds(List.of("tms.incidentEvidence"))
                        .runId(runId)
                        .week(state.getWeek())
                        .observed(true)
                        .build());
            }
        }
        state.setWorldFacts(facts);
    }

    private void detectAndRevise(WorldSimState state, Atms atms) {
        Map<String, WorldFact> byKey = new TreeMap<>();
        for (WorldFact fact : state.getWorldFacts()) {
            byKey.put(fact.getAtomKey(), fact);
        }
        List<String[]> contradictions = new ArrayList<>();
        for (String key : byKey.keySet()) {
            if (key.startsWith(NEGATION_PREFIX)) {
                String positive = key.substring(NEGATION_PREFIX.length());
                if (byKey.containsKey(positive)) {
                    contradictions.add(new String[]{positive, key});
                }
            }
        }
        for (String[] pair : contradictions) {
            WorldFact claim = byKey.get(pair[0]);
            WorldFact refutation = byKey.get(pair[1]);
            double severity = clamp01(Math.min(claim.getConfidence() + 0.3, refutation.getConfidence()));
            String subject = subjectOf(claim.getAtomKey());
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.CONTRADICTION_DETECTED)
                    .targetId(subject)
                    .severity(severity)
                    .visibility(clamp01(refutation.getConfidence() * 0.6))
                    .payload(Map.of(
                            "factA", claim.getAtomKey(),
                            "factB", refutation.getAtomKey(),
                            "reason", "EVIDENCE_REFUTES_CLAIM"))
                    .build());

            // Hard, confident refutation of a weak claim → debunk cascade.
            if (refutation.getConfidence() >= 0.5 && claim.getValue() <= 0.45) {
                debunkRumorsBehind(state, claim, refutation, atms);
            } else {
                // Soft contradiction: believers grow suspicious of the story.
                bumpBelieverSuspicion(state, claim);
            }
        }
    }

    private void debunkRumorsBehind(WorldSimState state, WorldFact claim, WorldFact refutation,
                                    Atms atms) {
        for (String support : claim.getSupportingFactKeys()) {
            if (!support.startsWith("Rumor(")) {
                continue;
            }
            String rumorId = support.substring("Rumor(".length(), support.length() - 1);
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor == null) {
                continue;
            }
            // ATMS + BeliefReviser retraction cascade: purge solely-dependent conclusions
            // and re-solve MAP inference to downgrade weakened atoms that still have alternate support.
            Set<String> collapsed = new TreeSet<>(atms == null ? Set.of() : atms.retractionImpact(support));
            List<String> weakenedSorted = List.of();
            MapRevisionResult revisionOutcome = runMapBeliefRevision(state, support);
            if (revisionOutcome != null) {
                collapsed.addAll(revisionOutcome.unsupportedAtoms());
                // Respect BeliefReviser's contract: atoms retaining alternative support are
                // weakened via MAP re-inference rather than purged.
                collapsed.removeAll(revisionOutcome.weakenedAtoms());
                weakenedSorted = revisionOutcome.weakenedAtoms().stream()
                        .sorted().limit(8).toList();
                for (WorldFact fact : state.getWorldFacts()) {
                    if (!fact.isObserved() && revisionOutcome.weakenedAtoms().contains(fact.getAtomKey())) {
                        double revisedVal = revisionOutcome.revisedValues().getOrDefault(
                                fact.getAtomKey(), fact.getValue() * 0.5);
                        fact.setValue(clamp01(revisedVal));
                    }
                }
            }
            List<String> collapsedSorted = collapsed.stream().sorted().limit(8).toList();
            if (!collapsed.isEmpty()) {
                state.getWorldFacts().removeIf(fact -> !fact.isObserved()
                        && collapsed.contains(fact.getAtomKey()));
            }
            rumor.setVirality(0.0);
            rumor.setEvidenceQuality(0.0);
            List<String> unsupported = new ArrayList<>();
            for (String agentId : sortedKeys(state.getRumorBeliefs())) {
                RumorBelief belief = state.getRumorBeliefs().get(agentId).get(rumorId);
                if (belief == null || !belief.isHeard()) {
                    continue;
                }
                belief.getOpinion().setDisbelief(
                        clamp01(belief.getOpinion().getDisbelief() + refutation.getConfidence() * 0.6));
                belief.getOpinion().setBelief(
                        clamp01(belief.getOpinion().getBelief() * 0.3));
                belief.getOpinion().setUncertainty(clamp01(1.0
                        - belief.getOpinion().getBelief() - belief.getOpinion().getDisbelief()));
                belief.setState(RumorBelief.State.Skeptic);
                belief.setWillingnessToSpread(0.0);
                belief.syncDerivedScalars();
                unsupported.add(agentId);
            }
            // The wronged subject's public standing partially recovers.
            SimAgent subject = rumor.getSubject() != null
                    ? state.getAgents().get(rumor.getSubject()) : null;
            if (subject != null) {
                subject.getPublicVector().setScandal(
                        clamp01(subject.getPublicVector().getScandal() - rumor.getScandalValue() * 0.4));
            }
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.RUMOR_DEBUNKED)
                    .targetId(rumor.getSubject())
                    .sourceId(rumorId)
                    .severity(clamp01(rumor.getScandalValue()))
                    .visibility(0.5)
                    .payload(Map.of("summary", rumor.getSummary() == null ? rumorId : rumor.getSummary()))
                    .build());
            Map<String, Object> revisionPayload = new LinkedHashMap<>();
            revisionPayload.put("retracted", claim.getAtomKey());
            revisionPayload.put("trigger", refutation.getAtomKey());
            revisionPayload.put("revisedBelievers", unsupported.size());
            revisionPayload.put("unsupportedAtoms", collapsedSorted);
            revisionPayload.put("weakenedAtoms", weakenedSorted);
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.BELIEF_REVISED)
                    .sourceId(rumorId)
                    .severity(clamp01(unsupported.size() / 10.0))
                    .visibility(0.2)
                    .payload(revisionPayload)
                    .build());
        }
    }

    private record MapRevisionResult(
            Set<String> unsupportedAtoms,
            Set<String> weakenedAtoms,
            Map<String, Double> revisedValues) {
    }

    /**
     * Run Kompile's {@link BeliefReviser#retractReviseAndPurge} over the dependency neighborhood
     * of {@code retractedSupport}: builds a compact PSL program over derived facts depending on
     * that support, indexes justifications, retracts the support, purges unsupported inferred atoms,
     * and re-runs MAP inference so weakened atoms get consistent post-retraction soft truth values.
     */
    private MapRevisionResult runMapBeliefRevision(WorldSimState state, String retractedSupport) {
        List<WorldFact> dependents = state.getWorldFacts().stream()
                .filter(f -> !f.isObserved() && f.getAtomKey() != null
                        && supportsOf(f).contains(retractedSupport))
                .sorted(Comparator.comparing(WorldFact::getAtomKey))
                .toList();
        if (dependents.isEmpty()) {
            return null;
        }
        try {
            FactStore factStore = new FactStore();
            InMemoryInferredFactStore inferredStore = new InMemoryInferredFactStore();
            PslProgram preProgram = new PslProgram();
            PslProgram reviseProgram = new PslProgram();
            preProgram.addRule("2.0: Supports(S, D) & ActiveSupport(S) -> Holds(D) ^2");
            preProgram.addRule("0.2: !Holds(D) ^2");
            preProgram.declareClosed("Supports", 2);
            reviseProgram.addRule("2.0: Supports(S, D) & ActiveSupport(S) -> Holds(D) ^2");
            reviseProgram.addRule("0.2: !Holds(D) ^2");
            reviseProgram.declareClosed("Supports", 2);

            Instant deterministicTime = Instant.EPOCH.plusSeconds(Math.max(0, state.getWeek()));
            Map<String, String> holdsKeyToAtom = new LinkedHashMap<>();
            Set<String> seenSupports = new TreeSet<>();
            for (WorldFact dep : dependents) {
                String depId = sanitizePslConst(dep.getAtomKey());
                String holdsKey = PslAtom.ground("Holds", depId).key();
                holdsKeyToAtom.put(holdsKey, dep.getAtomKey());
                preProgram.target("Holds", depId);
                reviseProgram.target("Holds", depId);
                inferredStore.store(InferredFact.of(
                        holdsKey, clamp01(dep.getValue()), List.of(), List.of("tms"), "tms", 1L));
                for (String sup : supportsOf(dep)) {
                    String supId = sanitizePslConst(sup);
                    preProgram.observe("Supports", 1.0, supId, depId);
                    reviseProgram.observe("Supports", 1.0, supId, depId);
                    if (seenSupports.add(supId)) {
                        String activeKey = PslAtom.ground("ActiveSupport", supId).key();
                        factStore.assertFact(Fact.soft(activeKey, 1.0, "tms", deterministicTime));
                    }
                }
            }
            factStore.applyToProgram(preProgram);
            HlMrfMapInference.Result preResult = HlMrfMapInference.solve(preProgram);
            JustificationIndex index = JustificationIndex.build(preResult, factStore);
            String retractedKey = PslAtom.ground("ActiveSupport", sanitizePslConst(retractedSupport)).key();
            BeliefReviser.RevisionOutcome raw = BeliefReviser.retractReviseAndPurge(
                    retractedKey, reviseProgram, factStore, index, inferredStore);

            Set<String> mappedUnsupported = new TreeSet<>();
            for (String k : raw.revision().unsupportedAtoms()) {
                String mapped = holdsKeyToAtom.get(k);
                if (mapped != null) {
                    mappedUnsupported.add(mapped);
                }
            }
            Set<String> mappedWeakened = new TreeSet<>();
            for (String k : raw.revision().weakenedAtoms()) {
                String mapped = holdsKeyToAtom.get(k);
                if (mapped != null) {
                    mappedWeakened.add(mapped);
                }
            }
            Map<String, Double> mappedValues = new LinkedHashMap<>();
            holdsKeyToAtom.forEach((holdsKey, atomKey) -> {
                if (raw.newResult().values().containsKey(holdsKey)) {
                    mappedValues.put(atomKey, raw.newResult().values().get(holdsKey));
                }
            });
            return new MapRevisionResult(mappedUnsupported, mappedWeakened, mappedValues);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String sanitizePslConst(String raw) {
        return raw == null ? "unknown" : raw.replaceAll("[^A-Za-z0-9_]", "_");
    }

    private void bumpBelieverSuspicion(WorldSimState state, WorldFact claim) {
        String subject = subjectOf(claim.getAtomKey());
        for (String support : claim.getSupportingFactKeys()) {
            if (!support.startsWith("Rumor(")) {
                continue;
            }
            String rumorId = support.substring("Rumor(".length(), support.length() - 1);
            for (String agentId : sortedKeys(state.getRumorBeliefs())) {
                RumorBelief belief = state.getRumorBeliefs().get(agentId).get(rumorId);
                if (belief != null && belief.isHeard() && subject != null) {
                    SimAgent believer = state.getAgents().get(agentId);
                    if (believer != null && believer.isActive()) {
                        believer.getNeeds().merge("certainty", 0.03, (a, b) -> clamp01(a + b));
                    }
                }
            }
        }
    }

    /**
     * Facts that are the sole support of another fact become expose/blackmail leverage.
     * The ATMS retraction impact (how many conclusions die if this rumor is retracted) is
     * the principled load measure; the raw support count is kept as a floor.
     */
    private void markLoadBearingFacts(WorldSimState state, Atms atms) {
        Map<String, Integer> supportCounts = new LinkedHashMap<>();
        for (WorldFact fact : state.getWorldFacts()) {
            for (String support : fact.getSupportingFactKeys()) {
                supportCounts.merge(support, 1, Integer::sum);
            }
        }
        String runId = state.getSeed() + ":" + state.getWeek();
        List<WorldFact> additions = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : new TreeMap<>(supportCounts).entrySet()) {
            if (!entry.getKey().startsWith("Rumor(")) {
                continue;
            }
            int retractionImpact = atms == null ? 0 : atms.retractionImpact(entry.getKey()).size();
            int load = Math.max(entry.getValue(), retractionImpact);
            if (load >= 2) {
                additions.add(WorldFact.builder()
                        .atomKey("LoadBearing(" + entry.getKey() + ")")
                        .value(clamp01(load / 4.0))
                        .confidence(0.7)
                        .supportingFactKeys(List.of(entry.getKey()))
                        .supportingRuleIds(List.of("tms.loadBearing"))
                        .runId(runId)
                        .week(state.getWeek())
                        .build());
            }
        }
        state.getWorldFacts().addAll(additions);
    }

    // ------------------------------------------------------------------

    /**
     * Derivation tree for any world fact as nested JSON-friendly maps:
     * {atomKey, title, value, confidence, rule, children[]} — the "Why?" payload.
     */
    public Map<String, Object> explain(WorldSimState state, String atomKey) {
        Map<String, WorldFact> byKey = new TreeMap<>();
        for (WorldFact fact : state.getWorldFacts()) {
            byKey.put(fact.getAtomKey(), fact);
        }
        // How far back a justification is worth following is the same decay question as
        // how far anything else in the graph travels: each rule between here and a premise
        // costs a share of the chain, and the walk ends when what is left is under the
        // floor. A well-supported conclusion is therefore traced further back than a shaky
        // one, and no number of rules is fixed in advance.
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        Chain chain = new Chain(settings.getPropagationHopDecay(),
                settings.getAttributionConfidenceFloor());
        Map<String, Object> explanation = explainNode(state, byKey, atomKey, 1.0, chain,
                new LinkedHashSet<>());
        ReasoningTrace trace = ReasoningTrace.of(
                traceStep(byKey, atomKey, 1.0, chain, new LinkedHashSet<>()));
        List<ReasoningTraceGapAnalyzer.TraceGap> gaps = ReasoningTraceGapAnalyzer.traceGaps(trace);
        explanation.put("reasoningTrace", tracePayload(trace));
        explanation.put("reasoningTraceContext", ReasoningTraceRenderer.toLlmContext(trace, 24));
        explanation.put("traceGaps", gaps.stream().map(this::gapPayload).toList());
        explanation.put("verificationQuestions", gaps.stream()
                .map(ReasoningTraceGapAnalyzer.TraceGap::question)
                .filter(question -> question != null && !question.isBlank())
                .distinct()
                .toList());
        return explanation;
    }

    /**
     * How much of a justification chain survives one more rule, and how little is worth
     * following. The strength carried into a step, not a step count, decides where a
     * derivation tree stops.
     */
    private record Chain(double decayPerHop, double floor) {

        /** What reaches the premises of a fact this far along, once this rule takes its share. */
        double onward(double strength, double confidence) {
            return strength * clamp01(decayPerHop) * clamp01(confidence);
        }

        boolean worthFollowing(double strength) {
            return strength >= floor;
        }
    }

    private Map<String, Object> explainNode(WorldSimState state, Map<String, WorldFact> byKey,
                                            String atomKey, double strength, Chain chain,
                                            Set<String> path) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("atomKey", atomKey);
        node.put("title", humanize(state, atomKey));
        WorldFact fact = byKey.get(atomKey);
        if (fact == null || !path.add(atomKey)) {
            node.put("observedLeaf", true);
            return node;
        }
        try {
            node.put("value", fact.getValue());
            node.put("confidence", fact.getConfidence());
            List<String> ruleIds = fact.getSupportingRuleIds() == null
                    ? List.of() : fact.getSupportingRuleIds();
            node.put("rule", ruleIds.isEmpty() ? null : ruleIds.get(0));
            List<Map<String, Object>> children = new ArrayList<>();
            double onward = chain.onward(strength, fact.getConfidence());
            if (chain.worthFollowing(onward)) {
                List<String> supports = fact.getSupportingFactKeys() == null
                        ? List.of() : fact.getSupportingFactKeys();
                for (String support : supports) {
                    children.add(explainNode(state, byKey, support, onward, chain, path));
                }
            }
            node.put("children", children);
            return node;
        } finally {
            path.remove(atomKey);
        }
    }

    private ReasoningTrace.Step traceStep(Map<String, WorldFact> byKey, String atomKey,
                                          double strength, Chain chain, Set<String> path) {
        WorldFact fact = byKey.get(atomKey);
        if (fact == null) {
            return ReasoningTrace.Step.assumption(atomKey, 0.0);
        }
        double confidence = clamp01(fact.getConfidence());
        double onward = chain.onward(strength, confidence);
        if (!chain.worthFollowing(onward)) {
            return ReasoningTrace.Step.fact(atomKey, confidence, "chain too faint to follow");
        }
        if (!path.add(atomKey)) {
            return ReasoningTrace.Step.fact(atomKey, confidence, "cycle detected");
        }
        try {
            List<String> supports = fact.getSupportingFactKeys() == null
                    ? List.of() : fact.getSupportingFactKeys().stream()
                    .filter(support -> support != null && !support.isBlank())
                    .toList();
            if (supports.isEmpty()) {
                return ReasoningTrace.Step.fact(atomKey, confidence, sourceFor(fact));
            }
            List<ReasoningTrace.Step> premises = supports.stream()
                    .map(support -> traceStep(byKey, support, onward, chain, path))
                    .toList();
            return ReasoningTrace.Step.derived(ReasoningTrace.StepKind.RULE,
                    atomKey, operationFor(fact), confidence, premises);
        } finally {
            path.remove(atomKey);
        }
    }

    private String sourceFor(WorldFact fact) {
        if (fact.isObserved()) {
            return "observed evidence";
        }
        if (fact.getRunId() != null && !fact.getRunId().isBlank()) {
            return fact.getRunId();
        }
        return "world fact store";
    }

    private String operationFor(WorldFact fact) {
        if (fact.getSupportingRuleIds() != null && !fact.getSupportingRuleIds().isEmpty()) {
            return String.join(", ", fact.getSupportingRuleIds());
        }
        return fact.isObserved() ? "observed evidence" : "derived support";
    }

    private Map<String, Object> tracePayload(ReasoningTrace trace) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("size", trace.size());
        payload.put("depth", trace.depth());
        payload.put("conclusion", trace.conclusion().conclusion());
        payload.put("tree", stepPayload(trace.conclusion()));
        payload.put("leaves", trace.leaves().stream()
                .map(ReasoningTrace.Step::conclusion)
                .distinct()
                .toList());
        payload.put("attributionIndex", ReasoningTraceRenderer.attributionIndex(trace).stream()
                .map(this::attributionPayload)
                .toList());
        return payload;
    }

    private Map<String, Object> stepPayload(ReasoningTrace.Step step) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("kind", step.kind().name());
        payload.put("conclusion", step.conclusion());
        payload.put("operation", step.operation());
        payload.put("confidence", step.confidence());
        payload.put("source", step.source());
        payload.put("premises", step.premises().stream().map(this::stepPayload).toList());
        return payload;
    }

    private Map<String, Object> attributionPayload(ReasoningTraceRenderer.AttributionStep step) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stepId", step.stepId());
        payload.put("kind", step.kind());
        payload.put("conclusion", step.conclusion());
        payload.put("operation", step.operation());
        payload.put("confidence", step.confidence());
        payload.put("source", step.source());
        return payload;
    }

    private Map<String, Object> gapPayload(ReasoningTraceGapAnalyzer.TraceGap gap) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("gapType", gap.gapType());
        payload.put("severity", gap.severity());
        payload.put("question", gap.question());
        payload.put("reason", gap.reason());
        payload.put("relatedStepIds", gap.relatedStepIds());
        return payload;
    }

    private String humanize(WorldSimState state, String atomKey) {
        String result = atomKey;
        int open = atomKey.indexOf('(');
        if (open > 0 && atomKey.endsWith(")")) {
            String predicate = atomKey.substring(0, open).replace('_', ' ');
            String[] args = atomKey.substring(open + 1, atomKey.length() - 1).split(",");
            StringBuilder names = new StringBuilder();
            for (String arg : args) {
                SimAgent agent = state.getAgents().get(arg.trim());
                var faction = state.getFactions().get(arg.trim());
                var rumor = state.getRumors().get(arg.trim());
                String name = agent != null ? agent.getName()
                        : faction != null ? faction.getName()
                        : rumor != null && rumor.getSummary() != null ? rumor.getSummary()
                        : arg.trim();
                if (names.length() > 0) {
                    names.append(", ");
                }
                names.append(name);
            }
            result = predicate + ": " + names;
        }
        return result;
    }

    private String subjectOf(String atomKey) {
        int open = atomKey.indexOf('(');
        if (open > 0 && atomKey.endsWith(")")) {
            String inside = atomKey.substring(open + 1, atomKey.length() - 1);
            return inside.split(",")[0].trim();
        }
        return null;
    }

    private String refutedClaimFor(String incidentType) {
        if (incidentType == null) {
            return null;
        }
        // Public, verifiable incidents that put the lie to circulating claims.
        if (incidentType.contains("Rescue") || incidentType.contains("Charity")) {
            return Rumor.ClaimType.cowardice.name();
        }
        if (incidentType.contains("Audit") || incidentType.contains("Proclamation")) {
            return Rumor.ClaimType.financial_disgrace.name();
        }
        if (incidentType.contains("Arrest")) {
            return Rumor.ClaimType.planted_falsehood.name();
        }
        return null;
    }

    private static <T> List<String> sortedKeys(Map<String, T> map) {
        return map == null ? List.of() : map.keySet().stream().sorted().toList();
    }
}
