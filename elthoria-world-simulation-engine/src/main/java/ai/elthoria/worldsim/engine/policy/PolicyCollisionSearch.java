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
import ai.kompile.graph.reasoning.argument.ArgKind;
import ai.kompile.graph.reasoning.argument.DfQuadSemantics;
import ai.kompile.graph.reasoning.argument.Qbaf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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
        PlanGene setup = bestOfGroups(weights,
                List.of(GeneCatalog.Group.INFORMATION, GeneCatalog.Group.SOCIAL));
        PlanGene payoff = weights.entrySet().stream()
                .filter(e -> GeneticPlanSearch.goalAffinity(GeneCatalog.meta(e.getKey()).getGroup(), goal) > 0)
                .max(Map.Entry.<PlanGene, Double>comparingByValue()
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .orElse(setup);
        List<PlanGene> genes = setup == payoff ? List.of(setup) : List.of(setup, payoff);
        return baseProposal(state, agent, goal, SimSolver.BOUNDED_GOAP, genes,
                List.of("precondition setup then payoff"));
    }

    private static PolicyProposal influenceProposal(WorldSimState state, SimAgent agent, AgentGoal goal,
                                                    PolicyProfile profile, List<PlanGene> previousPlan) {
        List<PlanGene> genes = new ArrayList<>();
        List<String> rationale = new ArrayList<>();
        // FOL-derived leverage first: load-bearing structures become concrete plans.
        WorldFact leverage = state.getWorldFacts().stream()
                .filter(f -> f.getAtomKey() != null && f.getAtomKey().startsWith("LeverageChain(")
                        && f.getAtomKey().contains(agent.getId()))
                .findFirst().orElse(null);
        if (leverage != null && profile.getViolenceTolerance() + profile.getRiskTolerance() > 0.6) {
            genes.add(PlanGene.Blackmail);
            genes.add(PlanGene.ContractLeverage);
            rationale.add("leverage=" + leverage.getAtomKey());
        } else if (state.getWorldFacts().stream().anyMatch(f -> f.getAtomKey() != null
                && f.getAtomKey().startsWith("DoubleAgentRisk(") && f.getAtomKey().contains(agent.getId()))) {
            genes.add(PlanGene.RootOutDoubleAgent);
            genes.add(PlanGene.PlaceInformant);
            rationale.add("counterintel");
        } else {
            genes.add(PlanGene.GatherInformation);
            genes.add(profile.getSecrecyBias() > 0.5 ? PlanGene.SpyOnFaction : PlanGene.OpenBackchannel);
            rationale.add("graph reach");
        }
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
        // Knowledge gate: swap moves this actor has no informational basis for with an
        // investigation fallback, and record how much of the plan was gated.
        List<PlanGene> gated = ActorKnowledgeGate.gateGenes(state, agent, genes);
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
     * Let current graph evidence and the actor's own theory-of-mind argue for or against a
     * proposal under the library's DF-QuAD semantics. This keeps arbitration explainable and
     * prevents a high static utility score from ignoring a dangerous or contradicted target.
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
                .argument("risk", "execution risk", clamp01(scores.getRisk()
                        * (1.0 - profile.getRiskTolerance() * 0.5)), ArgKind.CON)
                .attack("risk", claim);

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
            arguments.argument("beliefFor", "actor belief supports action", clamp01(beliefSupport), ArgKind.PRO)
                    .support("beliefFor", claim)
                    .argument("beliefAgainst", "actor belief opposes action", clamp01(beliefAttack), ArgKind.CON)
                    .attack("beliefAgainst", claim);

            double conflict = claimConflictFor(state, targetId);
            arguments.argument("conflict", "contested evidence about target", conflict, ArgKind.CON)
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
        DfQuadSemantics.Result result = DfQuadSemantics.evaluate(qbaf);
        // Preserve dossier relevance when other positive arguments saturate DF-QuAD's ceiling.
        double strength = clamp01(result.claimStrength(qbaf)
                + dossierSupport * 0.10 - dossierAttack * 0.10);
        scores.setDialecticalStrength(strength);
        scores.setTotal(baseTotal * 0.70 + strength * 0.30);
        proposal.getRationale().add("dfquad="
                + String.format(java.util.Locale.ROOT, "%.3f", strength)
                + ";converged=" + result.converged());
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
        double support = 0.0;
        double attack = 0.0;
        for (GraphSnapshot.ClaimDossierInsight dossier : snapshot.getClaimDossiers()) {
            if (!targetId.equals(dossier.getSubjectId()) && !targetId.equals(dossier.getObjectId())) {
                continue;
            }
            double centered = clamp01(dossier.getFusedScore());
            support = Math.max(support, Math.max(0.0, (centered - 0.5) * 2.0));
            attack = Math.max(attack, Math.max(0.0, (0.5 - centered) * 2.0));
        }
        return new double[]{support, attack};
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
