package dev.elthoria.worldsim.network;

import ai.elthoria.contracts.simulation.WorldSimulationNetwork;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.network.WorldSimulationNetworkProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationNetworkProjectorTest {

    @Test
    void projectsRelationshipsAndGraphWithoutHostServices() {
        WorldSimulationNetwork result = WorldSimulationNetworkProjector.project(9L, state());

        assertEquals(WorldSimulationNetwork.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertEquals(6, result.week());
        assertEquals("The Company", result.party().label());
        assertEquals(3, result.summary().relationshipCount());
        assertEquals(1, result.summary().partyConnectionCount());
        assertTrue(result.summary().graphAvailable());
        assertEquals("Mara", result.partyRelationships().get(0).name());
        assertEquals(0.2, result.partyRelationships().get(0).towardParty().trust());
        assertEquals("Orin", result.strongestRelationships().get(0).toAgentName());
        assertEquals("IncidentEffect", result.strongestRelationships().get(0).provenanceReason());
        assertEquals(2, result.graph().nodes().size());
        assertEquals("Knows(npc.mara,secret.road)", result.graph().facts().get(0).atomKey());
        assertEquals(1, result.graph().claimReports().size());
        assertThrows(UnsupportedOperationException.class,
                () -> result.graph().nodes().add(result.graph().nodes().get(0)));
    }

    @Test
    void returnsEmptyGraphWhenStateHasNoSnapshot() {
        WorldSimState state = WorldSimState.builder()
                .week(0)
                .party(PartyState.builder().partyAgentId("party").build())
                .agents(Map.of("party", SimAgent.builder().id("party").name("The party").build()))
                .build();

        WorldSimulationNetwork result = WorldSimulationNetworkProjector.project(2L, state);

        assertFalse(result.graph().available());
        assertEquals(0, result.graph().week());
        assertTrue(result.graph().nodes().isEmpty());
        assertTrue(result.partyRelationships().isEmpty());
    }

    private WorldSimState state() {
        SimAgent party = SimAgent.builder().id("party").name("The Company").build();
        SimAgent mara = SimAgent.builder()
                .id("npc.mara")
                .name("Mara")
                .continuity(AgentContinuity.builder()
                        .currentActionLabel("Investigating the ash road")
                        .partyPredisposition(AgentContinuity.PartyPredisposition.Wary)
                        .build())
                .build();
        SimAgent orin = SimAgent.builder().id("npc.orin").name("Orin").build();

        RelationshipVector maraToParty = RelationshipVector.builder()
                .trust(0.2).suspicion(0.8).fear(0.4).build();
        RelationshipVector partyToMara = RelationshipVector.builder()
                .trust(0.9).affinity(0.8).respect(0.8).build();
        RelationshipVector maraToOrin = RelationshipVector.builder()
                .trust(0.1).suspicion(0.9).envy(0.7).build();

        GraphSnapshot graph = GraphSnapshot.builder()
                .week(6)
                .pslUsed(true)
                .groundRuleCount(14)
                .beliefContension(0.3)
                .beliefConflictCount(1)
                .nodes(List.of(
                        GraphSnapshot.Node.builder()
                                .id("npc.mara").type("agent").label("Mara")
                                .weight(0.8).tags(List.of("watcher")).build(),
                        GraphSnapshot.Node.builder()
                                .id("secret.road").type("secret").label("Ash-road pact")
                                .weight(0.7).build()))
                .edges(List.of(GraphSnapshot.Edge.builder()
                        .id("edge.knowledge").from("npc.mara").to("secret.road")
                        .type("secret_tie").weight(0.9).build()))
                .communities(Map.of("npc.mara", 1, "secret.road", 1))
                .influenceResults(List.of(GraphSnapshot.Influence.builder()
                        .id("influence.road").sourceNodeId("secret.road")
                        .targetAgentId("npc.mara").targetAgentName("Mara")
                        .informationKind("secret").affectedness(0.8).build()))
                .derivedFacts(List.of(WorldFact.builder()
                        .atomKey("Knows(npc.mara,secret.road)")
                        .confidence(0.95).week(6).build()))
                .claimReports(List.of(GraphSnapshot.ClaimInconsistencyReport.builder()
                        .claimAtom("Open(ash.road)").contension(0.7).blame(2).build()))
                .build();

        return WorldSimState.builder()
                .week(6)
                .party(PartyState.builder().partyAgentId("party").build())
                .agents(Map.of("party", party, "npc.mara", mara, "npc.orin", orin))
                .relationships(Map.of(
                        "npc.mara", Map.of("party", maraToParty, "npc.orin", maraToOrin),
                        "party", Map.of("npc.mara", partyToMara)))
                .relationshipProvenance(List.of(
                        RelationshipProvenance.builder()
                                .fromAgentId("npc.mara").toAgentId("npc.orin")
                                .reason(RelationshipProvenance.Reason.RandomAcquaintance)
                                .detail("They met on the road").week(2).build(),
                        RelationshipProvenance.builder()
                                .fromAgentId("npc.mara").toAgentId("npc.orin")
                                .reason(RelationshipProvenance.Reason.IncidentEffect)
                                .detail("A broken promise").week(5).build()))
                .graphSnapshot(graph)
                .build();
    }
}
