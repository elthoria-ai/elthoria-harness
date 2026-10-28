package dev.elthoria.worldsim.social;

import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.CollapseState;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.PublicVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSolver;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.social.WorldSimulationSocialDirectoryProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationSocialDirectoryProjectorTest {

    @Test
    void projectsAStableBoundedPeopleAndFactionsDirectoryFromOneStateRead() {
        WorldSimulationSocialDirectory result = WorldSimulationSocialDirectoryProjector.project(9L, state());

        assertEquals(WorldSimulationSocialDirectory.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertEquals(6, result.week());
        assertEquals("The Company", result.party().label());
        assertEquals(2, result.summary().agentCount());
        assertEquals(2, result.summary().activeAgentCount());
        assertEquals(1, result.summary().persistentAgentCount());
        assertEquals(2, result.summary().factionCount());
        assertEquals(1, result.summary().strainedFactionCount());
        assertEquals(1, result.summary().hostileRelationCount());

        WorldSimulationSocialDirectory.Agent mara = result.agents().stream()
                .filter(agent -> "npc.mara".equals(agent.id()))
                .findFirst().orElseThrow();
        assertEquals("Mara", mara.name());
        assertEquals("Ash Guild", mara.primaryFaction().label());
        assertEquals("North Reach", mara.location().label());
        assertEquals("Investigating the ash road", mara.continuity().currentAction());
        assertEquals("Secure ash road", mara.goals().get(0).label());
        assertEquals("UTILITY_POLICY", mara.selectedPlan().solver());
        assertEquals("Ash Guild", mara.selectedPlan().target().label());
        assertEquals(0.87, mara.selectedPlan().score().total());

        WorldSimulationSocialDirectory.Faction faction = result.factions().stream()
                .filter(item -> "faction.ash".equals(item.id()))
                .findFirst().orElseThrow();
        assertEquals("Mara", faction.head().label());
        assertEquals("Crisis", faction.collapse().stage());
        assertEquals("North Reach", faction.territories().get(0).label());

        assertEquals("Ash Guild", result.relations().get(0).source().label());
        assertEquals("Hostile", result.relations().get(0).stance());
        assertThrows(UnsupportedOperationException.class,
                () -> result.agents().add(mara));
        assertThrows(UnsupportedOperationException.class,
                () -> mara.skills().put("stealth", 1.0));
    }

    @Test
    void returnsAnEmptyVersionedDirectoryWhenStateIsUnavailable() {
        WorldSimulationSocialDirectory result = WorldSimulationSocialDirectoryProjector.project(4L, null);

        assertEquals(4L, result.simulationId());
        assertTrue(result.agents().isEmpty());
        assertTrue(result.factions().isEmpty());
        assertTrue(result.relations().isEmpty());
    }

    private WorldSimState state() {
        PolicyProposal proposal = PolicyProposal.builder()
                .proposalId("plan.mara")
                .actorId("npc.mara")
                .goalId("goal.secure_ash_road")
                .targetId("faction.ash")
                .solver(SimSolver.UTILITY_POLICY)
                .accepted(true)
                .scores(PolicyProposal.Scores.builder()
                        .total(0.87)
                        .risk(0.2)
                        .utility(0.9)
                        .plausibility(0.8)
                        .dialecticalStrength(0.75)
                        .build())
                .rationale(List.of("The guild controls the safest crossing."))
                .build();
        PolicyArbitration arbitration = PolicyArbitration.builder()
                .week(6)
                .selectedProposalId("plan.mara")
                .selectedGoalId("goal.secure_ash_road")
                .selectedSolver(SimSolver.UTILITY_POLICY)
                .proposals(List.of(proposal))
                .build();

        SimAgent party = SimAgent.builder()
                .id("party")
                .name("The Company")
                .importance(1.0)
                .build();
        SimAgent mara = SimAgent.builder()
                .id("npc.mara")
                .name("Mara")
                .factionId("faction.ash")
                .locationId("region.north")
                .persistent(true)
                .importance(0.9)
                .publicVector(PublicVector.builder()
                        .attention(0.7).scandal(0.1).virtue(0.8).build())
                .continuity(AgentContinuity.builder()
                        .currentActionLabel("Investigating the ash road")
                        .partyPredisposition(AgentContinuity.PartyPredisposition.Wary)
                        .targetId("faction.ash")
                        .build())
                .goals(List.of(AgentGoal.builder()
                        .goalId("goal.secure_ash_road")
                        .priority(0.9)
                        .targetId("faction.ash")
                        .build()))
                .skills(Map.of("investigation", 0.9))
                .lastPosteriors(Map.of("ash.road.safe", 0.72))
                .lastArbitration(arbitration)
                .build();

        SimFaction ash = SimFaction.builder()
                .id("faction.ash")
                .name("Ash Guild")
                .headAgentId("npc.mara")
                .influence(0.8)
                .territoryRegionIds(List.of("region.north"))
                .collapseState(CollapseState.builder()
                        .stage(CollapseState.Stage.Crisis)
                        .cause(CollapseState.Cause.DebtDefault)
                        .risk(0.75)
                        .recoverability(0.4)
                        .build())
                .build();
        SimFaction crown = SimFaction.builder()
                .id("faction.crown")
                .name("The Crown")
                .influence(0.7)
                .build();
        FactionRelation relation = FactionRelation.builder()
                .id("ash->crown")
                .sourceFactionId("faction.ash")
                .targetFactionId("faction.crown")
                .kind(FactionRelation.Kind.Rivalry)
                .stance(FactionRelation.Stance.Hostile)
                .tension(0.9)
                .cooperation(0.1)
                .build();

        return WorldSimState.builder()
                .week(6)
                .party(PartyState.builder().partyAgentId("party").build())
                .agents(Map.of("party", party, "npc.mara", mara))
                .factions(Map.of("faction.ash", ash, "faction.crown", crown))
                .factionRelations(Map.of("ash->crown", relation))
                .regions(Map.of("region.north", SimRegion.builder()
                        .id("region.north").name("North Reach").build()))
                .build();
    }
}
