package ai.elthoria.worldsim.engine.policy;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.GeneticSearchResult;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProfile;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimSolver;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.argument.AdjudicatedVerdict;
import ai.kompile.graph.reasoning.argument.AdjudicatorConfig;
import ai.kompile.graph.reasoning.argument.ArgKind;
import ai.kompile.graph.reasoning.argument.EvidenceItem;
import ai.kompile.graph.reasoning.argument.Qbaf;
import ai.kompile.graph.reasoning.argument.QeSemantics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Weekly plan arbitration for one agent: independent solver proposals are scored with
 * PolicyScoringSettings weights, weak ones suppressed, and the strongest selected.
 * Port of policyCollisionSearch.ts with the StorytellerDirector proposal replaced by
 * QuestNarrative (party-quest alignment) to preserve four-way solver variety.
 */
public final class PolicyCollisionSearch {

    private static final String MODULE = "sim.search.policy";
    private static final double SUPPRESSION_FLOOR = 0.18;

    private PolicyCollisionSearch() {
    }

    public static PolicyArbitration arbitrate(WorldSimState state, SimAgent agent,
                                              SimRng rng, double pressure) {
        PolicyProfile profile = PolicyProfiles.forAgent(state, agent);
        double chaos = PolicyProfiles.chaosFactor(state, profile,
                rng.rollFloat(MODULE, agent.getId(), "chaos"));

        AgentGoal goal = topGoal(agent);
        if (goal == null) {
            return ambient(state, agent, profile, chaos);
        }

        List<PlanGene> previousPlan = agent.getLastArbitration() != null
                ? selectedGenes(agent.getLastArbitration()) : List.of();

        List<PolicyProposal> proposals = new ArrayList<>();
        proposals.add(utilityProposal(state, agent, goal, profile, previousPlan));
        proposals.add(goapProposal(state, agent, goal, profile, previousPlan));
        proposals.add(influenceProposal(state, agent, goal, profile, previousPlan));
        proposals.add(questNarrativeProposal(state, agent, goal, profile));
        if (GeneticPlanSearch.shouldUse(agent, goal, pressure)) {
            proposals.add(geneticProposal(state, agent, goal, profile, rng, pressure, previousPlan));
        }

        GameSettings.Policy weights = state.getGameSettings().getSearch().getPolicy();
        for (PolicyProposal proposal : proposals) {
            scoreProposal(state, agent, proposal, profile, weights, chaos, previousPlan);
        }

        proposals.sort(Comparator.comparingDouble((PolicyProposal p) -> -p.getScores().getTotal())
                .thenComparing(PolicyProposal::getProposalId));

        List<PolicyArbitration.Suppression> suppressed = new ArrayList<>();
        List<PolicyProposal> surviving = new ArrayList<>();
        for (PolicyProposal proposal : proposals) {
            String reason = suppressionReason(proposal, profile);
            if (reason != null && surviving.size() >= 1) {
                suppressed.add(PolicyArbitration.Suppression.builder()
                        .proposalId(proposal.getProposalId())
                        .solver(proposal.getSolver())
                        .reason(reason)
                        .total(proposal.getScores().getTotal())
                        .build());
            } else {
                surviving.add(proposal);
            }
        }

        PolicyProposal selected = surviving.get(0);
        selected.setAccepted(true);

        List<String> rationale = new ArrayList<>();
        rationale.add("selected=" + selected.getSolver());
        rationale.add("total=" + String.format(java.util.Locale.ROOT, "%.3f", selected.getScores().getTotal()));
        rationale.add("chaos=" + String.format(java.util.Locale.ROOT, "%.2f", chaos));
        rationale.addAll(selected.getRationale());

        return PolicyArbitration.builder()
                .arbitrationId("arb." + agent.getId() + ".w" + state.getWeek())
                .actorId(agent.getId())
                .week(state.getWeek())
                .chaosFactor(chaos)
                .counterweight(state.getDifficultyTuning().getCounterweight())
                .policyProfile(profile)
                .proposals(proposals)
                .suppressed(suppressed)
                .selectedProposalId(selected.getProposalId())
                .selectedGoalId(selected.getGoalId())
                .selectedSolver(selected.getSolver())
                .rationale(rationale)
                .build();
    }

