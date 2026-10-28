package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableOracleSystemTest {

    @Test
    void injectedTableEventsRollDeterministicallyAndEmitOraclePressure() {
        WorldSimState first = oracleState();
        WorldSimState second = oracleState();
        SimRng rngA = new SimRng(first.getSeed(), first.getSimConfigVersion(), first.getWeek());
        SimRng rngB = new SimRng(second.getSeed(), second.getSimConfigVersion(), second.getWeek());

        TableOracleSystem system = new TableOracleSystem();
        system.rollWeeklyOracle(first, rngA);
        system.rollWeeklyOracle(second, rngB);

        // chaos 9 * eventChancePerChaos 0.15 clamps to certainty: both checks fire.
        List<TableOracleState.OracleEvent> events = first.getTableOracle().getCurrentWeekEvents();
        assertEquals(2, events.size());
        assertTrue(events.stream().allMatch(event -> event.getEntry() != null));
        assertTrue(events.stream().allMatch(event -> "Betrayal".equals(event.getConcept())));

        // Same seed + same injected tables -> identical rolls.
        assertEquals(
                events.stream().map(e -> e.getFocus() + "|" + e.getMeaning() + "|" + e.getEntry()
                        + "|" + e.getTargetId()).collect(Collectors.toList()),
                second.getTableOracle().getCurrentWeekEvents().stream()
                        .map(e -> e.getFocus() + "|" + e.getMeaning() + "|" + e.getEntry()
                                + "|" + e.getTargetId()).collect(Collectors.toList()));

        // World effect: oracle-tagged pressure packets (unless the roll was PC Positive)
        // and ledger events the week result narrates from.
        long pcPositive = events.stream()
                .filter(event -> "PC Positive".equals(event.getFocus())).count();
        long oraclePackets = first.getPressurePackets().stream()
                .filter(packet -> packet.getTags().contains("oracle")).count();
        assertEquals(events.size() - pcPositive, oraclePackets);
        assertEquals(events.size(), first.getEventLedger().stream()
                .filter(event -> event.getType() == SimEvent.Type.TABLE_ORACLE_EVENT).count());
    }

    @Test
    void disabledOracleRollsNothing() {
        WorldSimState state = oracleState();
        state.getGameSettings().getOracle().setEnabled(false);
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());

        new TableOracleSystem().rollWeeklyOracle(state, rng);

        assertTrue(state.getTableOracle().getCurrentWeekEvents().isEmpty());
        assertTrue(state.getPressurePackets().isEmpty());
    }

    @Test
    void conceptAgentsPickUpOracleGoals() {
        WorldSimState state = oracleState();
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());

        new TableOracleSystem().rollWeeklyOracle(state, rng);
        assertFalse(state.getTableOracle().getCurrentWeekEvents().isEmpty());
        assertTrue(state.getTableOracle().getCurrentWeekEvents().stream()
                .anyMatch(event -> !event.getConceptAgentIds().isEmpty()));

        new NpcBehaviorSystem().updateAgentGoals(state, rng);

        assertTrue(state.getAgents().values().stream()
                .filter(agent -> agent.getRole() != AgentRole.PARTY)
                .flatMap(agent -> agent.getGoals().stream())
                .anyMatch(goal -> goal.getGoalId().startsWith("goal.oracle.")));
    }

    @Test
    void chaosFactorRisesWithUpheavalFallsWhenCalmAndClamps() {
        TableOracleSystem system = new TableOracleSystem();

        WorldSimState turbulent = oracleState();
        turbulent.getGameSettings().getOracle().setStartingChaosFactor(5);
        TableOracleSystem.ensureOracle(turbulent);
        for (int i = 0; i < 2; i++) {
            turbulent.getPressurePackets().add(PressurePacket.builder()
                    .id("pp.test." + i).magnitude(0.9).createdWeek(0).build());
        }
        for (int i = 0; i < 4; i++) {
            turbulent.getActiveIncidents().add(ObservableIncident.builder()
                    .id("inc.test." + i).week(0).build());
        }
        system.adjustChaosFactor(turbulent);
        assertEquals(6, turbulent.getTableOracle().getChaosFactor());
        assertEquals(1, turbulent.getTableOracle().getLastChaosDelta());
        assertTrue(turbulent.getEventLedger().stream()
                .anyMatch(event -> event.getType() == SimEvent.Type.CHAOS_FACTOR_CHANGED));

        WorldSimState calm = oracleState();
        calm.getGameSettings().getOracle().setStartingChaosFactor(5);
        TableOracleSystem.ensureOracle(calm);
        system.adjustChaosFactor(calm);
        assertEquals(4, calm.getTableOracle().getChaosFactor());

        WorldSimState pinned = oracleState();
        TableOracleSystem.ensureOracle(pinned);
        pinned.getTableOracle().setChaosFactor(1);
        system.adjustChaosFactor(pinned);
        assertEquals(1, pinned.getTableOracle().getChaosFactor());
        assertEquals(0, pinned.getTableOracle().getLastChaosDelta());
    }

    /** Minimal world with an injected high-magnitude table and chaos pinned to certainty. */
    private WorldSimState oracleState() {
        WorldSimState state = WorldSimState.builder()
                .seed("oracle-test")
                .runId("run.oracle-test")
                .week(0)
                .build();
        state.getGameSettings().getOracle().setStartingChaosFactor(9);
        state.getGameSettings().getOracle().setEventChancePerChaos(0.15);

        state.getRegions().put("region.home", SimRegion.builder()
                .id("region.home").name("Home March").build());
        state.getRegions().put("region.frontier", SimRegion.builder()
                .id("region.frontier").name("Frontier Pass").build());
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setCurrentRegionId("region.home");
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party").name("Party").role(AgentRole.PARTY)
                .locationId("region.home").build());
        state.getAgents().put("agent.rival", SimAgent.builder()
                .id("agent.rival").name("Rival Lord").role(AgentRole.RIVAL)
                .locationId("region.frontier").build());
        state.getAgents().put("agent.ally", SimAgent.builder()
                .id("agent.ally").name("Old Ally").role(AgentRole.ALLY)
                .locationId("region.home").build());

        state.getTableOracle().getTables().add(TableOracleState.InjectedTable.builder()
                .id("oracle.betrayal_omens")
                .name("Betrayal Omens")
                .source("inline")
                .concept("Betrayal")
                .magnitude(0.8)
                .weight(1.0)
                .applyTo("both")
                .entries(List.of(
                        TableOracleState.InjectedTable.Entry.builder()
                                .value("A trusted letter goes missing").weight(3).build(),
                        TableOracleState.InjectedTable.Entry.builder()
                                .value("An old ally is seen with the enemy").weight(1).build()))
                .build());
        return state;
    }

    @Test
    void neutralDefaultsKeepOracleDeterministicWithoutInjectedTables() {
        WorldSimState first = WorldSimState.builder()
                .seed("neutral-oracle")
                .runId("run.neutral-oracle")
                .week(2)
                .build();
        WorldSimState second = WorldSimState.builder()
                .seed("neutral-oracle")
                .runId("run.neutral-oracle")
                .week(2)
                .build();
        first.getGameSettings().getOracle().setStartingChaosFactor(9);
        first.getGameSettings().getOracle().setEventChancePerChaos(0.15);
        second.getGameSettings().getOracle().setStartingChaosFactor(9);
        second.getGameSettings().getOracle().setEventChancePerChaos(0.15);

        new TableOracleSystem().rollWeeklyOracle(first,
                new SimRng(first.getSeed(), first.getSimConfigVersion(), first.getWeek()));
        new TableOracleSystem().rollWeeklyOracle(second,
                new SimRng(second.getSeed(), second.getSimConfigVersion(), second.getWeek()));

        assertEquals(2, first.getTableOracle().getCurrentWeekEvents().size());
        assertTrue(first.getTableOracle().getCurrentWeekEvents().stream()
                .allMatch(event -> event.getFocus() != null && !event.getFocus().isBlank()
                        && event.getMeaning() != null && !event.getMeaning().isBlank()));
        assertEquals(
                first.getTableOracle().getCurrentWeekEvents().stream()
                        .map(event -> event.getFocus() + "|" + event.getMeaning())
                        .toList(),
                second.getTableOracle().getCurrentWeekEvents().stream()
                        .map(event -> event.getFocus() + "|" + event.getMeaning())
                        .toList());
    }
}
