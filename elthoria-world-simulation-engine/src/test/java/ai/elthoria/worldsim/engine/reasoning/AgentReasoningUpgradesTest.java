package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.policy.ActorKnowledgeGate;
import ai.elthoria.worldsim.engine.policy.PolicyCollisionSearch;
import ai.elthoria.worldsim.engine.scene.SceneMotivationSystem;
import ai.elthoria.worldsim.engine.scene.ScenePlan;
import ai.elthoria.worldsim.engine.systems.TerminalStateSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimSolver;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.argument.AdjudicatedVerdict;
import ai.kompile.graph.reasoning.argument.EvidenceItem;
import ai.kompile.graph.reasoning.argument.QbafWeightLearner;
import ai.kompile.graph.reasoning.learning.FileWeightStore;
import ai.kompile.graph.reasoning.quantitative.QuantitativeQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentReasoningUpgradesTest {

    @Test
    void epistemicSubgraphMultiHopBayesianToMDetectsCompromisedIntermediaryAndMreWoe() {
        WorldSimState state = WorldSimState.builder().seed("tom-test").week(3).build();
        SimAgent spymaster = SimAgent.builder().id("agent.spy").name("Spymaster").tier(ActorTier.A).build();
        SimAgent envoy = SimAgent.builder().id("agent.envoy").name("Envoy").tier(ActorTier.A).build();
        SimAgent rival = SimAgent.builder().id("agent.rival").name("Rival").tier(ActorTier.A).build();
        state.getAgents().put(spymaster.getId(), spymaster);
        state.getAgents().put(envoy.getId(), envoy);
        state.getAgents().put(rival.getId(), rival);

        // Spymaster distrusts Rival strongly, has neutral relationship with Envoy,
        // and Envoy has a strong obligation/trust tie to Rival.
        state.relationshipOrCreate("agent.spy", "agent.rival").setSuspicion(0.90);
        state.relationshipOrCreate("agent.spy", "agent.rival").setTrust(0.05);
        state.relationshipOrCreate("agent.spy", "agent.envoy").setSuspicion(0.25);
        state.relationshipOrCreate("agent.spy", "agent.envoy").setTrust(0.50);
        state.relationshipOrCreate("agent.envoy", "agent.rival").setObligation(0.90);
        state.relationshipOrCreate("agent.envoy", "agent.rival").setTrust(0.85);

        BeliefWorldService beliefService = new BeliefWorldService();
        var ego = beliefService.materializeEpistemicSubgraph(state, "agent.spy", 2);
        var withRivalLink = beliefService.inferTargetEpistemicNetwork(state, "agent.spy", "agent.envoy", ego);

        // Remove the second-hop tie and compare
        state.relationshipOrCreate("agent.envoy", "agent.rival").setObligation(0.0);
        state.relationshipOrCreate("agent.envoy", "agent.rival").setTrust(0.0);
        var withoutRivalLink = beliefService.inferTargetEpistemicNetwork(state, "agent.spy", "agent.envoy", ego);

        assertTrue(withRivalLink.betrayPosterior() > withoutRivalLink.betrayPosterior(),
                "Multi-hop intermediary compromise should raise WillBetray posterior");

        // Strong direct suspicion triggers MRE + WoE attribution
        state.relationshipOrCreate("agent.spy", "agent.rival").setSuspicion(0.95);
        var rivalInf = beliefService.inferTargetEpistemicNetwork(state, "agent.spy", "agent.rival", ego);
        assertTrue(rivalInf.betrayPosterior() > 0.55);
        assertFalse(rivalInf.mreDrivers().isEmpty(), "Expected MRE drivers for high betrayal risk");
        assertFalse(rivalInf.topWoeDrivers().isEmpty(), "Expected WoE attribution for high betrayal risk");
    }

    @Test
    void terminalStateSystemEmitsMreAndWoeAndWorldInsightUsesBayesianSensitivity() {
        WorldSimState state = WorldSimState.builder().seed("term-test").week(4).build();
        PolityState crown = PolityState.builder()
                .id("polity.crown").legitimacy(0.35).debt(0.75).collapseRisk(0.72)
                .successionPressure(0.60).commonerSupport(0.40).build();
        state.getMacro().getPolities().put(crown.getId(), crown);
        state.getMacro().setFaminePressure(0.65);
        state.getMacro().setWarPrevalence(0.55);

        TerminalStateSystem terminal = new TerminalStateSystem();
        List<WeekResult.TerminalForecast> forecasts = terminal.forecast(state);
        WeekResult.TerminalForecast collapse = forecasts.stream()
                .filter(f -> "kingdom_collapse".equals(f.getTerminalId())).findFirst().orElseThrow();
        assertTrue(collapse.getDrivers().stream().anyMatch(d -> d.startsWith("mre=")),
                "Terminal forecast should include MRE root-cause explanation");
        assertTrue(collapse.getDrivers().stream().anyMatch(d -> d.startsWith("woe:")),
                "Terminal forecast should include WoE log-odds driver attribution");

        WorldInsightService insight = new WorldInsightService();
        WeekResult.WorldSensitivity sens = insight.computeSensitivity(state);
        assertNotNull(sens);
        assertTrue(sens.getSensitivity() > 0.0);
        assertTrue(sens.getDetail().contains("Bayesian sensitivity"));
    }

    @Test
    void policyCollisionSearchUsesQeSemanticsSocialPathAndBrandesBroker() {
        WorldSimState state = WorldSimState.builder().seed("policy-test").week(5).build();
        SimAgent actor = SimAgent.builder().id("agent.a").name("A").tier(ActorTier.A).build();
        SimAgent bridge = SimAgent.builder().id("agent.b").name("B").tier(ActorTier.A).build();
        SimAgent target = SimAgent.builder().id("agent.c").name("C").tier(ActorTier.A).build();
        actor.getGoals().add(AgentGoal.builder().goalId("goal.investigate_betrayal.agent.c")
                .priority(0.9).targetId("agent.c").build());
        state.getAgents().put(actor.getId(), actor);
        state.getAgents().put(bridge.getId(), bridge);
        state.getAgents().put(target.getId(), target);

        GraphSnapshot snapshot = GraphSnapshot.builder().week(5).build();
        snapshot.getEdges().add(GraphSnapshot.Edge.builder().id("e1").from("agent.a").to("agent.b").type("relationship").build());
        snapshot.getEdges().add(GraphSnapshot.Edge.builder().id("e2").from("agent.b").to("agent.c").type("relationship").build());
        state.setGraphSnapshot(snapshot);

        PolicyArbitration arb = PolicyCollisionSearch.arbitrate(state, actor, new SimRng("policy-test", "v1", 5), 0.5);
        var influence = arb.getProposals().stream()
                .filter(p -> p.getSolver() == SimSolver.INFLUENCE_GRAPH_SEARCH)
                .findFirst().orElseThrow();
        assertTrue(influence.getRationale().stream().anyMatch(r -> r.equals("socialPath=agent.a->agent.b->agent.c")),
                "INFLUENCE_GRAPH_SEARCH should discover multi-hop social path");
        assertTrue(influence.getRationale().stream().anyMatch(r -> r.equals("bridge=agent.b")));
        assertTrue(influence.getRationale().stream().anyMatch(r -> r.startsWith("qe=")),
                "Dialectical reasoning should evaluate under QE semantics");
    }

    @Test
    void targetScopedKnowledgeGatePreventsUnrelatedRumorFromUnlockingTargetIntrigue() {
        WorldSimState state = WorldSimState.builder().seed("gate-test").week(2).build();
        SimAgent actor = SimAgent.builder().id("agent.schemer").tier(ActorTier.A).build();
        SimAgent nobleA = SimAgent.builder().id("agent.nobleA").tier(ActorTier.A).build();
        SimAgent nobleB = SimAgent.builder().id("agent.nobleB").tier(ActorTier.A).build();
        state.getAgents().put(actor.getId(), actor);
        state.getAgents().put(nobleA.getId(), nobleA);
        state.getAgents().put(nobleB.getId(), nobleB);

        Rumor witnessAboutA = Rumor.builder()
                .id("rumor.w1").subject("agent.nobleA")
                .claimType(Rumor.ClaimType.witness_tampering)
                .summary("A key witness saw nobleA forge the ledger")
                .build();
        state.getRumors().put(witnessAboutA.getId(), witnessAboutA);
        RumorBelief belief = state.rumorBeliefOrCreate("agent.schemer", "rumor.w1");
        belief.setHeard(true);
        belief.setBelief(0.85);
        belief.setCertainty(0.85);
        belief.setOpinion(SimOpinion.of(0.8, 0.05, 0.15, 0.5));

        List<PlanGene> againstA = ActorKnowledgeGate.gateGenesForTarget(
                state, actor, "agent.nobleA", List.of(PlanGene.CoerceWitness));
        List<PlanGene> againstB = ActorKnowledgeGate.gateGenesForTarget(
                state, actor, "agent.nobleB", List.of(PlanGene.CoerceWitness));

        assertEquals(List.of(PlanGene.CoerceWitness), againstA,
                "Known witness rumor about nobleA should unlock CoerceWitness against nobleA");
        assertEquals(List.of(PlanGene.GatherInformation), againstB,
                "Unrelated witness rumor about nobleA must NOT unlock CoerceWitness against nobleB");
    }

    @Test
    void beliefReviserPurgesSoleDependentsAndDowngradesWeakenedFacts() {
        WorldSimState state = WorldSimState.builder().seed("tms-revise").week(6).build();
        SimAgent subject = SimAgent.builder().id("agent.lord").name("Lord").tier(ActorTier.A).build();
        state.getAgents().put(subject.getId(), subject);

        Rumor falseRumor = Rumor.builder()
                .id("rumor.false").subject("agent.lord")
                .claimType(Rumor.ClaimType.cowardice)
                .truthValue(0.2).evidenceQuality(0.3).scandalValue(0.6).build();
        state.getRumors().put(falseRumor.getId(), falseRumor);
        state.getActiveIncidents().add(ObservableIncident.builder()
                .id("inc.exculp").week(6).type("PublicRescue").visibility(0.9)
                .participants(List.of("agent.lord")).build());

        // Fact 1 depends ONLY on rumor.false (should be purged)
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("DerivedSole(agent.lord)").value(0.9).confidence(0.8)
                .supportingFactKeys(List.of("Rumor(rumor.false)")).observed(false).build());
        // Fact 2 depends on rumor.false AND an independent observation (should be weakened, not purged)
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("DerivedShared(agent.lord)").value(0.95).confidence(0.8)
                .supportingFactKeys(List.of("Rumor(rumor.false)", "ObservedFact(independent)")).observed(false).build());

        new TruthMaintenanceService().maintainTruth(state);

        assertFalse(state.getWorldFacts().stream().anyMatch(f -> "DerivedSole(agent.lord)".equals(f.getAtomKey())),
                "Solely-dependent derived fact must be purged");
        WorldFact shared = state.getWorldFacts().stream()
                .filter(f -> "DerivedShared(agent.lord)".equals(f.getAtomKey()))
                .findFirst().orElse(null);
        assertNotNull(shared, "Multi-support fact should remain present after weakening");
        assertTrue(state.getEventLedger().stream().anyMatch(e ->
                e.getType() == SimEvent.Type.BELIEF_REVISED && e.getPayload().containsKey("weakenedAtoms")));
    }

    @Test
    void quantitativeServiceSupportsScenarioAndSolveTargetWithoutMutatingState() {
        WorldSimState state = WorldSimState.builder().seed("quant-test").week(2).build();
        PolityState crown = PolityState.builder().id("polity.crown").legitimacy(0.60).debt(0.50).build();
        state.getMacro().getPolities().put(crown.getId(), crown);
        state.getMacro().setFaminePressure(0.40);
        state.getMacro().setWarPrevalence(0.30);
        state.getMacro().setTradeConnectivity(0.50);

        WorldQuantitativeScenarioService quant = new WorldQuantitativeScenarioService();
        Map<String, Object> scenario = quant.scenario(state, "Realm stability index",
                List.of(new QuantitativeQuery.Intervention(
                        QuantitativeQuery.MeasureSelector.text("Crown debt"),
                        QuantitativeQuery.Operation.SET, 0.10)));
        assertEquals("OK", scenario.get("status"));
        assertEquals(false, scenario.get("mutatedLiveState"));
        assertEquals(0.50, crown.getDebt(), 1e-9);

        Map<String, Object> solved = quant.solveTarget(
                state, "Realm stability index", "Crown debt", 0.65, 0.0, 1.0);
        assertEquals("OK", solved.get("status"));
        assertEquals(false, solved.get("mutatedLiveState"));
    }

    @Test
    void ruleWeightLearningSupportsMebnFeedbackAndQbafWeightLearning(@TempDir Path tempDir) {
        RuleWeightLearningService learner = new RuleWeightLearningService(new FileWeightStore(tempDir));
        WorldSimState state = WorldSimState.builder().seed("learn-test").week(1).build();

        double initial = learner.loadMebnPropagationStrength(99L);
        int v1 = learner.applyFeedback(99L, state, List.of(
                Map.of("kind", "mebn.betrayal", "plausible", true)));
        assertTrue(v1 >= 1);
        double raised = learner.loadMebnPropagationStrength(99L);
        assertTrue(raised > initial);

        NarrativeInferenceService narrative = new NarrativeInferenceService();
        narrative.setPropagationStrength(raised);
        assertEquals(raised, narrative.getPropagationStrength(), 1e-9);

        var qbafRes = learner.learnQbafWeights(99L, List.of(
                QbafWeightLearner.LabeledClaim.of("claim_a", 0.5, List.of(
                        EvidenceItem.pro("corroborated", 0.8, "dossier_support", List.of("e1"))),
                        AdjudicatedVerdict.Status.SUPPORTED),
                QbafWeightLearner.LabeledClaim.of("claim_b", 0.5, List.of(
                        EvidenceItem.con("refuted", 0.8, "dossier_refute", List.of("e2"))),
                        AdjudicatedVerdict.Status.REFUTED)
        ));
        assertFalse(qbafRes.effectiveWeights().isEmpty());
        assertFalse(learner.loadQbafWeights(99L).isEmpty());
    }

    @Test
    void sceneMotivationSystemReflectsHighBetrayalPosterior() {
        WorldSimState state = WorldSimState.builder().seed("scene-test").week(2).build();
        SimAgent a = SimAgent.builder().id("agent.a").name("A").tier(ActorTier.A).build();
        SimAgent b = SimAgent.builder().id("agent.b").name("B").tier(ActorTier.A).build();
        a.getLastPosteriors().put("WillBetray(agent.b)", 0.82);
        state.getAgents().put(a.getId(), a);
        state.getAgents().put(b.getId(), b);
        state.relationshipOrCreate("agent.a", "agent.b").setSuspicion(0.7);

        Scene scene = Scene.builder().id("s1").castIds(new ArrayList<>(List.of("agent.a", "agent.b"))).build();
        new SceneMotivationSystem().assignMotivations(state, scene, ScenePlan.builder().tension(0.6).build());
        assertTrue(scene.getMotivations().get("agent.a").contains("betray"));
    }
}
