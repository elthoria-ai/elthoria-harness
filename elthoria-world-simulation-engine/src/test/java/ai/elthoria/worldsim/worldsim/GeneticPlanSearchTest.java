package ai.elthoria.worldsim;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.policy.GeneCatalog;
import ai.elthoria.worldsim.engine.policy.GeneticPlanSearch;
import ai.elthoria.worldsim.engine.policy.PolicyCollisionSearch;
import ai.elthoria.worldsim.engine.policy.PolicyProfiles;
import ai.elthoria.worldsim.engine.systems.NpcBehaviorSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.GeneticSearchResult;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProfile;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneticPlanSearchTest {

    private WorldSimState state() {
        WorldSimState state = WorldSimState.builder()
                .seed("seed_ga_test")
                .week(4)
                .build();
        PolityState polity = PolityState.builder().id("polity.elthoria").name("Elthoria").build();
        state.getMacro().getPolities().put(polity.getId(), polity);
        return state;
    }

    private SimAgent agent(String id, ActorTier tier) {
        SimAgent agent = SimAgent.builder()
                .id(id)
                .name("Test " + id)
                .tier(tier)
                .role(AgentRole.RIVAL)
                .build();
        for (String key : SimKeys.TRAITS) {
            agent.getTraits().put(key, 0.5);
        }
        for (String key : SimKeys.NEEDS) {
            agent.getNeeds().put(key, 0.4);
        }
        for (String key : SimKeys.SKILLS) {
            agent.getSkills().put(key, 0.5);
        }
        for (String key : SimKeys.RESOURCES) {
            agent.getResources().put(key, 0.4);
        }
        return agent;
    }

    private AgentGoal goal() {
        return AgentGoal.builder().goalId("goal.undermine_rival").priority(0.7).build();
    }

    @Test
    void geneCatalogCoversEveryGene() {
        for (PlanGene gene : PlanGene.values()) {
            assertNotNull(GeneCatalog.meta(gene), "missing meta for " + gene);
        }
        assertTrue(PlanGene.values().length >= 135, "gene roster shrank below the ported set");
    }

    @Test
    void sameSeedProducesIdenticalResult() {
        WorldSimState state = state();
        SimAgent agent = agent("agent.a", ActorTier.A);
        PolicyProfile profile = PolicyProfiles.forAgent(state, agent);
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());

        GeneticSearchResult first = GeneticPlanSearch.run(state, agent, goal(), profile, rng, 0.5, List.of());
        GeneticSearchResult second = GeneticPlanSearch.run(state, agent, goal(), profile, rng, 0.5, List.of());

        assertEquals(first.getChromosome(), second.getChromosome());
        assertEquals(first.getFitness(), second.getFitness(), 0.0);
        assertEquals(first.getPolicyPerturbations(), second.getPolicyPerturbations());
        assertTrue(first.getFitness() > 0.0);
        assertFalse(first.getChromosome().isEmpty());
    }

    @Test
    void settingsSensitivityChangesOutcome() {
        WorldSimState state = state();
        SimAgent agent = agent("agent.b", ActorTier.A);
        PolicyProfile profile = PolicyProfiles.forAgent(state, agent);
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
        GeneticSearchResult baseline = GeneticPlanSearch.run(state, agent, goal(), profile, rng, 0.5, List.of());

        state.getGameSettings().getSearch().getGenetic().setMutationPressureBoost(0.9);
        state.getGameSettings().getSearch().getGenetic().setMutationChaosBoost(0.9);
        GeneticSearchResult mutated = GeneticPlanSearch.run(state, agent, goal(), profile, rng, 0.5, List.of());

        assertTrue(mutated.getAdaptiveMutationRate() > baseline.getAdaptiveMutationRate(),
                "mutation settings should raise the adaptive rate");
    }

    @Test
    void diversityIsMeasuredAndPositiveForRealPopulations() {
        List<List<PlanGene>> pool = new ArrayList<>();
        pool.add(List.of(PlanGene.GatherInformation, PlanGene.SeekAlliance, PlanGene.SendGift));
        pool.add(List.of(PlanGene.Blackmail, PlanGene.ForgeDocument, PlanGene.SendGift));
        assertTrue(GeneticPlanSearch.populationDiversity(pool) > 0.0);
    }

    @Test
    void arbitrationKeepsSolverVarietyAndDeterminism() {
        WorldSimState state = state();
        SimAgent agent = agent("agent.c", ActorTier.A);
        agent.getGoals().add(goal());
        state.getAgents().put(agent.getId(), agent);
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());

        PolicyArbitration first = PolicyCollisionSearch.arbitrate(state, agent, rng, 0.6);
        PolicyArbitration second = PolicyCollisionSearch.arbitrate(state, agent, rng, 0.6);

        assertEquals(first.getSelectedProposalId(), second.getSelectedProposalId());
        assertNotNull(first.getSelectedSolver());
        // 4 base solvers + genetic (tier A, priority 0.7) must all have produced proposals.
        assertEquals(5, first.getProposals().size());
        assertTrue(first.getProposals().stream()
                .map(p -> p.getSolver()).distinct().count() >= 4);
        assertFalse(PolicyCollisionSearch.selectedGenes(first).isEmpty());
        assertTrue(first.getProposals().stream().allMatch(p -> p.getScores().getDialecticalStrength() > 0.0));
        assertTrue(first.getProposals().stream().allMatch(p -> p.getRationale().stream()
                .anyMatch(reason -> reason.startsWith("dfquad="))));
    }

    @Test
    void graphAndTheoryOfMindCreateConcreteAgentGoals() {
        WorldSimState state = state();
        SimAgent reasoner = agent("agent.reasoner", ActorTier.A);
        reasoner.getLastPosteriors().put("WillBetray(agent.target)", 0.9);
        state.getAgents().put(reasoner.getId(), reasoner);
        state.setGraphSnapshot(GraphSnapshot.builder()
                .rankedNodes(List.of(GraphSnapshot.RankedNode.builder()
                        .id(reasoner.getId()).score(0.9).build()))
                .claimReports(List.of(GraphSnapshot.ClaimInconsistencyReport.builder()
                        .claimAtom("CLAIM_SPY|[agent.reasoner]").contension(0.8).blame(1).build()))
                .build());

        new NpcBehaviorSystem().updateAgentGoals(state,
                new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek()));

        assertTrue(reasoner.getGoals().stream().anyMatch(goal ->
                "goal.investigate_betrayal.agent.target".equals(goal.getGoalId())
                        && "agent.target".equals(goal.getTargetId())));
        assertTrue(reasoner.getGoals().stream().anyMatch(goal ->
                "goal.verify_accusation.self".equals(goal.getGoalId())));
        assertTrue(reasoner.getGoals().stream().anyMatch(goal ->
                "goal.manage_pressure.network".equals(goal.getGoalId())));
    }

    @Test
    void dossiersAndAttributionsCreateEvidenceDrivenGoals() {
        WorldSimState state = state();
        SimAgent reasoner = agent("agent.reasoner", ActorTier.A);
        state.getAgents().put(reasoner.getId(), reasoner);
        state.setGraphSnapshot(GraphSnapshot.builder()
                .claimDossiers(List.of(GraphSnapshot.ClaimDossierInsight.builder()
                        .subjectId(reasoner.getId())
                        .predicate("Secret Allegiance")
                        .objectId("faction.shadow")
                        .fusedScore(0.5)
                        .supporting(List.of("edge.a"))
                        .refuting(List.of("edge.b"))
                        .build()))
                .attributions(List.of(GraphSnapshot.Attribution.builder()
                        .targetNodeId(reasoner.getId())
                        .causeEventId("event.failed-coup")
                        .decayedScore(0.8)
                        .build()))
                .build());

        new NpcBehaviorSystem().updateAgentGoals(state,
                new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek()));

        assertTrue(reasoner.getGoals().stream().anyMatch(goal ->
                "goal.verify_claim.secret_allegiance".equals(goal.getGoalId())
                        && "faction.shadow".equals(goal.getTargetId())));
        assertTrue(reasoner.getGoals().stream().anyMatch(goal ->
                "goal.investigate_cause.event.failed-coup".equals(goal.getGoalId())
                        && "event.failed-coup".equals(goal.getTargetId())));
    }

    @Test
    void corroboratedDossierParticipatesInDialecticalScoring() {
        WorldSimState unknown = state();
        SimAgent unknownAgent = agent("agent.reasoner", ActorTier.A);
        unknownAgent.getGoals().add(AgentGoal.builder().goalId("goal.undermine_rival")
                .targetId("agent.target").priority(0.7).build());
        unknown.getAgents().put(unknownAgent.getId(), unknownAgent);
        unknown.setGraphSnapshot(GraphSnapshot.builder().build());

        WorldSimState corroborated = state();
        SimAgent corroboratedAgent = agent("agent.reasoner", ActorTier.A);
        corroboratedAgent.getGoals().add(AgentGoal.builder().goalId("goal.undermine_rival")
                .targetId("agent.target").priority(0.7).build());
        corroborated.getAgents().put(corroboratedAgent.getId(), corroboratedAgent);
        corroborated.setGraphSnapshot(GraphSnapshot.builder()
                .claimDossiers(List.of(GraphSnapshot.ClaimDossierInsight.builder()
                        .subjectId("agent.target")
                        .predicate("Threatens")
                        .objectId("polity.elthoria")
                        .fusedScore(0.95)
                        .supporting(List.of("edge.a", "edge.b"))
                        .build()))
                .build());

        PolicyArbitration unknownResult = PolicyCollisionSearch.arbitrate(unknown, unknownAgent,
                new SimRng(unknown.getSeed(), unknown.getSimConfigVersion(), unknown.getWeek()), 0.4);
        PolicyArbitration corroboratedResult = PolicyCollisionSearch.arbitrate(corroborated,
                corroboratedAgent, new SimRng(corroborated.getSeed(),
                        corroborated.getSimConfigVersion(), corroborated.getWeek()), 0.4);

        double unknownStrength = unknownResult.getProposals().get(0).getScores().getDialecticalStrength();
        double corroboratedStrength = corroboratedResult.getProposals().stream()
                .filter(proposal -> proposal.getSolver() == unknownResult.getProposals().get(0).getSolver())
                .findFirst().orElseThrow().getScores().getDialecticalStrength();
        assertTrue(corroboratedStrength >= unknownStrength,
                "corroboration must not weaken a proposal even when other support saturates the score");
        assertTrue(corroboratedResult.getProposals().stream().allMatch(proposal ->
                proposal.getRationale().stream().anyMatch(reason -> reason.startsWith("dossier="))));
    }

    @Test
    void contestedTargetReducesDialecticalPlanStrength() {
        WorldSimState clean = state();
        SimAgent cleanAgent = agent("agent.reasoner", ActorTier.A);
        cleanAgent.getGoals().add(AgentGoal.builder().goalId("goal.undermine_rival")
                .targetId("agent.target").priority(0.7).build());
        clean.getAgents().put(cleanAgent.getId(), cleanAgent);
        clean.setGraphSnapshot(GraphSnapshot.builder()
                .rankedNodes(List.of(GraphSnapshot.RankedNode.builder()
                        .id("agent.target").score(0.8).build()))
                .build());

        WorldSimState conflicted = state();
        SimAgent conflictedAgent = agent("agent.reasoner", ActorTier.A);
        conflictedAgent.getGoals().add(AgentGoal.builder().goalId("goal.undermine_rival")
                .targetId("agent.target").priority(0.7).build());
        conflicted.getAgents().put(conflictedAgent.getId(), conflictedAgent);
        conflicted.setGraphSnapshot(GraphSnapshot.builder()
                .rankedNodes(List.of(GraphSnapshot.RankedNode.builder()
                        .id("agent.target").score(0.8).build()))
                .claimReports(List.of(GraphSnapshot.ClaimInconsistencyReport.builder()
                        .claimAtom("CLAIM_TREASON|[agent.target]").contension(1.0).blame(1).build()))
                .build());

        SimRng cleanRng = new SimRng(clean.getSeed(), clean.getSimConfigVersion(), clean.getWeek());
        SimRng conflictRng = new SimRng(conflicted.getSeed(), conflicted.getSimConfigVersion(), conflicted.getWeek());
        PolicyArbitration cleanResult = PolicyCollisionSearch.arbitrate(clean, cleanAgent, cleanRng, 0.4);
        PolicyArbitration conflictResult = PolicyCollisionSearch.arbitrate(conflicted, conflictedAgent, conflictRng, 0.4);

        double cleanStrength = cleanResult.getProposals().get(0).getScores().getDialecticalStrength();
        double conflictStrength = conflictResult.getProposals().stream()
                .filter(p -> p.getSolver() == cleanResult.getProposals().get(0).getSolver())
                .findFirst().orElseThrow().getScores().getDialecticalStrength();
        assertTrue(conflictStrength < cleanStrength,
                "contested evidence about a target should make acting on it less certain");
    }
}
