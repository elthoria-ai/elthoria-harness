package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationPartyProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationPartyProjector.PartyMemberInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationPartyProjectorTest {

    @Test
    void projectsMembersAndScalesPartyCapabilityDeterministically() {
        WorldSimState state = WorldSimState.builder()
                .seed("party-seed")
                .build();
        state.getParty().setPartyAgentId("agent.party");
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party")
                .name("The Party")
                .role(AgentRole.PARTY)
                .build());

        new WorldSimulationPartyProjector().project(state, List.of(
                new PartyMemberInput(20L, "Zara", 8),
                new PartyMemberInput(10L, "Ari", 4)));

        assertEquals(List.of(10L, 20L), state.getParty().getMemberCharacterIds());
        assertEquals(List.of("Ari", "Zara"), state.getParty().getMemberNames());
        assertEquals(6.0, state.getParty().getPartyLevel());
        assertEquals("The Party (Ari, Zara)", state.partyAgent().getName());
        assertTrue(state.partyAgent().getSkills().get("swordplay") > 0.3);
        assertTrue(state.partyAgent().getResources().get("reputation") > 0.3);
    }
}
