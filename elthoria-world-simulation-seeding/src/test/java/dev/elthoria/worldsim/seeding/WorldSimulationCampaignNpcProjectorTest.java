package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignNpcProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignNpcProjector.CampaignNpcInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationCampaignNpcProjectorTest {

    @Test
    void projectsRegisteredNpcAgentAndDevelopmentSignalsWithoutPersistenceTypes() {
        WorldSimState state = WorldSimState.builder()
                .seed("npc-seed")
                .build();
        WorldSimulationCampaignNpcProjector projector = new WorldSimulationCampaignNpcProjector();

        var agent = projector.upsert(state, new CampaignNpcInput(
                42L,
                9L,
                "Captain Ember",
                "ANTAGONIST",
                -75,
                "control the gate",
                "guard the gate",
                "prepare an ambush",
                "knows the patrol route",
                "keeps a sealed letter",
                "owes the blacksmith",
                "FULLY_AUTONOMOUS",
                "EVERY_SCENE",
                true,
                false,
                true,
                true,
                8,
                "combat diplomacy arcane spell"),
                new SimRng("npc-seed", state.getSimConfigVersion(), state.getWeek()));

        assertEquals("agent.npc.42", agent.getId());
        assertEquals("Captain Ember", agent.getName());
        assertEquals(AgentRole.ANTAGONIST_CANDIDATE, agent.getRole());
        assertEquals(ActorTier.A, agent.getTier());
        assertEquals(42L, agent.getSourceNpcId());
        assertEquals(9L, agent.getSourceNpcAgentId());
        assertTrue(agent.isPersistent());
        assertTrue(agent.getImportanceTags().contains("autonomous"));
        assertTrue(agent.getImportanceTags().contains("frequent_decisions"));
        assertTrue(agent.getImportanceTags().contains("mythic"));
        assertTrue(agent.getExperience().containsKey("danger"));
        assertTrue(agent.getSkills().get("swordplay") > 0.3);
        assertTrue(agent.getSkills().get("charisma") > 0.3);
        assertEquals(AgentContinuity.ActionState.Guarding,
                agent.getContinuity().getCurrentActionState());
        assertEquals(AgentContinuity.PartyPredisposition.Hostile,
                agent.getContinuity().getPartyPredisposition());
        assertTrue(agent.getGoals().stream().anyMatch(goal ->
                "goal.custom.control_the_gate".equals(goal.getGoalId())));

        var updated = projector.upsert(state, new CampaignNpcInput(
                42L, 10L, "Ember", "ALLY", 70,
                null, null, null, null, null, null,
                "CONTROLLED", "MANUAL", false, true, false, false, 0, ""),
                new SimRng("npc-seed", state.getSimConfigVersion(), state.getWeek()));
        assertEquals(agent, updated);
        assertEquals("Ember", updated.getName());
        assertEquals(AgentRole.ALLY, updated.getRole());
        assertEquals(10L, updated.getSourceNpcAgentId());
        assertEquals(AgentContinuity.PartyPredisposition.Devoted,
                updated.getContinuity().getPartyPredisposition());
    }
}
