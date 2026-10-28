package dev.elthoria.worldsim.overview;

import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.worldsim.overview.WorldSimulationOverviewProjector;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.MacroWorldState;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.TravelStep;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldSimulationOverviewProjectorTest {

    @Test
    void projectsOnlyAllowlistedPlayerStateIntoTheVersionedOverview() throws Exception {
        WorldSimulationOverview result = WorldSimulationOverviewProjector.project(
                9L, "The Ashen March", state(), latestWeek());

        assertEquals(WorldSimulationOverview.SCHEMA_VERSION, result.schemaVersion());
        assertEquals("The Ashen March", result.name());
        assertEquals("SUMMER", result.season());
        assertEquals(0.62, result.realm().stability());
        assertEquals(0.33, result.macro().warPrevalence());
        assertEquals("IN_PROGRESS", result.travel().activeTravel().status());
        assertEquals("mountains", result.travel().activeTravel().route().get(0).terrain());
        assertEquals("North Reach", result.map().regions().get(0).name());
        assertEquals(1, result.counts().activeAgents());
        assertEquals(1, result.counts().activeSituations());
        assertEquals("Betrayal", result.oracle().activeConcepts().get(0).concept());
        assertEquals("\"The crown cracks\" (NPC Action, Oppose Allies, touching Mara)",
                result.oracle().thisWeeksDecrees().get(0));
        assertEquals("The succession", result.latestWeek().worldHingesOn());


    }

    @Test
    void usesLegacyOracleDefaultsAndOmitsLatestWeekAtWeekZero() {
        WorldSimState state = WorldSimState.builder()
                .week(0)
                .tableOracle(null)
                .build();

        WorldSimulationOverview result = WorldSimulationOverviewProjector.project(
                2L, "New World", state, null);

        assertEquals(5, result.oracle().chaosFactor());
        assertEquals(true, result.oracle().autoAdjustChaos());
        assertNull(result.latestWeek());
    }

    private WorldSimState state() {
        TravelPlan travel = TravelPlan.builder()
                .id("travel.1")
                .status(TravelPlan.Status.IN_PROGRESS)
                .originHex("1,1")
                .destinationHex("2,3")
                .currentHex("1,2")
                .route(List.of(TravelStep.builder()
                        .fromHex("1,1")
                        .toHex("1,2")
                        .terrain("mountains")
                        .metadata(Map.of("weather", "rain"))
                        .build()))
                .notes(List.of("Road washed out"))
                .build();
        MacroWorldState macro = MacroWorldState.builder()
                .polities(Map.of("realm.1", PolityState.builder()
                        .stability(0.62)
                        .legitimacy(0.71)
                        .collapseRisk(0.21)
                        .successionPressure(0.48)
                        .build()))
                .warPrevalence(0.33)
                .faminePressure(0.18)
                .plaguePressure(0.07)
                .tradeConnectivity(0.55)
                .build();
        TableOracleState oracle = TableOracleState.builder()
                .chaosFactor(7)
                .autoAdjustChaos(false)
                .tables(List.of(TableOracleState.InjectedTable.builder()
                        .name("Twists")
                        .concept("Betrayal")
                        .magnitude(0.8)
                        .build()))
                .currentWeekEvents(List.of(TableOracleState.OracleEvent.builder()
                        .entry("The crown cracks")
                        .focus("NPC Action")
                        .meaning("Oppose Allies")
                        .targetName("Mara")
                        .build()))
                .build();
        return WorldSimState.builder()
                .week(4)
                .season(Season.SUMMER)
                .mapEntityId(21L)
                .managedMapEntityIds(List.of(21L, 22L))
                .macro(macro)
                .party(PartyState.builder()
                        .currentRegionId("region.1")
                        .currentHexCoordinate("1,2")
                        .currentSettlementId("settlement.1")
                        .activeTravel(travel)
                        .reputation(0.73)
                        .build())
                .agents(Map.of("agent.1", SimAgent.builder()
                        .id("agent.1")
                        .name("Mara")
                        .build()))
                .regions(Map.of("region.1", SimRegion.builder()
                        .name("North Reach")
                        .hexCoordinates(List.of("1,1", "1,2"))
                        .localUnrest(0.42)
                        .localFear(0.31)
                        .build()))
                .settlements(Map.of("settlement.1", SimSettlement.builder()
                        .name("Greyhaven")
                        .hexCoordinate("1,2")
                        .security(0.64)
                        .unrestRisk(0.26)
                        .build()))
                .activeSituations(List.of(new CharacterSituation()))
                .rumors(Map.of("rumor.1", new Rumor()))
                .intrigueSecrets(Map.of("secret.1", new IntrigueSecret()))
                .loreObjects(Map.of("lore.1", new SimLoreObject()))
                .tableOracle(oracle)
                .build();
    }

    private WeekResult latestWeek() {
        return WeekResult.builder()
                .title("A crown in doubt")
                .worldChanges(List.of("The regent loses support"))
                .terminalForecasts(List.of(WeekResult.TerminalForecast.builder()
                        .terminalId("kingdom_collapse")
                        .label("Kingdom collapse")
                        .pressure(0.7)
                        .probability(0.4)
                        .horizonWeeks(8)
                        .drivers(List.of("succession"))
                        .build()))
                .worldSensitivity(WeekResult.WorldSensitivity.builder()
                        .hingesOn("The succession")
                        .detail("A claimant must prevail")
                        .build())
                .build();
    }
}
