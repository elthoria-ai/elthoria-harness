package dev.elthoria.worldsim.conflict;

import ai.elthoria.contracts.simulation.WorldSimulationConflict;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DeadlineState;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.PredicamentSnapshot;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.conflict.WorldSimulationConflictProjector;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationConflictProjectorTest {

    @Test
    void projectsAStableConflictWeekAcrossPressureAndPredicaments() {
        WorldSimulationConflict result = WorldSimulationConflictProjector.project(9L, state());

        assertEquals(WorldSimulationConflict.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertEquals(6, result.week());
        assertEquals(2, result.summary().activePressureCount());
        assertEquals(0.9, result.summary().peakMagnitude());
        assertEquals(1, result.summary().partyReachableConflictCount());
        assertEquals("pressure.war", result.pressures().get(0).id());
        assertEquals("situation.bridge", result.situations().get(0).id());
        assertEquals("deadline.treaty", result.deadlines().get(0).id());
        assertEquals("Pending", result.consequences().get(0).status());
        assertTrue(result.hierarchy().available());
        assertEquals("Local", result.hierarchy().nodes().get(1).scope());
        assertEquals("The bridge must hold", result.hierarchy().nodes().get(1).playerVisibleConflict());
        assertEquals("The party", result.hierarchy().nodes().get(1).touchpoints().get(0).label());

        assertThrows(UnsupportedOperationException.class,
                () -> result.pressures().add(result.pressures().get(0)));
        assertThrows(UnsupportedOperationException.class,
                () -> result.hierarchy().nodes().get(1).sourceTags().add("hidden"));
    }

    @Test
    void marksAnUngeneratedHierarchyWithoutFailingTheConflictProjection() {
        WorldSimulationConflict result = WorldSimulationConflictProjector.project(2L, WorldSimState.builder().week(0).build());

        assertEquals(0, result.summary().hierarchyNodeCount());
        assertTrue(result.hierarchy().nodes().isEmpty());
        assertEquals(false, result.hierarchy().available());
    }

    private WorldSimState state() {
        PressurePacket war = PressurePacket.builder()
                .id("pressure.war")
                .source(PressurePacket.Source.war)
                .magnitude(0.9)
                .urgency(0.8)
                .tags(List.of("frontier"))
                .affectedFactions(List.of("faction.wardens"))
                .build();
        PressurePacket rumor = PressurePacket.builder()
                .id("pressure.rumor")
                .source(PressurePacket.Source.rumor)
                .magnitude(0.4)
                .urgency(0.5)
                .build();
        CharacterSituation situation = CharacterSituation.builder()
                .id("situation.bridge")
                .source(CharacterSituation.Source.war)
                .title("Hold the Ash Bridge")
                .summary("The wardens are running out of time.")
                .stakes("The bridge must hold")
                .sourcePressurePacketId("pressure.war")
                .sourcePressureTags(List.of("frontier"))
                .intensity(0.85)
                .urgency(0.9)
                .affectedFactionIds(List.of("faction.wardens"))
                .build();
        DeadlineState deadline = DeadlineState.builder()
                .id("deadline.treaty")
                .ownerId("faction.wardens")
                .targetId("faction.legion")
                .currentDeadlineWeek(7)
                .pressure(0.8)
                .tags(List.of("diplomacy"))
                .build();
        DelayedConsequence consequence = DelayedConsequence.builder()
                .id("consequence.bridge")
                .status(DelayedConsequence.Status.Pending)
                .scope(DelayedConsequence.Scope.Province)
                .kind(DelayedConsequence.Kind.WarMobilizationAftershock)
                .sourcePressureSource(PressurePacket.Source.war)
                .targetId("region.ash")
                .urgency(0.7)
                .maturesWeek(8)
                .tags(List.of("aftershock"))
                .build();

        PredicamentSnapshot.Node global = PredicamentSnapshot.Node.builder()
                .id("predicament.global")
                .scope(PredicamentSnapshot.Scope.Global)
                .label("Realm at war")
                .playerVisibleConflict("Every road leads to the front")
                .intensity(0.8)
                .urgency(0.7)
                .childNodeIds(List.of("predicament.bridge"))
                .build();
        PredicamentSnapshot.Node local = PredicamentSnapshot.Node.builder()
                .id("predicament.bridge")
                .scope(PredicamentSnapshot.Scope.Local)
                .label("The Ash Bridge")
                .playerVisibleConflict("The bridge must hold")
                .situationId("situation.bridge")
                .intensity(0.9)
                .urgency(0.9)
                .graphDistanceToParty(0)
                .parentNodeIds(List.of("predicament.global"))
                .pressureSourceIds(List.of("pressure.war"))
                .sourceTags(List.of("frontier"))
                .touchpoints(List.of(PredicamentSnapshot.Touchpoint.builder()
                        .graphNodeId("party")
                        .label("The party")
                        .role("Party")
                        .distance(0)
                        .strength(1.0)
                        .build()))
                .build();

        return WorldSimState.builder()
                .week(6)
                .pressurePackets(List.of(rumor, war))
                .activeSituations(List.of(situation))
                .activeDeadlines(List.of(deadline))
                .delayedConsequences(List.of(consequence))
                .predicamentHierarchy(PredicamentSnapshot.builder()
                        .week(6)
                        .nodes(List.of(local, global))
                        .rootNodeIds(List.of("predicament.global"))
                        .localConflictNodeIds(List.of("predicament.bridge"))
                        .build())
                .build();
    }
}
