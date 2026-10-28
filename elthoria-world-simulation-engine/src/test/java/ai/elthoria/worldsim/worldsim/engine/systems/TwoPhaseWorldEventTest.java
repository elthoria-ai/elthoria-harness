package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An event from the table arrives in two phases. What is locally, order-independently
 * true — this NPC is dead, this hero fell — is written the instant it happens, so the
 * GM and the players are never told a corpse is still walking. What the world makes of
 * it — rumor, grief, succession, aftershock — waits for the week to turn, where sorted
 * iteration and seeded RNG keep the same inputs producing the same world.
 *
 * <p>The seam between the two is {@code immediateApplied}: the tick must add the
 * reaction without rewriting the truth a second time.
 */
class TwoPhaseWorldEventTest {

    private final IngestionSystem system = new IngestionSystem();

    // ------------------------------------------------------------------
    // An NPC death
    // ------------------------------------------------------------------

    @Test
    void theDeathIsTrueAtOnceAndUnheardUntilTheWeekTurns() {
        WorldSimState state = worldWithAMournerFor(42L);
        InboundWorldEvent death = death(42L);

        assertTrue(system.applyImmediateEffects(state, death),
                "a death the world had not yet recorded is a real change");

        assertEquals(AgentStatus.DEAD, state.getAgents().get("agent.dead").getStatus());
        assertTrue(state.getAgents().get("agent.dead").getGoals().isEmpty(),
                "the dead pursue nothing");

        // Nobody has heard yet: no rumor, no grief, no ledger entry claiming otherwise.
        assertTrue(state.getRumors().isEmpty());
        assertEquals(0.0, stressOf(state, "agent.friend"));
        assertTrue(state.getRelationshipProvenance().isEmpty());
        assertTrue(hasEvent(state, SimEvent.Type.WORLD_EVENT_APPLIED_LIVE));
        assertFalse(hasEvent(state, SimEvent.Type.AGENT_DEATH_APPLIED));
    }

    @Test
    void theWeekTurnsAndTheWorldAnswersWithoutRewritingWhatIsAlreadyTrue() {
        WorldSimState state = worldWithAMournerFor(42L);
        InboundWorldEvent death = death(42L);
        system.applyImmediateEffects(state, death);
        state.getPendingWorldEvents().add(death);

        system.applyInboundWorldEvents(state);

        assertEquals(1, state.getRumors().size(), "word gets out exactly once");
        assertTrue(stressOf(state, "agent.friend") > 0.0, "the friend grieves");
        assertEquals(1, state.getRelationshipProvenance().size(),
                "one death, one grief — the local phase must not have run again");
        assertEquals(1, countEvents(state, SimEvent.Type.AGENT_DEATH_APPLIED));
        assertEquals(1, countEvents(state, SimEvent.Type.WORLD_EVENT_APPLIED_LIVE),
                "the live-apply entry is written on arrival, not repeated at the tick");
        assertTrue(state.getPendingWorldEvents().isEmpty(), "the queue drains");
    }

    @Test
    void anEventThatNeverWentThroughTheLivePathStillGetsBothHalvesAtTheTick() {
        // GM-queued events that predate live application, or arrive while the sim is
        // mid-tick, must still land whole.
        WorldSimState state = worldWithAMournerFor(42L);
        state.getPendingWorldEvents().add(death(42L));

        system.applyInboundWorldEvents(state);

        assertEquals(AgentStatus.DEAD, state.getAgents().get("agent.dead").getStatus());
        assertEquals(1, state.getRumors().size());
        assertTrue(stressOf(state, "agent.friend") > 0.0);
    }

    @Test
    void theSameArrivalCannotBeAppliedLiveTwice() {
        WorldSimState state = worldWithAMournerFor(42L);
        InboundWorldEvent death = death(42L);

        assertTrue(system.applyImmediateEffects(state, death));
        int ledgerAfterFirst = state.getEventLedger().size();

        assertFalse(system.applyImmediateEffects(state, death),
                "a second delivery of the same event changes nothing");
        assertEquals(ledgerAfterFirst, state.getEventLedger().size());
    }

    @Test
    void aDeathTheWorldAlreadyKnewAboutIsNotANewFact() {
        WorldSimState state = worldWithAMournerFor(42L);
        state.getAgents().get("agent.dead").setStatus(AgentStatus.DEAD);

        assertFalse(system.applyImmediateEffects(state, death(42L)),
                "already dead is not a change worth persisting or pushing");
        assertTrue(state.getEventLedger().isEmpty());
    }

    // ------------------------------------------------------------------
    // A fallen party member
    // ------------------------------------------------------------------

