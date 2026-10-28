package dev.elthoria.worldsim.grounding;

import ai.elthoria.worldsim.grounding.GroundingEntitySnapshot;
import ai.elthoria.worldsim.grounding.GroundingIssue;
import ai.elthoria.worldsim.grounding.NarrationGroundingPolicy;
import ai.elthoria.worldsim.grounding.NarrationGroundingReport;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NarrationGroundingPolicyTest {

    private final NarrationGroundingPolicy policy = new NarrationGroundingPolicy();

    @Test
    void reportsSimulationQuestAndGraphConflictsInStableOrder() {
        WorldSimState state = baseState();
        state.getAgents().put("agent.willem", agent(
                "agent.willem", "Willem Cross", AgentStatus.ACTIVE));
        state.getQuests().put("quest.9", QuestNode.builder()
                .id("quest.9")
                .name("The Sunken Gate")
                .status("resolved")
                .build());
        state.setGraphSnapshot(GraphSnapshot.builder()
                .claimDossiers(List.of(GraphSnapshot.ClaimDossierInsight.builder()
                        .subjectId("agent.bram")
                        .objectId("agent.willem")
                        .predicate("WillBetray")
                        .fusedScore(0.12)
                        .refuting(List.of("evt.a", "evt.b"))
                        .build()))
                .claimReports(List.of(GraphSnapshot.ClaimInconsistencyReport.builder()
                        .claimAtom("Poisoned(agent.bram, agent.willem)")
                        .contension(0.7)
                        .build()))
                .build());

        NarrationGroundingReport report = policy.validate(
                state,
                41L,
                "Ser Aldric Vane greets Mira Thorn in Ashfall March. Bram Oakhart swears "
                        + "The Sunken Gate still calls to him and whispers claim he will betray "
                        + "Willem Cross.",
                List.of());

        assertTrue(report.simAvailable());
        assertEquals(41L, report.simulationId());
        assertEquals(12, report.week());
        assertEquals(List.of(
                        "agent.aldric",
                        "agent.mira",
                        "region.ashfall",
                        "quest.9"),
                report.issues().stream()
                        .limit(4)
                        .map(GroundingIssue::entityId)
                        .toList());
        assertTrue(report.issues().stream().anyMatch(issue ->
                "claim".equals(issue.kind()) && issue.detail().contains("REFUTED")));
        assertTrue(report.issues().stream().anyMatch(issue ->
                "claim".equals(issue.kind()) && issue.detail().contains("CONTESTED")));
        assertTrue(report.mentions().contains("Bram Oakhart"));
    }

    @Test
    void campaignSnapshotsRespectSimulationPrecedence() {
        WorldSimState state = baseState();
        List<GroundingEntitySnapshot> campaign = List.of(
                snapshot("npc.1", "Captain Hessa", GroundingEntitySnapshot.Kind.NPC, "dead"),
                snapshot("npc.2", "Mira Thorn", GroundingEntitySnapshot.Kind.NPC, "dead"),
                snapshot("location.3", "Gullwatch Keep",
                        GroundingEntitySnapshot.Kind.LOCATION, "destroyed"),
                snapshot("location.4", "Silent Grotto",
                        GroundingEntitySnapshot.Kind.LOCATION, "hidden"));

        NarrationGroundingReport report = policy.validate(
                state,
                5L,
                "Captain Hessa waves from Gullwatch Keep while Mira Thorn rests; "
                        + "rumors speak of the Silent Grotto.",
                campaign);

        assertEquals(4, report.issueCount());
        assertTrue(report.issues().stream().anyMatch(issue ->
                "agent.mira".equals(issue.entityId())));
        assertFalse(report.issues().stream().anyMatch(issue ->
                "npc.2".equals(issue.entityId())));
        assertTrue(report.issues().stream().anyMatch(issue ->
                "npc.1".equals(issue.entityId())
                        && "contradiction".equals(issue.severity())));
        assertTrue(report.issues().stream().anyMatch(issue ->
                "location.3".equals(issue.entityId())));
        assertTrue(report.issues().stream().anyMatch(issue ->
                "location.4".equals(issue.entityId())));
    }

    @Test
    void resolvesUniqueNameTokensAndGroundsRelationshipTone() {
        WorldSimState state = baseState();
        state.getAgents().put("agent.willem", agent(
                "agent.willem", "Willem Cross", AgentStatus.ACTIVE));
        state.getRelationships()
                .computeIfAbsent("agent.bram", ignored -> new LinkedHashMap<>())
                .put("agent.willem", RelationshipVector.builder()
                        .trust(0.1)
                        .suspicion(0.8)
                        .build());

        NarrationGroundingReport surname = policy.validate(
                state, 1L, "Vane refuses to answer the summons.", List.of());
        assertTrue(surname.issues().stream().anyMatch(issue ->
                "agent.aldric".equals(issue.entityId())));

        NarrationGroundingReport relationship = policy.validate(
                state,
                1L,
                "Bram Oakhart greets his old friend Willem Cross with open arms.",
                List.of());
        assertTrue(relationship.issues().stream().anyMatch(issue ->
                "relationship".equals(issue.kind())
                        && issue.detail().contains("distrustful")));

        state.getAgents().put("agent.petra", agent(
                "agent.petra", "Petra Vane", AgentStatus.ACTIVE));
        NarrationGroundingReport ambiguous = policy.validate(
                state, 1L, "Vane refuses to answer the summons.", List.of());
        assertEquals(0, ambiguous.issueCount());
    }

    @Test
    void boundsIssuesAndMentionsForExternalConsumers() {
        WorldSimState state = WorldSimState.builder().week(2).build();
        IntStream.range(0, 30).forEach(index -> {
            String id = "agent." + String.format("%02d", index);
            String name = "GroundedPerson" + String.format("%02d", index);
            state.getAgents().put(id, agent(id, name, AgentStatus.DEAD));
        });
        String narration = String.join(
                " ",
                state.sortedAgentIds().stream()
                        .map(id -> state.getAgents().get(id).getName())
                        .toList());

        NarrationGroundingReport report = policy.validate(
                state, 9L, narration, List.of());

        assertEquals(8, report.issueCount());
        assertEquals(20, report.mentionCount());
        assertEquals("agent.00", report.issues().get(0).entityId());
        assertEquals("agent.07", report.issues().get(7).entityId());
    }

    @Test
    void blankNarrationProducesTheTypedEmptyReport() {
        NarrationGroundingReport report = policy.validate(
                baseState(), 1L, "  ", List.of());

        assertFalse(report.simAvailable());
        assertEquals(0, report.issueCount());
        assertEquals(0, report.mentionCount());
    }

    private WorldSimState baseState() {
        WorldSimState state = WorldSimState.builder()
                .seed("grounding-test")
                .week(12)
                .build();
        state.getAgents().put("agent.aldric", agent(
                "agent.aldric", "Ser Aldric Vane", AgentStatus.DEAD));
        state.getAgents().put("agent.mira", agent(
                "agent.mira", "Mira Thorn", AgentStatus.MISSING));
        state.getAgents().put("agent.bram", agent(
                "agent.bram", "Bram Oakhart", AgentStatus.ACTIVE));
        state.getRegions().put("region.ashfall", SimRegion.builder()
                .id("region.ashfall")
                .name("Ashfall March")
                .devastation(0.85)
                .build());
        return state;
    }

    private SimAgent agent(String id, String name, AgentStatus status) {
        return SimAgent.builder()
                .id(id)
                .name(name)
                .role(AgentRole.SIDE_NPC)
                .status(status)
                .build();
    }

    private GroundingEntitySnapshot snapshot(
            String id,
            String name,
            GroundingEntitySnapshot.Kind kind,
            String status) {
        return new GroundingEntitySnapshot(id, name, kind, status);
    }
}
