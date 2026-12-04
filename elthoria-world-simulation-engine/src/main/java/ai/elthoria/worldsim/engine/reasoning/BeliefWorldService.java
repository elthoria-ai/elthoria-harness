package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.bayesian.BayesianNetwork;
import ai.kompile.graph.reasoning.bayesian.BayesianNode;
import ai.kompile.graph.reasoning.bayesian.Factor;
import ai.kompile.graph.reasoning.bayesian.MostRelevantExplanation;
import ai.kompile.graph.reasoning.bayesian.NoisyOrCpt;
import ai.kompile.graph.reasoning.bayesian.VariableElimination;
import ai.kompile.graph.reasoning.bayesian.WeightOfEvidence;
import ai.kompile.graph.reasoning.confidence.Opinion;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.subgraph.SubgraphMaterializer;
import ai.kompile.graph.reasoning.subgraph.SubgraphSpec;
import ai.kompile.graph.reasoning.subgraph.SubgraphView;
import ai.kompile.graph.reasoning.tms.ProbabilisticContradictionDetector;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Subjective belief worlds + NPC theory of mind.
 *
 * Beliefs: every RumorBelief / SecretKnowledge carries a subjective-logic opinion; this
 * service reconciles them each tick through the kompile Opinion algebra (fusion residue,
 * conflict detection) and turns high-conflict opinions into visible NPC doubt.
 *
 * Theory of mind: tier-A planners get per-target posteriors ("would they betray me?",
 * "do they know the secret?") inferred ONLY from what the NPC itself knows — its own
 * relationship row, its heard rumors, its secret knowledge — never from omniscient state.
 * Posterior mutual-exclusion conflicts (via ProbabilisticContradictionDetector) push the
 * NPC's certainty need up, which the policy layer already converts into information-seeking.
 */
@Component
public class BeliefWorldService {