    /** Ambient arbitration for tier-C agents or agents with no goals. */
    public static PolicyArbitration ambient(WorldSimState state, SimAgent agent,
                                            PolicyProfile profile, double chaos) {
        return PolicyArbitration.builder()
                .arbitrationId("arb." + agent.getId() + ".w" + state.getWeek())
                .actorId(agent.getId())
                .week(state.getWeek())
                .chaosFactor(chaos)
                .counterweight(state.getDifficultyTuning().getCounterweight())
                .policyProfile(profile)
                .selectedSolver(SimSolver.AMBIENT_REACTION)
                .selectedGoalId(null)
                .rationale(List.of("ambient"))
                .build();
    }

    public static List<PlanGene> selectedGenes(PolicyArbitration arbitration) {
        if (arbitration == null || arbitration.getSelectedProposalId() == null) {
            return List.of();
        }
        return arbitration.getProposals().stream()
                .filter(p -> arbitration.getSelectedProposalId().equals(p.getProposalId()))
                .findFirst()
                .map(PolicyProposal::getActionSequence)
                .orElse(List.of());
    }

    // ------------------------------------------------------------------

    private static AgentGoal topGoal(SimAgent agent) {
        return agent.getGoals().stream()
                .max(Comparator.comparingDouble(AgentGoal::getPriority)
                        .thenComparing(g -> g.getGoalId() == null ? "" : g.getGoalId(),
                                Comparator.reverseOrder()))
                .orElse(null);
    }