    @Test
    void aFallenHeroIsRecordedAtOnceAndMournedWhenTheWeekTurns() {
        WorldSimState state = worldWithAParty();
        double notorietyBefore = state.getParty().getNotoriety();
        InboundWorldEvent fell = InboundWorldEvent.builder()
                .id("we.party.1")
                .type(InboundWorldEvent.Type.PARTY_MEMBER_DEATH)
                .characterId(7L)
                .severity(0.85)
                .build();

        assertTrue(system.applyImmediateEffects(state, fell));

        // The sheet and the sim agree immediately, by character id and by name.
        assertEquals("dead", state.getParty().getMemberStatuses().get(7L));
        assertTrue(state.getParty().getFallenMemberNames().contains("Sera"),
                "the name comes off the seeded roster when the event does not carry it");
        assertTrue(hasEvent(state, SimEvent.Type.PARTY_MEMBER_DEATH_APPLIED));
        assertTrue(state.getRumors().isEmpty(), "the world has not heard yet");
        assertEquals(notorietyBefore, state.getParty().getNotoriety());

        state.getPendingWorldEvents().add(fell);
        system.applyInboundWorldEvents(state);

        assertEquals(1, state.getRumors().size());
        assertEquals("agent.party", state.getRumors().values().iterator().next().getSubject(),
                "the tale is told about the party");
        assertTrue(state.getParty().getNotoriety() > notorietyBefore,
                "the party is now the subject of a story");
        assertTrue(stressOf(state, "agent.friend") > 0.0, "their ally grieves");
        assertEquals(1, countEvents(state, SimEvent.Type.PARTY_MEMBER_DEATH_APPLIED),
                "the fall is recorded once, not once per phase");
    }

    @Test
    void aStatusThatIsNotADeathTouchesTheRosterWithoutStirringTheWorld() {
        WorldSimState state = worldWithAParty();
        InboundWorldEvent retired = InboundWorldEvent.builder()
                .id("we.party.2")
                .type(InboundWorldEvent.Type.PARTY_MEMBER_STATUS)
                .characterId(7L)
                .memberStatus("retired")
                .severity(0.3)
                .build();

        assertTrue(system.applyImmediateEffects(state, retired));
        assertEquals("retired", state.getParty().getMemberStatuses().get(7L));
        assertTrue(state.getParty().getFallenMemberNames().isEmpty());

        state.getPendingWorldEvents().add(retired);
        system.applyInboundWorldEvents(state);

        assertTrue(state.getRumors().isEmpty(),
                "leaving the road quietly is not news; only death and disappearance are");
    }

    // ------------------------------------------------------------------

    /** Two NPCs who trust each other, one of them linked to campaign NPC {@code npcId}. */
    private WorldSimState worldWithAMournerFor(Long npcId) {
        WorldSimState state = WorldSimState.builder()
                .seed("two-phase-test")
                .runId("run.two-phase-test")
                .week(3)
                .build();
        state.getAgents().put("agent.dead", SimAgent.builder()
                .id("agent.dead")
                .name("Barin the Steward")
                .role(AgentRole.SIDE_NPC)
                .sourceNpcId(npcId)
                .build());
        state.getAgents().put("agent.friend", SimAgent.builder()
                .id("agent.friend")
                .name("Halda")
                .role(AgentRole.SIDE_NPC)
                .build());
        state.relationshipOrCreate("agent.friend", "agent.dead").setTrust(0.8);
        return state;
    }

    /** A party of one known hero, with an ally in the world who cares about them. */
    private WorldSimState worldWithAParty() {
        WorldSimState state = WorldSimState.builder()
                .seed("two-phase-party-test")
                .runId("run.two-phase-party-test")
                .week(5)
                .build();
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party")
                .name("The Party")
                .role(AgentRole.SIDE_NPC)
                .build());
        state.getAgents().put("agent.friend", SimAgent.builder()
                .id("agent.friend")
                .name("Halda")
                .role(AgentRole.SIDE_NPC)
                .build());
        state.relationshipOrCreate("agent.friend", "agent.party").setTrust(0.7);

        assertNotNull(state.getParty(), "a state always carries a party record");
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().getMemberCharacterIds().add(7L);
        state.getParty().getMemberNames().add("Sera");
        return state;
    }

    private InboundWorldEvent death(Long npcId) {
        return InboundWorldEvent.builder()
                .id("we.death.1")
                .type(InboundWorldEvent.Type.NPC_DEATH)
                .npcId(npcId)
                .severity(0.9)
                .description("Cut down at the ford.")
                .build();
    }

    private double stressOf(WorldSimState state, String agentId) {
        return state.getAgents().get(agentId).getNeeds().getOrDefault("stress", 0.0);
    }

    private boolean hasEvent(WorldSimState state, SimEvent.Type type) {
        return countEvents(state, type) > 0;
    }

    private long countEvents(WorldSimState state, SimEvent.Type type) {
        return state.getEventLedger().stream()
                .filter(e -> e.getType() == type)
                .count();
    }
}