    public void reconcileBeliefs(WorldSimState state) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        for (String agentId : sortedKeys(state.getRumorBeliefs())) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive()) {
                continue;
            }
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(agentId);
            int conflicted = 0;
            for (String rumorId : sortedKeys(beliefs)) {
                RumorBelief belief = beliefs.get(rumorId);
                if (!belief.isHeard()) {
                    continue;
                }
                Opinion opinion = toLibrary(belief.getOpinion());
                // Age uncertainty back in slowly: unrefreshed beliefs soften.
                Opinion aged = new Opinion(
                        clamp01(opinion.belief() * 0.99),
                        clamp01(opinion.disbelief() * 0.99),
                        clamp01(1.0 - opinion.belief() * 0.99 - opinion.disbelief() * 0.99),
                        opinion.baseRate());
                belief.setOpinion(fromLibrary(aged));
                belief.syncDerivedScalars();
                if (aged.isConflicted(settings.getOpinionConflictThreshold())) {
                    conflicted++;
                }
                // Belief states follow the opinion.
                double expectation = aged.expectation();
                if (belief.getState() != RumorBelief.State.Ignorant) {
                    if (expectation < 0.3) {
                        belief.setState(RumorBelief.State.Skeptic);
                        belief.setWillingnessToSpread(clamp01(belief.getWillingnessToSpread() * 0.6));
                    } else if (belief.getWillingnessToSpread() > 0.45) {
                        belief.setState(RumorBelief.State.Spreader);
                    }
                }
            }
            if (conflicted > 0) {
                // Doubt: conflicting testimony raises the need to know for sure.
                agent.getNeeds().merge("certainty", conflicted * 0.04, (a, b) -> clamp01(a + b));
                agent.getNeeds().merge("stress", conflicted * 0.02, (a, b) -> clamp01(a + b));
            }
        }
    }

    /** Trust-discounted fusion of a told opinion into the listener's current opinion. */
    public SimOpinion hearFrom(SimOpinion current, SimOpinion told, double trust) {
        Opinion fused = toLibrary(current).cumulativeFuse(toLibrary(told).discount(clamp01(trust)));
        return fromLibrary(fused);
    }

    public SimOpinion fromEvidence(double quality, double evidenceBase) {
        return fromLibrary(Opinion.fromSoftTruth(clamp01(quality), Math.max(1L, (long) evidenceBase)));
    }

    /**
     * Theory-of-mind pass: per capped tier-A planner, materialize a strictly non-omniscient
     * epistemic ego-subgraph via {@link SubgraphMaterializer}, build a multi-hop Noisy-OR
     * {@link BayesianNetwork} (SSBN-style) per reachable target, infer posteriors via exact
     * {@link VariableElimination}, run {@link MostRelevantExplanation} / {@link WeightOfEvidence}
     * for high-suspicion targets, and convert posterior contradictions into doubt.
     */
    public void inferTheoriesOfMind(WorldSimState state) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        if (!settings.isMebnEnabled()) {
            return;
        }
        int budget = settings.getMaxSsbnPerWeek();
        int radius = Math.max(1, settings.getSsbnRadius());
        for (String agentId : state.sortedAgentIds()) {
            if (budget <= 0) {
                break;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getTier() != ActorTier.A
                    || agent.getRole() == ai.elthoria.worldsim.model.AgentRole.PARTY) {
                continue;
            }
            budget--;
            Map<String, Double> posteriors = new TreeMap<>();
            Map<String, Map<String, String>> meta = new LinkedHashMap<>();

            SubgraphView ego = materializeEpistemicSubgraph(state, agentId, radius);
            Set<String> targetSet = new TreeSet<>();
            var row = state.getRelationships().getOrDefault(agentId, Map.of());
            targetSet.addAll(row.keySet());
            for (GraphEntity entity : ego.graph().entities()) {
                if ("agent".equals(entity.type()) && !agentId.equals(entity.id())) {
                    targetSet.add(entity.id());
                }
            }

            List<String> targets = targetSet.stream().limit((long) radius * 3).toList();
            for (String targetId : targets) {
                SimAgent target = state.getAgents().get(targetId);
                if (target == null) {
                    continue;
                }
                EpistemicInferenceResult inferred = inferTargetEpistemicNetwork(state, agentId, targetId, ego);
                String betrayKey = "WillBetray(" + targetId + ")";
                String loyalKey = "IsLoyal(" + targetId + ")";
                posteriors.put(betrayKey, inferred.betrayPosterior());
                posteriors.put(loyalKey, inferred.loyalPosterior());
                meta.put(betrayKey, Map.of("entityId", targetId, "exclusiveGroup",
                        "loyalty." + targetId, "rvName", "Loyalty"));
                meta.put(loyalKey, Map.of("entityId", targetId, "exclusiveGroup",
                        "loyalty." + targetId, "rvName", "Loyalty"));
            }
            agent.setLastPosteriors(posteriors);

            var contradictions = ProbabilisticContradictionDetector.detect(posteriors, meta);
            if (!contradictions.isEmpty()) {
                agent.getNeeds().merge("certainty", contradictions.size() * 0.05,
                        (a, b) -> clamp01(a + b));
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.CONTRADICTION_DETECTED)
                        .actorId(agentId)
                        .targetId(contradictions.get(0).entityId())
                        .severity(clamp01(contradictions.get(0).jointConflict()))
                        .visibility(0.05)
                        .payload(Map.of(
                                "factA", contradictions.get(0).variableA(),
                                "factB", contradictions.get(0).variableB(),
                                "reason", contradictions.get(0).reason()))
                        .build());
            }
        }
    }

    /**
     * Build the actor's strictly non-omniscient epistemic subgraph via Kompile's
     * {@link SubgraphMaterializer}: contains only relationships, rumors, secrets, and
     * shared-faction contacts the actor actually knows about.
     */
    public SubgraphView materializeEpistemicSubgraph(WorldSimState state, String agentId, int radius) {
        UnifiedGraph epistemic = new UnifiedGraph();
        epistemic.addEntity(GraphEntity.builder(agentId).type("agent").label(agentId).build());

        Set<String> knownAgents = new TreeSet<>();
        knownAgents.add(agentId);

        Map<String, RelationshipVector> ownRow = state.getRelationships().getOrDefault(agentId, Map.of());
        for (String targetId : new TreeSet<>(ownRow.keySet())) {
            RelationshipVector vec = ownRow.get(targetId);
            if (vec == null || !state.getAgents().containsKey(targetId)) {
                continue;
            }
            knownAgents.add(targetId);
            epistemic.addEntity(GraphEntity.builder(targetId).type("agent").label(targetId).build());
            double weight = clamp01(Math.max(vec.getSuspicion(), Math.max(vec.getTrust(), vec.getObligation())));
            epistemic.addRelation(GraphRelation.builder("rel:" + agentId + "->" + targetId, agentId, targetId)
                    .type("knows_relationship")
                    .weight(Math.max(0.1, weight))
                    .confidence(0.9)
                    .build());
        }

        // Heard rumors only
        Map<String, RumorBelief> myBeliefs = state.getRumorBeliefs().getOrDefault(agentId, Map.of());
        for (String rumorId : new TreeSet<>(myBeliefs.keySet())) {
            RumorBelief belief = myBeliefs.get(rumorId);
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor == null || belief == null || !belief.isHeard() || rumor.getSubject() == null) {
                continue;
            }
            String subjectId = rumor.getSubject();
            if (state.getAgents().containsKey(subjectId)) {
                knownAgents.add(subjectId);
                epistemic.addEntity(GraphEntity.builder(subjectId).type("agent").label(subjectId).build());
            }
            String rumorNode = "rumor:" + rumorId;
            epistemic.addEntity(GraphEntity.builder(rumorNode).type("rumor").label(rumorId).build());
            double exp = clamp01(belief.getOpinion().expectation());
            epistemic.addRelation(GraphRelation.builder("heard:" + agentId + "->" + rumorId, agentId, rumorNode)
                    .type("heard_rumor").weight(Math.max(0.05, exp)).confidence(clamp01(1.0 - belief.getOpinion().getUncertainty())).build());
            if (epistemic.containsEntity(subjectId)) {
                epistemic.addRelation(GraphRelation.builder("about:" + rumorId + "->" + subjectId, rumorNode, subjectId)
                        .type("rumor_about").weight(Math.max(0.05, exp)).confidence(clamp01(rumor.getEvidenceQuality())).build());
            }
        }

        // Known secrets only
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            boolean holder = secret.getHolderIds().contains(agentId);
            SecretKnowledge knowledge = secret.getKnownBy().get(agentId);
            double awareness = holder ? 1.0 : knowledge == null ? 0.0 : clamp01(knowledge.getOpinion().expectation());
            if (awareness < 0.15) {
                continue;
            }
            String secretNode = "secret:" + secretId;
            epistemic.addEntity(GraphEntity.builder(secretNode).type("secret").label(secretId).build());
            epistemic.addRelation(GraphRelation.builder("knows_sec:" + agentId + "->" + secretId, agentId, secretNode)
                    .type("knows_secret").weight(awareness).confidence(awareness).build());
            for (String subj : secret.getSubjectIds().stream().sorted().toList()) {
                if (state.getAgents().containsKey(subj)) {
                    knownAgents.add(subj);
                    epistemic.addEntity(GraphEntity.builder(subj).type("agent").label(subj).build());
                    epistemic.addRelation(GraphRelation.builder("sec_subj:" + secretId + "->" + subj, secretNode, subj)
                            .type("secret_about").weight(clamp01(secret.getStakes())).confidence(awareness).build());
                }
            }
        }

        // Second-hop social ties ONLY among already-known agents who share a faction or trusted contact
        SimAgent self = state.getAgents().get(agentId);
        Set<String> selfFactions = self != null ? new TreeSet<>(self.getFactionIds()) : Set.of();
        for (String intermediaryId : new ArrayList<>(knownAgents)) {
            if (agentId.equals(intermediaryId)) {
                continue;
            }
            SimAgent intermediary = state.getAgents().get(intermediaryId);
            if (intermediary == null) {
                continue;
            }
            boolean observableContact = intermediary.getFactionIds().stream().anyMatch(selfFactions::contains)
                    || (ownRow.containsKey(intermediaryId) && ownRow.get(intermediaryId).getTrust() > 0.55);
            if (!observableContact) {
                continue;
            }
            Map<String, RelationshipVector> hopRow = state.getRelationships().getOrDefault(intermediaryId, Map.of());
            for (String secondId : new TreeSet<>(hopRow.keySet())) {
                if (agentId.equals(secondId) || !state.getAgents().containsKey(secondId)) {
                    continue;
                }
                RelationshipVector hopVec = hopRow.get(secondId);
                if (hopVec == null) {
                    continue;
                }
                double tieStrength = clamp01(Math.max(hopVec.getTrust(), Math.max(hopVec.getObligation(), hopVec.getSuspicion())));
                if (tieStrength < 0.45) {
                    continue;
                }
                epistemic.addEntity(GraphEntity.builder(secondId).type("agent").label(secondId).build());
                epistemic.addRelation(GraphRelation.builder("hop:" + intermediaryId + "->" + secondId, intermediaryId, secondId)
                        .type("second_hop_tie").weight(tieStrength).confidence(0.65).build());
            }
        }

        SubgraphSpec spec = SubgraphSpec.builder()
                .seedId(agentId)
                .radius(Math.max(1, radius))
                .maxNodes(48)
                .build();
        return SubgraphMaterializer.INSTANCE.materialize(epistemic, spec);
    }

    /**
     * Build a multi-hop Noisy-OR Bayesian network (SSBN) capturing only what {@code agentId}
     * knows about {@code targetId}, then run exact {@link VariableElimination},
     * {@link MostRelevantExplanation}, and {@link WeightOfEvidence}.
     */
    public EpistemicInferenceResult inferTargetEpistemicNetwork(WorldSimState state,
                                                                String agentId,
                                                                String targetId,
                                                                SubgraphView ego) {
        BayesianNetwork network = buildEpistemicNetwork(state, agentId, targetId, ego);
        Factor betrayFactor = VariableElimination.query(network, "WillBetray", Map.of());
        Factor loyalFactor = VariableElimination.query(network, "IsLoyal", Map.of());
        double betray = clamp01(betrayFactor.getValue(1));
        double loyal = clamp01(loyalFactor.getValue(1));

        List<String> mreDrivers = List.of();
        List<String> topWoeDrivers = List.of();
        if (betray > 0.55) {
            MostRelevantExplanation.MreResult mre = MostRelevantExplanation.explain(
                    network, Map.of("WillBetray", 1), null, 2, 1e-4);
            mreDrivers = mre.assignment().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(e -> e.getKey() + "=" + e.getValue())
                    .toList();
            Map<String, Integer> activeCauses = new LinkedHashMap<>();
            for (String var : mre.assignment().keySet()) {
                if (!"WillBetray".equals(var) && !"IsLoyal".equals(var)) {
                    activeCauses.put(var, mre.assignment().get(var));
                }
            }
            if (!activeCauses.isEmpty()) {
                topWoeDrivers = WeightOfEvidence.decompose(network, "WillBetray", 1, activeCauses).stream()
                        .map(fw -> fw.findingVar() + ":" + String.format(java.util.Locale.ROOT, "%.2f", fw.weightNats()))
                        .toList();
            }
        }
        return new EpistemicInferenceResult(network, betray, loyal, mreDrivers, topWoeDrivers);
    }

    /**
     * Construct a multi-hop Bayesian network for {@code agentId}'s epistemic view of
     * {@code targetId}. Used by both ToM inference and Bayesian VoI/Sensitivity analysis.
     */
    public BayesianNetwork buildEpistemicNetwork(WorldSimState state, String agentId,
                                                 String targetId, SubgraphView ego) {
        BayesianNetwork network = new BayesianNetwork();
        RelationshipVector vec = state.relationship(agentId, targetId);
        double directSuspicion = vec != null ? clamp01(vec.getSuspicion()) : 0.15;
        double directTrust = vec != null ? clamp01(vec.getTrust()) : 0.35;
        double directObligation = vec != null ? clamp01(vec.getObligation()) : 0.0;
        double distrustPrior = clamp01((0.5 - directTrust) * 1.2);

        // Heard rumors about target (agent's own beliefs only)
        double heardTreason = 0.0;
        double heardVirtue = 0.0;
        Map<String, RumorBelief> myBeliefs = state.getRumorBeliefs().getOrDefault(agentId, Map.of());
        for (String rumorId : new TreeSet<>(myBeliefs.keySet())) {
            Rumor rumor = state.getRumors().get(rumorId);
            RumorBelief belief = myBeliefs.get(rumorId);
            if (rumor == null || belief == null || !belief.isHeard() || !targetId.equals(rumor.getSubject())) {
                continue;
            }
            double expectation = clamp01(belief.getOpinion().expectation());
            if (rumor.getClaimType() == Rumor.ClaimType.treason
                    || rumor.getClaimType() == Rumor.ClaimType.double_agent
                    || rumor.getClaimType() == Rumor.ClaimType.spy_leak) {
                heardTreason = Math.max(heardTreason, expectation);
            } else if (rumor.getClaimType() == Rumor.ClaimType.virtue) {
                heardVirtue = Math.max(heardVirtue, expectation);
            }
        }

        // Known secrets implicating target
        double secretRisk = 0.0;
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            if (!secret.getSubjectIds().contains(targetId)) {
                continue;
            }
            boolean holder = secret.getHolderIds().contains(agentId);
            SecretKnowledge know = secret.getKnownBy().get(agentId);
            double awareness = holder ? 1.0 : know == null ? 0.0 : clamp01(know.getOpinion().expectation());
            if (awareness > 0.2) {
                secretRisk = Math.max(secretRisk, clamp01(awareness * secret.getStakes()));
            }
        }

        // Multi-hop intermediary compromise: does target have a strong tie to an enemy/suspect
        // that agentId knows about inside its ego-subgraph?
        double intermediaryHostility = 0.0;
        double targetIntermediaryTie = 0.0;
        if (ego != null) {
            Map<String, RelationshipVector> ownRow = state.getRelationships().getOrDefault(agentId, Map.of());
            for (String intermediaryId : new TreeSet<>(ownRow.keySet())) {
                if (intermediaryId.equals(agentId) || intermediaryId.equals(targetId)) {
                    continue;
                }
                if (!ego.graph().containsEntity(intermediaryId)) {
                    continue;
                }
                RelationshipVector selfToInter = ownRow.get(intermediaryId);
                RelationshipVector targetToInter = state.relationship(targetId, intermediaryId);
                RelationshipVector interToTarget = state.relationship(intermediaryId, targetId);
                double enemySignal = selfToInter == null ? 0.0
                        : clamp01(Math.max(selfToInter.getSuspicion(), 1.0 - selfToInter.getTrust()) * 0.8);
                double bond = 0.0;
                if (targetToInter != null) {
                    bond = Math.max(bond, Math.max(targetToInter.getTrust(), targetToInter.getObligation()));
                }
                if (interToTarget != null) {
                    bond = Math.max(bond, Math.max(interToTarget.getTrust(), interToTarget.getObligation()));
                }
                if (enemySignal > 0.45 && bond > 0.45) {
                    intermediaryHostility = Math.max(intermediaryHostility, enemySignal);
                    targetIntermediaryTie = Math.max(targetIntermediaryTie, clamp01(bond));
                }
            }
        }

        // Root prior nodes
        addPriorNode(network, "DirectSuspicion", directSuspicion);
        addPriorNode(network, "HeardTreason", heardTreason);
        addPriorNode(network, "Distrust", distrustPrior);
        addPriorNode(network, "SecretExposure", secretRisk);
        addPriorNode(network, "HostileIntermediary", intermediaryHostility);

        // Intermediate multi-hop node: CompromisedByIntermediary <- HostileIntermediary
        BayesianNode compromised = new BayesianNode("CompromisedByIntermediary",
                "CompromisedByIntermediary", "CompromisedByIntermediary");
        network.addNode(compromised);
        network.addEdge("HostileIntermediary", "CompromisedByIntermediary");
        compromised.setCpt(NoisyOrCpt.buildCpt("CompromisedByIntermediary",
                List.of("HostileIntermediary"),
                new double[]{clamp01(targetIntermediaryTie * 0.75)},
                0.02));

        // Hypothesis node: WillBetray
        List<String> betrayParents = List.of(
                "DirectSuspicion", "HeardTreason", "Distrust", "SecretExposure", "CompromisedByIntermediary");
        double[] betrayStrengths = new double[]{0.70, 0.80, 0.55, 0.60, 0.65};
        BayesianNode willBetray = new BayesianNode("WillBetray", "WillBetray", "WillBetray");
        network.addNode(willBetray);
        for (String parent : betrayParents) {
            network.addEdge(parent, "WillBetray");
        }
        willBetray.setCpt(NoisyOrCpt.buildCpt("WillBetray", betrayParents, betrayStrengths, NoisyOrCpt.DEFAULT_LEAK));

        // Loyalty hypothesis branch
        addPriorNode(network, "DirectTrust", directTrust);
        addPriorNode(network, "HeardVirtue", heardVirtue);
        addPriorNode(network, "Obligation", directObligation);
        List<String> loyalParents = List.of("DirectTrust", "HeardVirtue", "Obligation");
        double[] loyalStrengths = new double[]{0.70, 0.50, 0.45};
        BayesianNode isLoyal = new BayesianNode("IsLoyal", "IsLoyal", "IsLoyal");
        network.addNode(isLoyal);
        for (String parent : loyalParents) {
            network.addEdge(parent, "IsLoyal");
        }
        isLoyal.setCpt(NoisyOrCpt.buildCpt("IsLoyal", loyalParents, loyalStrengths, NoisyOrCpt.DEFAULT_LEAK));

        return network;
    }

    private static void addPriorNode(BayesianNetwork network, String name, double prior) {
        BayesianNode node = new BayesianNode(name, name, name);
        node.setCpt(NoisyOrCpt.buildPrior(name, clamp01(prior)));
        network.addNode(node);
    }

    public record EpistemicInferenceResult(
            BayesianNetwork network,
            double betrayPosterior,
            double loyalPosterior,
            List<String> mreDrivers,
            List<String> topWoeDrivers) {
    }

    // ------------------------------------------------------------------

    static Opinion toLibrary(SimOpinion opinion) {
        double belief = clamp01(opinion.getBelief());
        double disbelief = clamp01(opinion.getDisbelief());
        double uncertainty = clamp01(1.0 - belief - disbelief);
        return new Opinion(belief, disbelief, uncertainty, clamp01(opinion.getBaseRate()));
    }

    static SimOpinion fromLibrary(Opinion opinion) {
        return SimOpinion.of(opinion.belief(), opinion.disbelief(),
                opinion.uncertainty(), opinion.baseRate());
    }

    private static <T> List<String> sortedKeys(Map<String, T> map) {
        return map == null ? List.of() : map.keySet().stream().sorted().toList();
    }
}
