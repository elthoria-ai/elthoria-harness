package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector.HexLocationInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector.NamedLocationInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationCampaignWorldProjectorTest {

    @Test
    void projectsHexMetadataSettlementsAndNamedLocationConsequences() {
        WorldSimState state = WorldSimState.builder()
                .seed("campaign-world-seed")
                .build();
        SimRegion region = SimRegion.builder()
                .id("region.north")
                .name("The North")
                .hexCoordinates(List.of("2,3"))
                .build();
        state.getRegions().put(region.getId(), region);

        WorldSimulationCampaignWorldProjector projector =
                new WorldSimulationCampaignWorldProjector();
        projector.projectHex(state, new HexLocationInput(
                "2,3", "arctic", "mountains", 8, "city", "Frostgate"));

        assertEquals("arctic", region.getClimate());
        assertEquals("mountains", region.getTerrainType());
        assertTrue(region.getSafety() < 0.6);
        assertTrue(region.getLocalFear() > 0.1);
        SimSettlement settlement = state.getSettlements().get("settlement.frostgate");
        assertEquals(SimSettlement.Type.MarketTown, settlement.getType());
        assertEquals("region.north", settlement.getRegionId());
        assertTrue(region.getSettlementIds().contains("settlement.frostgate"));

        projector.projectNamedLocation(state, new NamedLocationInput(
                "Frostgate", "destroyed", "low"));

        assertTrue(settlement.getDevelopmentLevel() < 0.3);
        assertTrue(settlement.getUnrestRisk() > 0.1);
        assertTrue(settlement.getSecurity() < 0.2);
        assertTrue(region.getDevastation() > 0.0);
    }
}
