package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy.Action;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy.CampaignChangeInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldSimulationCampaignChangePolicyTest {

    @Test
    void classifiesUpsertsAndRetirementsWithoutPersistenceTypes() {
        WorldSimState state = WorldSimState.builder().seed("change-seed").build();
        state.getFactions().put("faction.ash", SimFaction.builder()
                .id("faction.ash")
                .sourceFactionOrganizationId(11L)
                .build());
        state.getAgents().put("agent.npc.ember", SimAgent.builder()
                .id("agent.npc.ember")
                .sourceNpcAgentId(22L)
                .build());

        WorldSimulationCampaignChangePolicy policy = new WorldSimulationCampaignChangePolicy();

        assertEquals(Action.UPSERT_REGION, policy.decide(state,
                new CampaignChangeInput("REGION", 1L, false, true, true)).action());
        assertEquals(Action.UPSERT_POI, policy.decide(state,
                new CampaignChangeInput("poi", 2L, false, true, true)).action());
        assertEquals(Action.UPSERT_NPC_AGENT, policy.decide(state,
                new CampaignChangeInput("npc_agent", 22L, false, true, true)).action());

        var factionRemoval = policy.decide(state,
                new CampaignChangeInput("faction", 11L, true, false, false));
        assertEquals(Action.REMOVE_FACTION, factionRemoval.action());
        assertEquals("faction.ash", factionRemoval.simulationEntityId());

        var npcRemoval = policy.decide(state,
                new CampaignChangeInput("npc_agent", 22L, false, true, false));
        assertEquals(Action.REMOVE_NPC_AGENT, npcRemoval.action());
        assertEquals("agent.npc.ember", npcRemoval.simulationEntityId());
    }

    @Test
    void rejectsUnsupportedAndStructuralDeletionChanges() {
        WorldSimState state = WorldSimState.builder().seed("change-seed").build();
        WorldSimulationCampaignChangePolicy policy = new WorldSimulationCampaignChangePolicy();

        assertEquals(Action.NOOP, policy.decide(state,
                new CampaignChangeInput("region", 1L, true, false, false)).action());
        assertEquals(Action.NOOP, policy.decide(state,
                new CampaignChangeInput("unknown", 1L, false, true, true)).action());
        assertEquals(Action.NOOP, policy.decide(state,
                new CampaignChangeInput("faction", 99L, true, false, false)).action());
    }
}
