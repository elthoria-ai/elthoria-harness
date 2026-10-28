package dev.elthoria.worldsim.atlas;

import ai.elthoria.contracts.simulation.WorldSimulationAtlas;
import ai.elthoria.worldsim.atlas.WorldSimulationAtlasProjector;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationAtlasProjectorTest {

    @Test
    void projectsRegionSettlementEconomyAndTravelWithoutHostServices() {
        OpenSchemaProfile profile = OpenSchemaProfile.builder()
                .shortDescription("Iron roads and watchful markets.")
                .lastUpdatedWeek(6)
                .dimensions(Map.of("trade_character", OpenSchemaDimension.builder()
                        .key("trade_character").value("guarded prosperity")
                        .confidence(0.84).build()))
                .build();
        SimRegion north = SimRegion.builder()
                .id("region.north").name("North Reach")
                .controllingFactionId("faction.ash")
                .hexCoordinates(List.of("4,7", "5,7"))
                .settlementIds(List.of("settlement.ashbridge"))
                .provinceHead(SimRegion.ProvinceHead.builder()
                        .agentId("npc.mara").factionId("faction.ash").build())
                .safety(0.8).localUnrest(0.2)
                .economy(SimRegion.Economy.builder()
                        .dominantSpecialties(List.of("iron"))
                        .goods(Map.of("iron", GoodsMarket.builder().scarcity(0.72).build()))
                        .build())
                .profile(profile)
                .build();
        SimSettlement ashbridge = SimSettlement.builder()
                .id("settlement.ashbridge").name("Ashbridge")
                .regionId("region.north").hexCoordinate("4,7")
                .type(SimSettlement.Type.MarketTown).security(0.8).unrestRisk(0.1)
                .build();

        WorldSimState state = WorldSimState.builder()
                .week(6)
                .season(ai.elthoria.worldsim.model.Season.SUMMER)
                .mapEntityId(42L)
                .party(PartyState.builder()
                        .currentRegionId("region.north")
                        .currentSettlementId("settlement.ashbridge")
                        .currentHexCoordinate("4,7")
                        .activeTravel(TravelPlan.builder()
                                .id("travel.1").status(TravelPlan.Status.IN_PROGRESS)
                                .currentHex("4,7").build())
                        .build())
                .agents(Map.of("npc.mara", SimAgent.builder().id("npc.mara").name("Mara").build()))
                .factions(Map.of("faction.ash", SimFaction.builder().id("faction.ash").name("Ash Guild").build()))
                .regions(Map.of(north.getId(), north))
                .settlements(Map.of(ashbridge.getId(), ashbridge))
                .build();

        WorldSimulationAtlas result = WorldSimulationAtlasProjector.project(9L, state);

        assertEquals(WorldSimulationAtlas.SCHEMA_VERSION, result.schemaVersion());
        assertEquals("SUMMER", result.season());
        assertEquals(1, result.summary().regionCount());
        assertEquals("North Reach", result.party().region().label());
        assertEquals("IN_PROGRESS", result.party().activeTravel().status());
        assertEquals("Ash Guild", result.regions().get(0).controller().label());
        assertEquals("Mara", result.regions().get(0).provinceHead().agent().label());
        assertEquals("iron", result.regions().get(0).economy().goods().get(0).key());
        assertEquals(0.72, result.regions().get(0).economy().goods().get(0).scarcity());
        assertEquals("Ashbridge", result.settlements().get(0).name());
    }

    @Test
    void returnsVersionedEmptyAtlasForUnavailableState() {
        WorldSimulationAtlas result = WorldSimulationAtlasProjector.project(4L, null);

        assertEquals(WorldSimulationAtlas.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(4L, result.simulationId());
        assertTrue(result.regions().isEmpty());
        assertTrue(result.settlements().isEmpty());
        assertFalse(result.map().bound());
        assertNull(result.party());
    }
}