    private static PolicyProposal utilityProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                                  PolicyProfile profile, List<PlanGene> previousPlan) {
        Map<PlanGene, Double> weights = GeneticPlanSearch.geneWeights(state, agent, goal, profile);
        List<PlanGene> genes = weights.entrySet().stream()
                .sorted(Map.Entry.<PlanGene, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry::getKey))
                .limit(2)
                .map(Map.Entry::getKey)
                .toList();
        return baseProposal(state, agent, goal, SimSolver.UTILITY_POLICY, genes,
                List.of("greedy top-weight genes"));
    }

    private static PolicyProposal goapProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                               PolicyProfile profile, List<PlanGene> previousPlan) {
        Map<PlanGene, Double> weights = GeneticPlanSearch.geneWeights(state, agent, goal, profile);
        PlanGene payoff = weights.entrySet().stream()
                .filter(e -> GeneticPlanSearch.goalAffinity(GeneCatalog.meta(e.getKey()).getGroup(), goal) > 0)
                .max(Map.Entry.<PlanGene, Double>comparingByValue()
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .orElse(PlanGene.GatherInformation);
        // Precondition gap analysis (WHY_NOT): if the desired payoff gene lacks target-scoped
        // epistemic preconditions, pick the specific information-gathering setup gene that unlocks it.
        ActorKnowledgeGate.Profile targetProfile = ActorKnowledgeGate.profileForTarget(
                state, agent, goal.getTargetId());
        List<ActorKnowledgeGate.Facet> missing = ActorKnowledgeGate.missingFacetsFor(targetProfile, payoff);
        PlanGene setup;
        List<String> rationale = new ArrayList<>();
        if (!missing.isEmpty()) {
            setup = unlockGeneFor(missing.get(0));
            rationale.add("whyNotUnlock=" + missing.get(0).name());
        } else {
            setup = bestOfGroups(weights,
                    List.of(GeneCatalog.Group.INFORMATION, GeneCatalog.Group.SOCIAL));
            rationale.add("precondition setup then payoff");
        }
        List<PlanGene> genes = setup == payoff ? List.of(setup) : List.of(setup, payoff);
        return baseProposal(state, agent, goal, SimSolver.BOUNDED_GOAP, genes, rationale);
    }

    private static PlanGene unlockGeneFor(ActorKnowledgeGate.Facet missingFacet) {
        return switch (missingFacet) {
            case SPY -> PlanGene.PlaceInformant;
            case EVIDENCE, RECORD -> PlanGene.VerifyEvidence;
            case WITNESS, SUCCESSION -> PlanGene.OpenBackchannel;
            case COURIER, DANGER -> PlanGene.SpyOnFaction;
            default -> PlanGene.GatherInformation;
        };
    }

    private static PolicyProposal influenceProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                                    PolicyProfile profile, List<PlanGene> previousPlan) {
        List<PlanGene> genes = new ArrayList<>();
        List<String> rationale = new ArrayList<>();
        // 1. FOL-derived leverage or double-agent structures become concrete plans.
        WorldFact leverage = state.getWorldFacts().stream()
                .filter(f -> f.getAtomKey() != null && f.getAtomKey().startsWith("LeverageChain(")
                        && f.getAtomKey().contains(agent.getId()))
                .findFirst().orElse(null);
        if (leverage != null && profile.getViolenceTolerance() + profile.getRiskTolerance() > 0.6) {
            genes.add(PlanGene.Blackmail);
            genes.add(PlanGene.ContractLeverage);
            rationale.add("leverage=" + leverage.getAtomKey());
            return baseProposal(state, agent, goal, SimSolver.INFLUENCE_GRAPH_SEARCH, genes, rationale);
        }
        if (state.getWorldFacts().stream().anyMatch(f -> f.getAtomKey() != null
                && f.getAtomKey().startsWith("DoubleAgentRisk(") && f.getAtomKey().contains(agent.getId()))) {
            genes.add(PlanGene.RootOutDoubleAgent);
            genes.add(PlanGene.PlaceInformant);
            rationale.add("counterintel");
            return baseProposal(state, agent, goal, SimSolver.INFLUENCE_GRAPH_SEARCH, genes, rationale);
        }

        // 2. Real graph path search: find shortest social path from agent to goal target
        // and target the bridging intermediary if indirect (distance >= 2).
        GraphSnapshot snapshot = state.getGraphSnapshot();
        String targetId = goal.getTargetId();
        if (snapshot != null && targetId != null && !targetId.isBlank() && !targetId.equals(agent.getId())) {
            List<String> path = shortestSocialPath(snapshot, agent.getId(), targetId);
            if (path.size() >= 3) {
                String intermediary = path.get(1);
                genes.add(PlanGene.OpenBackchannel);
                genes.add(profile.getSecrecyBias() > 0.5 ? PlanGene.PlaceInformant : PlanGene.SeekAlliance);
                rationale.add("socialPath=" + String.join("->", path));
                rationale.add("bridge=" + intermediary);
                return baseProposal(state, agent, goal, SimSolver.INFLUENCE_GRAPH_SEARCH, genes, rationale);
            }
        }

        // 3. Structural chokepoint discovery: Brandes betweenness centrality finds the highest
        // information-broker node in the intrigue graph to cultivate or infiltrate.
        if (snapshot != null && snapshot.getEdges().size() >= 2) {
            Map<String, Double> betweenness = brandesBetweenness(snapshot);
            String topBroker = betweenness.entrySet().stream()
                    .filter(e -> !agent.getId().equals(e.getKey()) && e.getValue() > 0.0)
                    .max(Comparator.comparingDouble(Map.Entry<String, Double>::getValue)
                            .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                    .map(Map.Entry::getKey)
                    .orElse(null);
            if (topBroker != null) {
                genes.add(profile.getSecrecyBias() > 0.5 ? PlanGene.PlaceInformant : PlanGene.OpenBackchannel);
                genes.add(PlanGene.GatherInformation);
                rationale.add("broker=" + topBroker);
                return baseProposal(state, agent, goal, SimSolver.INFLUENCE_GRAPH_SEARCH, genes, rationale);
            }
        }

        genes.add(PlanGene.GatherInformation);
        genes.add(profile.getSecrecyBias() > 0.5 ? PlanGene.SpyOnFaction : PlanGene.OpenBackchannel);
        rationale.add("graph reach");
        return baseProposal(state, agent, goal, SimSolver.INFLUENCE_GRAPH_SEARCH, genes, rationale);
    }

    /** Replaces the otome StorytellerDirector: plans oriented toward/against the party quest. */
    private static PolicyProposal questNarrativeProposal(WorldSimState state, SimAgent agent,
                                                         AgentGoal goal, PolicyProfile profile) {
        double predisposition = agent.getContinuity() != null
                ? agent.getContinuity().getPartyPredispositionScore() : 0.0;
        double questAlignment = clamp01(0.5 + predisposition * 0.5);
        List<PlanGene> genes;
        if (predisposition >= 0.0) {
            genes = profile.getCompassion() > 0.5
                    ? List.of(PlanGene.ProtectTarget, PlanGene.PrivateWarning)
                    : List.of(PlanGene.SeekAlliance, PlanGene.SendGift);
        } else {
            genes = profile.getSecrecyBias() > 0.5
                    ? List.of(PlanGene.SpreadRumor, PlanGene.PlantFalseLead)
                    : List.of(PlanGene.ThreatenRival, PlanGene.SocialExclusion);
        }
        PolicyProposal proposal = baseProposal(state, agent, goal, SimSolver.QUEST_NARRATIVE, genes,
                List.of("questAlignment=" + String.format(java.util.Locale.ROOT, "%.2f", questAlignment)));
        double narrative = SimMath.sigmoid((questAlignment * Math.abs(predisposition) * 0.7
                + profile.getFactionLoyalty() * 0.3) * 3.0 - 1.5);
        proposal.getScores().setAlignment(narrative);
        return proposal;
    }

    private static PolicyProposal geneticProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                                  PolicyProfile profile, SimRng rng, double pressure,
                                                  List<PlanGene> previousPlan) {
        GeneticSearchResult result = GeneticPlanSearch.run(state, agent, goal, profile, rng, pressure, previousPlan);
        PolicyProposal proposal = baseProposal(state, agent, goal, SimSolver.GENETIC_PLAN_SEARCH,
                result.getChromosome(), result.getRationale());
        proposal.setGeneticSearchResult(result);
        proposal.getScores().setUtility(clamp01(result.getFitness()));
        return proposal;
    }

    private static PolicyProposal baseProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                               SimSolver solver, List<PlanGene> genes,
                                               List<String> rationale) {
        // Target-scoped knowledge gate: swap moves this actor has no informational basis for
        // regarding this target with an investigation fallback.
        List<PlanGene> gated = ActorKnowledgeGate.gateGenesForTarget(state, agent, goal.getTargetId(), genes);
        int gatedCount = 0;
        for (int i = 0; i < genes.size(); i++) {
            if (gated.get(i) != genes.get(i)) {
                gatedCount++;
            }
        }
        List<String> fullRationale = new ArrayList<>(rationale);
        if (gatedCount > 0) {
            fullRationale.add("knowledgeGated=" + gatedCount);
        }
        return PolicyProposal.builder()
                .proposalId("prop." + agent.getId() + ".w" + state.getWeek() + "." + solver.name())
                .actorId(agent.getId())
                .goalId(goal.getGoalId())
                .targetId(goal.getTargetId())
                .solver(solver)
                .actionSequence(new ArrayList<>(gated))
                .rationale(fullRationale)
                .build();
    }

    private static PlanGene bestOfGroups(Map<PlanGene, Double> weights, List<GeneCatalog.Group> groups) {
        return weights.entrySet().stream()
                .filter(e -> groups.contains(GeneCatalog.meta(e.getKey()).getGroup()))
                .max(Map.Entry.<PlanGene, Double>comparingByValue()
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .orElse(PlanGene.GatherInformation);
    }

    // ------------------------------------------------------------------

    private static void scoreProposal(WorldSimState state, SimAgent agent, PolicyProposal proposal,
                                      PolicyProfile profile, GameSettings.Policy weights, double chaos,
                                      List<PlanGene> previousPlan) {
        PolicyProposal.Scores scores = proposal.getScores();
        List<PlanGene> genes = proposal.getActionSequence();
        if (genes.isEmpty()) {
            scores.setTotal(0.0);
            return;
        }
        double risk = 0.0;
        double drama = 0.0;
        double skillFit = 0.0;
        double policyFit = 0.0;
        for (PlanGene gene : genes) {
            GeneCatalog.GeneMeta meta = GeneCatalog.meta(gene);
            risk += meta.getRisk();
            drama += meta.getDrama();
            skillFit += GeneticPlanSearch.skillFit(agent, meta);
            policyFit += GeneticPlanSearch.profileMatch(meta, profile);
        }
        int n = genes.size();
        risk /= n;
        drama /= n;
        skillFit /= n;
        policyFit /= n;

        // Utility is computed UNIFORMLY for every solver from the same gene metric —
        // the genetic solver's advantage must come from genuinely better genes, not from
        // grading itself on a different scale (prevents arbitration monoculture).
        double relevance = 0.0;
        for (PlanGene gene : genes) {
            relevance += GeneticPlanSearch.stateRelevance(GeneCatalog.meta(gene).getGroup(), state, agent);
        }
        scores.setUtility(clamp01(relevance / n * 0.6 + policyFit * 0.4));
        if (scores.getAlignment() == 0.0) {
            AgentGoal goal = topGoal(agent);
            double alignment = 0.0;
            if (goal != null) {
                for (PlanGene gene : genes) {
                    alignment += GeneticPlanSearch.goalAffinity(GeneCatalog.meta(gene).getGroup(), goal);
                }
                alignment /= n;
            }
            scores.setAlignment(alignment);
        }
        scores.setPlausibility(clamp01(0.35 + skillFit * 0.4 + (1.0 - risk) * 0.25));
        scores.setRisk(risk);
        scores.setDrama(drama);
        scores.setSkillFit(skillFit);
        scores.setPolicyFit(policyFit);
        long fresh = genes.stream().filter(g -> !previousPlan.contains(g)).count();
        scores.setNovelty((double) fresh / n);
        scores.setContinuityBias(previousPlan.isEmpty() ? 0.0
                : 1.0 - (double) fresh / n);
        scores.setTerminalPressure(terminalPressure(state));

        double solverBias = switch (proposal.getSolver()) {
            case UTILITY_POLICY -> profile.getDirectness();
            case BOUNDED_GOAP -> profile.getFactionLoyalty();
            case INFLUENCE_GRAPH_SEARCH -> profile.getInformationBias();
            case QUEST_NARRATIVE -> profile.getPacingBias();
            case GENETIC_PLAN_SEARCH -> profile.getChaosTolerance();
            case AMBIENT_REACTION -> 0.0;
        };
        scores.setSolverBias(solverBias);

        double total = weights.getUtilityWeight() * scores.getUtility()
                + weights.getPlausibilityWeight() * scores.getPlausibility()
                + weights.getAlignmentWeight() * scores.getAlignment()
                + weights.getDramaWeight() * drama * (1.0 + chaos * weights.getDramaChaosWeight())
                + weights.getNoveltyWeight() * scores.getNovelty()
                + weights.getPolicyFitWeight() * policyFit
                + weights.getSkillFitWeight() * skillFit
                + weights.getContinuityBiasWeight() * 0.05 * scores.getContinuityBias()
                + weights.getTerminalBiasWeight() * weights.getTerminalPressureWeight() * scores.getTerminalPressure()
                + weights.getSolverBiasWeight() * solverBias
                - weights.getRiskPenaltyWeight() * risk;

        // Solver-specific chaos gating keeps arbitration diverse across temperaments:
        // calm planners favor the direct solvers, chaotic ones the genetic search.
        total += switch (proposal.getSolver()) {
            case UTILITY_POLICY -> chaos < 0.35 ? weights.getUtilityLowChaosBonus() : 0.0;
            case BOUNDED_GOAP -> chaos < 0.45 ? weights.getUtilityLowChaosBonus() * 0.8 : 0.0;
            case GENETIC_PLAN_SEARCH -> chaos > 0.5 ? weights.getGeneticChaosBonus()
                    : -weights.getUtilityLowChaosBonus() * (0.5 - chaos) * 2.0;
            case QUEST_NARRATIVE -> weights.getQuestNarrativeChaosBonus() * chaos;
            case INFLUENCE_GRAPH_SEARCH -> weights.getInfluenceInformationBonus()
                    * (1.0 + agent.resource("information"));
            default -> 0.0;
        };

        // Plans that endanger the party are penalized in proportion to the agent's protectiveness.
        boolean targetsParty = state.getParty() != null
                && state.getParty().getPartyAgentId() != null
                && state.getParty().getPartyAgentId().equals(proposal.getTargetId());
        boolean hostilePlan = genes.stream()
                .anyMatch(g -> GeneCatalog.meta(g).getAggression() > 0.5);
        if (targetsParty && hostilePlan) {
            total -= weights.getPartyRiskPenaltyScale() * profile.getPartyProtection();
        }

        applyDialecticalReasoning(state, agent, proposal, profile, total);
    }

    /**
     * Let current graph evidence, adjudicated lore dossiers, and the actor's own theory-of-mind
     * argue for or against a proposal using a nested QBAF under smooth Quadratic-Energy (QE)
     * semantics (eliminating DF-QuAD ceiling saturation and allowing rebuttals to attack
     * specific premises such as contested evidence undermining actor belief).
     */
    private static void applyDialecticalReasoning(WorldSimState state, SimAgent agent,
                                                  PolicyProposal proposal, PolicyProfile profile,
                                                  double baseTotal) {
        PolicyProposal.Scores scores = proposal.getScores();
        String claim = "plan";
        Qbaf.Builder arguments = Qbaf.builder()
                .argument(claim, proposal.getProposalId(), clamp01(baseTotal), ArgKind.CLAIM)
                .argument("goal", "goal alignment", clamp01(scores.getAlignment()), ArgKind.PRO)
                .support("goal", claim)
                .argument("plausibility", "actor capability", clamp01(scores.getPlausibility()), ArgKind.PRO)
                .support("plausibility", claim)
                .argument("risk", "execution risk", clamp01(scores.getRisk()), ArgKind.CON)
                .attack("risk", claim)
                .argument("riskTolerance", "actor risk tolerance", clamp01(profile.getRiskTolerance() * 0.5), ArgKind.PRO)
                .attack("riskTolerance", "risk");

        double dossierSupport = 0.0;
        double dossierAttack = 0.0;
        String targetId = proposal.getTargetId();
        if (targetId != null && !targetId.isBlank()) {
            double graphRelevance = graphRelevance(state, targetId);
            arguments.argument("graph", "target graph relevance", graphRelevance, ArgKind.PRO)
                    .support("graph", claim);

            boolean hostile = proposal.getActionSequence().stream()
                    .anyMatch(gene -> GeneCatalog.meta(gene).getAggression() > 0.5);
            double betrayal = agent.getLastPosteriors().getOrDefault("WillBetray(" + targetId + ")", 0.0);
            double loyalty = agent.getLastPosteriors().getOrDefault("IsLoyal(" + targetId + ")", 0.0);
            double beliefSupport = hostile ? betrayal : loyalty;
            double beliefAttack = hostile ? loyalty : betrayal;
            double conflict = claimConflictFor(state, targetId);

            // Nested rebuttal: contested Belnap evidence weakens the actor's belief support
            // AND directly introduces doubt against the plan.
            arguments.argument("beliefFor", "actor belief supports action", clamp01(beliefSupport), ArgKind.PRO)
                    .support("beliefFor", claim)
                    .argument("beliefAgainst", "actor belief opposes action", clamp01(beliefAttack), ArgKind.CON)
                    .attack("beliefAgainst", claim)
                    .argument("conflict", "contested evidence about target", conflict, ArgKind.CON)
                    .attack("conflict", "beliefFor")
                    .attack("conflict", claim);

            double[] dossierEvidence = dossierEvidenceFor(state, targetId);
            dossierSupport = dossierEvidence[0];
            dossierAttack = dossierEvidence[1];
            arguments.argument("dossierFor", "corroborated claims about target",
                            dossierSupport, ArgKind.PRO)
                    .support("dossierFor", claim)
                    .argument("dossierAgainst", "refuted claims about target",
                            dossierAttack, ArgKind.CON)
                    .attack("dossierAgainst", claim);
            proposal.getRationale().add("dossier="
                    + String.format(java.util.Locale.ROOT, "%.3f/%.3f",
                    dossierSupport, dossierAttack));
        }

        Qbaf qbaf = arguments.build();
        QeSemantics.Result result = QeSemantics.evaluate(qbaf);
        double strength = clamp01(result.claimStrength(qbaf));
        scores.setDialecticalStrength(strength);
        scores.setTotal(baseTotal * 0.70 + strength * 0.30);
        String formatted = String.format(java.util.Locale.ROOT, "%.3f", strength);
        proposal.getRationale().add("qe=" + formatted + ";converged=" + result.converged());
        // Keep legacy prefix for downstream UI/tests expecting dfquad=
        proposal.getRationale().add("dfquad=" + formatted + ";converged=" + result.converged());
    }

    private static double graphRelevance(WorldSimState state, String targetId) {
        GraphSnapshot snapshot = state.getGraphSnapshot();
        if (snapshot == null) {
            return 0.0;
        }
        return snapshot.getRankedNodes().stream()
                .filter(node -> targetId.equals(node.getId()))
                .mapToDouble(GraphSnapshot.RankedNode::getScore)
                .findFirst()
                .orElseGet(() -> snapshot.getInfluenceResults().stream()
                        .filter(influence -> targetId.equals(influence.getTargetAgentId())
                                || targetId.equals(influence.getSourceNodeId()))
                        .mapToDouble(GraphSnapshot.Influence::getAffectedness)
                        .max().orElse(0.0));
    }

    private static double claimConflictFor(WorldSimState state, String targetId) {
        GraphSnapshot snapshot = state.getGraphSnapshot();
        if (snapshot == null) {
            return 0.0;
        }
        return snapshot.getClaimReports().stream()
                .filter(report -> report.getClaimAtom() != null && report.getClaimAtom().contains(targetId))
                .mapToDouble(GraphSnapshot.ClaimInconsistencyReport::getContension)
                .max().orElse(0.0);
    }

    private static double[] dossierEvidenceFor(WorldSimState state, String targetId) {
        GraphSnapshot snapshot = state.getGraphSnapshot();
        if (snapshot == null) {
            return new double[]{0.0, 0.0};
        }
        AdjudicatorConfig qeAdjudicator = AdjudicatorConfig.qe();
        double support = 0.0;
        double attack = 0.0;
        for (GraphSnapshot.ClaimDossierInsight dossier : snapshot.getClaimDossiers()) {
            if (!targetId.equals(dossier.getSubjectId()) && !targetId.equals(dossier.getObjectId())) {
                continue;
            }
            List<EvidenceItem> items = new ArrayList<>();
            for (String s : dossier.getSupporting()) {
                items.add(EvidenceItem.pro(s, 0.7, "dossier_support", List.of(targetId)));
            }
            for (String r : dossier.getRefuting()) {
                items.add(EvidenceItem.con(r, 0.7, "dossier_refute", List.of(targetId)));
            }
            double centered;
            if (!items.isEmpty()) {
                AdjudicatedVerdict verdict = qeAdjudicator.adjudicate(
                        dossier.getPredicate() == null ? targetId : dossier.getPredicate(),
                        clamp01(dossier.getFusedScore()),
                        items);
                centered = clamp01(verdict.strength());
            } else {
                centered = clamp01(dossier.getFusedScore());
            }
            support = Math.max(support, Math.max(0.0, (centered - 0.5) * 2.0));
            attack = Math.max(attack, Math.max(0.0, (0.5 - centered) * 2.0));
        }
        return new double[]{support, attack};
    }

    /** Deterministic unweighted shortest social path over {@link GraphSnapshot} edges. */
    static List<String> shortestSocialPath(GraphSnapshot snapshot, String sourceId, String targetId) {
        Map<String, Set<String>> adj = socialAdjacency(snapshot);
        if (!adj.containsKey(sourceId) || !adj.containsKey(targetId)) {
            return List.of();
        }
        Deque<String> queue = new ArrayDeque<>();
        Map<String, String> parent = new LinkedHashMap<>();
        queue.add(sourceId);
        parent.put(sourceId, null);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            if (cur.equals(targetId)) {
                List<String> path = new ArrayList<>();
                for (String node = targetId; node != null; node = parent.get(node)) {
                    path.add(node);
                }
                Collections.reverse(path);
                return path;
            }
            for (String next : adj.getOrDefault(cur, Set.of())) {
                if (!parent.containsKey(next)) {
                    parent.put(next, cur);
                    queue.add(next);
                }
            }
        }
        return List.of();
    }

    /** Deterministic Brandes betweenness centrality over {@link GraphSnapshot} social edges. */
    static Map<String, Double> brandesBetweenness(GraphSnapshot snapshot) {
        Map<String, Set<String>> adj = socialAdjacency(snapshot);
        Map<String, Double> cb = new TreeMap<>();
        for (String v : adj.keySet()) {
            cb.put(v, 0.0);
        }
        for (String s : adj.keySet()) {
            Deque<String> stack = new ArrayDeque<>();
            Map<String, List<String>> pred = new LinkedHashMap<>();
            Map<String, Double> sigma = new LinkedHashMap<>();
            Map<String, Integer> dist = new LinkedHashMap<>();
            for (String v : adj.keySet()) {
                pred.put(v, new ArrayList<>());
                sigma.put(v, 0.0);
                dist.put(v, -1);
            }
            sigma.put(s, 1.0);
            dist.put(s, 0);
            Deque<String> queue = new ArrayDeque<>();
            queue.add(s);
            while (!queue.isEmpty()) {
                String v = queue.poll();
                stack.push(v);
                int dv = dist.get(v);
                for (String w : adj.getOrDefault(v, Set.of())) {
                    if (dist.get(w) < 0) {
                        queue.add(w);
                        dist.put(w, dv + 1);
                    }
                    if (dist.get(w) == dv + 1) {
                        sigma.put(w, sigma.get(w) + sigma.get(v));
                        pred.get(w).add(v);
                    }
                }
            }
            Map<String, Double> delta = new LinkedHashMap<>();
            for (String v : adj.keySet()) {
                delta.put(v, 0.0);
            }
            while (!stack.isEmpty()) {
                String w = stack.pop();
                double sigmaW = sigma.get(w);
                if (sigmaW > 0.0) {
                    for (String v : pred.get(w)) {
                        double c = (sigma.get(v) / sigmaW) * (1.0 + delta.get(w));
                        delta.put(v, delta.get(v) + c);
                    }
                }
                if (!w.equals(s)) {
                    cb.put(w, cb.get(w) + delta.get(w));
                }
            }
        }
        return cb;
    }

    private static Map<String, Set<String>> socialAdjacency(GraphSnapshot snapshot) {
        Map<String, Set<String>> adj = new TreeMap<>();
        if (snapshot == null) {
            return adj;
        }
        for (GraphSnapshot.Edge edge : snapshot.getEdges()) {
            if (edge.getFrom() == null || edge.getTo() == null || edge.getFrom().equals(edge.getTo())) {
                continue;
            }
            adj.computeIfAbsent(edge.getFrom(), k -> new TreeSet<>()).add(edge.getTo());
            adj.computeIfAbsent(edge.getTo(), k -> new TreeSet<>()).add(edge.getFrom());
        }
        return adj;
    }

    private static double terminalPressure(WorldSimState state) {
        double collapse = state.primaryPolity() != null ? state.primaryPolity().getCollapseRisk() : 0.1;
        return clamp01(collapse * 0.6 + state.getMacro().getWarPrevalence() * 0.4);
    }

    private static String suppressionReason(PolicyProposal proposal, PolicyProfile profile) {
        if (proposal.getSolver() == SimSolver.QUEST_NARRATIVE
                && proposal.getScores().getAlignment() < SUPPRESSION_FLOOR) {
            return "narrative_alignment_low";
        }
        if (proposal.getScores().getTotal() < SUPPRESSION_FLOOR) {
            return "total_below_threshold";
        }
        if (proposal.getScores().getRisk() > profile.getRiskTolerance() + 0.45) {
            return "risk_exceeds_tolerance";
        }
        return null;
    }
}
