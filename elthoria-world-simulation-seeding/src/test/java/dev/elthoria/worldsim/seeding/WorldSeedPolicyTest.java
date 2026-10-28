package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSeedOptions;
import ai.elthoria.worldsim.seeding.WorldSeedPolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSeedPolicyTest {

    private final WorldSeedPolicy policy = new WorldSeedPolicy();

    @Test
    void blankCanvasCreatesOnlyThePortableSimulationBaseline() {
        WorldSimState state = state("blank");

        policy.initializeBlankCanvas(
                state, new WorldSeedOptions("Empty Realm", 0), rng(state));

        assertEquals("Empty Realm", state.getMacro().getPolities().get("polity.primary").getName());
        assertEquals(1, state.getAgents().size());
        assertEquals(AgentRole.PARTY, state.getAgents().get("agent.party").getRole());
        assertEquals(1, state.getHouses().size());
        assertTrue(state.getRegions().isEmpty());
        assertTrue(state.getFactions().isEmpty());
        assertEquals(SimKeys.GOODS.size(),
                state.getMacro().getKingdomEconomy().getGoods().size());
    }

    @Test
    void generatedCompletionBuildsAReusableDeterministicFoundation() {
        WorldSimState first = state("generated");
        WorldSimState second = state("generated");
        WorldSeedOptions options = new WorldSeedOptions("Emberfall", 8);

        policy.completeGeneratedWorld(first, options, rng(first));
        policy.completeGeneratedWorld(second, options, rng(second));

        assertEquals(8, first.getAgents().size());
        assertEquals(3, first.getRegions().size());
        assertEquals(5, first.getFactions().size());
        assertEquals(3, first.getHouses().size());
        assertEquals("Emberfall Crown",
                first.getMacro().getPolities().get("polity.primary").getName());
        assertEquals(first, second);
        assertTrue(first.getAgents().keySet().stream().anyMatch(id -> id.startsWith("agent.gen.")));
        assertFalse(first.getAgents().get("agent.party").getTraits().isEmpty());
    }

    @Test
    void relationshipSeedingIsAvailableToExternalConsumers() {
        WorldSimState state = state("relationships");
        SimAgent party = SimAgent.builder()
                .id("agent.party")
                .name("The Party")
                .role(AgentRole.PARTY)
                .factionId("faction.shared")
                .build();
        SimAgent ally = SimAgent.builder()
                .id("agent.ally")
                .name("Ally")
                .role(AgentRole.ALLY)
                .factionId("faction.shared")
                .build();
        state.getAgents().put(party.getId(), party);
        state.getAgents().put(ally.getId(), ally);
        state.setParty(PartyState.builder().partyAgentId(party.getId()).build());

        policy.seedRelationships(state, rng(state));

        assertNotNull(state.getRelationships().get("agent.party").get("agent.ally"));
        assertEquals(0.6,
                state.getRelationships().get("agent.party").get("agent.ally").getAffinity(),
                1e-9);
        assertEquals(2, state.getRelationshipProvenance().size());
        assertTrue(state.getRelationshipProvenance().stream()
                .allMatch(provenance ->
                        provenance.getReason() == RelationshipProvenance.Reason.SameFaction));
    }

    @Test
    void agentVectorInitializationRemainsStableAcrossHosts() {
        SimAgent first = SimAgent.builder().id("agent.external").name("External").build();
        SimAgent second = SimAgent.builder().id("agent.external").name("External").build();

        policy.initializeAgentVectors(first, new SimRng("same-seed", "1", 0));
        policy.initializeAgentVectors(second, new SimRng("same-seed", "1", 0));

        assertEquals(first.getTraits(), second.getTraits());
        assertEquals(first.getNeeds(), second.getNeeds());
        assertEquals(first.getSkills(), second.getSkills());
        assertEquals(first.getResources(), second.getResources());
    }

    private WorldSimState state(String seed) {
        return WorldSimState.builder()
                .runId("run." + seed)
                .seed(seed)
                .build();
    }

    private SimRng rng(WorldSimState state) {
        return new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
    }
}
