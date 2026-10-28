package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.fol.MebnInferenceService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NarrativeInferenceServiceTest {

    private final NarrativeInferenceService service = new NarrativeInferenceService();
    private final GraphReasoningSystem graphSystem = new GraphReasoningSystem();

    @Test
    void betrayalEventProducesMebnRumorAndWorldFact() {
        WorldSimState state = baseState();
        state.appendEvent(SimEvent.builder()
                .id("evt.betrayal.1")
                .type(SimEvent.Type.WORLD_EVENT_INGESTED)
                .targetId("agent.victim")
                .severity(0.8)
                .payload(Map.of("description", "Lady Mira was betrayed by a double agent."))
                .build());

        service.runNarrativeInference(state, graphSystem);

        assertTrue(state.getRumors().keySet().stream()
                        .anyMatch(id -> id.equals("rum.mebn.betrayal.3.evt.betrayal.1.agent.suspect")),
                "betrayal event should create deterministic non-death MEBN rumor id");
        assertTrue(state.getWorldFacts().stream()
                        .anyMatch(fact -> "mebn.betrayal.evt.betrayal.1.agent.suspect".equals(fact.getAtomKey()))
                        && state.getWorldFacts().stream().anyMatch(fact -> fact.getSupportingRuleIds().contains("mebn.propagation.betrayal")),
                "betrayal event should project a typed MEBN world fact");
    }

    @Test
    void betrayalProjectsActualMebnPosteriorWhenStructuralScoreIsBelowThreshold() {
        WorldSimState state = baseState();
        state.getRelationships().get("agent.victim").put("agent.suspect", weakRelationship());
        state.getRelationships().get("agent.suspect").put("agent.victim", weakRelationship());
        state.appendEvent(SimEvent.builder()
                .id("evt.betrayal.mebn")
                .type(SimEvent.Type.WORLD_EVENT_INGESTED)
                .targetId("agent.victim")
                .payload(Map.of("description", "Lady Mira was betrayed by a double agent."))
                .build());

        service.runNarrativeInference(state, graphSystem);

        WorldFact projected = state.getWorldFacts().stream()
                .filter(fact -> "mebn.betrayal.evt.betrayal.mebn.agent.suspect".equals(fact.getAtomKey()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("MEBN propagation posterior was not projected"));
        assertTrue(projected.getValue() > 0.55,
                "atom-key evidence should produce an actual propagation posterior, not the weak structural score: "
                        + projected.getValue());
    }

    @Test
    void propagationEngineReturnsGroundedPosteriorsAndRespondsToAtomEvidence() {
        WorldSimState state = baseState();
        GraphReasoningSystem.Build build = graphSystem.buildGraph(state);
        MebnInferenceService mebn = new MebnInferenceService();
        var theory = MebnInferenceService.buildPropagationTheory(
                build.graph, "agent", "relationship", "exploitsBetrayal", 0.6);

        Map<String, Double> withEvidence = mebn.infer(
                build.graph, theory, Map.of("exploitsBetrayal(agent.victim)", 1));
        Map<String, Double> withoutEvidence = mebn.infer(
                build.graph, theory, Map.of("exploitsBetrayal(agent.victim)", 0));

        String rooted = "exploitsBetrayal(agent.victim)";
        String propagated = "exploitsBetrayalProp(agent.suspect)";
        assertFalse(withEvidence.isEmpty(), "MEBN should return grounded posteriors");
        assertTrue(withEvidence.containsKey(rooted),
                "atom-key evidence should address the rooted predicate: " + withEvidence.keySet());
        assertTrue(withEvidence.containsKey(propagated),
                "relationship propagation should ground the suspect target: " + withEvidence.keySet());
        assertTrue(withoutEvidence.containsKey(propagated),
                "the same grounded target should remain queryable without positive evidence");
        assertTrue(withEvidence.get(propagated) > withoutEvidence.get(propagated),
                "atom-key evidence should raise the propagated posterior");
    }

    @Test
    void deathEventDoesNotUseNewEventKindNamespace() {
        WorldSimState state = baseState();
        state.appendEvent(SimEvent.builder()
                .id("evt.death.1")
                .type(SimEvent.Type.AGENT_DEATH_APPLIED)
                .actorId("agent.victim")
                .severity(0.8)
                .build());

        service.runNarrativeInference(state, graphSystem);

        assertTrue(state.getRumors().keySet().stream().noneMatch(id -> id.startsWith("rum.mebn.death.")),
                "death path should not move to the new event-kind rumor namespace");
        assertTrue(state.getWorldFacts().stream().noneMatch(fact -> fact.getAtomKey().startsWith("mebn.death.")),
                "death path should not move to the new event-kind fact namespace");
    }

    private WorldSimState baseState() {
        WorldSimState state = WorldSimState.builder().seed("narrative_mebn").week(3).build();
        state.getAgents().put("agent.victim", SimAgent.builder()
                .id("agent.victim")
                .name("Lady Mira")
                .build());
        state.getAgents().put("agent.suspect", SimAgent.builder()
                .id("agent.suspect")
                .name("Lord Corvin")
                .build());
        state.getRelationships().computeIfAbsent("agent.victim", ignored -> new java.util.LinkedHashMap<>())
                .put("agent.suspect", strongRelationship());
        state.getRelationships().computeIfAbsent("agent.suspect", ignored -> new java.util.LinkedHashMap<>())
                .put("agent.victim", strongRelationship());
        return state;
    }

    private RelationshipVector strongRelationship() {
        return RelationshipVector.builder()
                .trust(0.95)
                .affinity(0.95)
                .respect(0.8)
                .build();
    }

    private RelationshipVector weakRelationship() {
        return RelationshipVector.builder()
                .trust(0.0)
                .affinity(0.0)
                .respect(0.2)
                .build();
    }
}
