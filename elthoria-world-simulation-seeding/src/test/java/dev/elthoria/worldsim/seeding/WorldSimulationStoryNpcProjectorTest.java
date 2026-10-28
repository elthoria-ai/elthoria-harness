package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationStoryNpcProjector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationStoryNpcProjectorTest {

    @Test
    void promotesStoryNpcWithNeutralInputAndDeterministicDevelopment() {
        WorldSimState state = WorldSimState.builder()
                .seed("story-npc-seed")
                .build();
        WorldSimulationStoryNpcProjector projector = new WorldSimulationStoryNpcProjector();

        var agent = projector.promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        42L,
                        "Mara",
                        "missing",
                        true,
                        true,
                        true,
                        true,
                        true,
                        8,
                        "combat diplomacy arcane spell"),
                new SimRng("story-npc-seed", state.getSimConfigVersion(), state.getWeek()));

        assertEquals("agent.npc.42", agent.getId());
        assertEquals("Mara", agent.getName());
        assertEquals(AgentRole.ALLY, agent.getRole());
        assertEquals(ActorTier.B, agent.getTier());
        assertEquals(AgentStatus.MISSING, agent.getStatus());
        assertTrue(agent.isPersistent());
        assertTrue(agent.getImportanceTags().contains("story_npc"));
        assertTrue(agent.getImportanceTags().contains("backstory"));
        assertTrue(agent.getImportanceTags().contains("companion"));
        assertTrue(agent.getImportanceTags().contains("mythic"));
        assertTrue(agent.getExperience().containsKey("danger"));
        assertTrue(agent.getSkills().get("swordplay") > 0.3);
        assertEquals(AgentContinuity.PartyPredisposition.Friendly,
                agent.getContinuity().getPartyPredisposition());
    }

    @Test
    void rejectsNonStoryAndDeadRowsAndDoesNotDuplicateStableIds() {
        WorldSimState state = WorldSimState.builder()
                .seed("story-npc-seed")
                .build();
        WorldSimulationStoryNpcProjector projector = new WorldSimulationStoryNpcProjector();
        SimRng rng = new SimRng("story-npc-seed", state.getSimConfigVersion(), state.getWeek());

        assertNull(projector.promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        1L, "Generic", "", false, false, false, false, false, 0, ""),
                rng));
        assertNull(projector.promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        2L, "Dead", "dead", true, false, false, false, false, 0, ""),
                rng));

        var first = projector.promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        3L, "Rival", "hostile", false, false, false, false, false, 0, ""),
                rng);
        assertEquals(AgentRole.ANTAGONIST_CANDIDATE, first.getRole());
        assertNull(projector.promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        3L, "Rival", "hostile", false, false, false, false, false, 0, ""),
                rng));
    }
}
