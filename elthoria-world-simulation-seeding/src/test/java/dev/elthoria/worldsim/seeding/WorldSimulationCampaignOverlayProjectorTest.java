package dev.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignFactionInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignPoiInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignRegionInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationCampaignOverlayProjectorTest {

    @Test
    void overlaysRegionsFactionsAndPointsOfInterestWithStableProvenance() {
        WorldSimState state = WorldSimState.builder()
                .seed("campaign-seed")
                .build();
        WorldSimulationCampaignOverlayProjector projector = new WorldSimulationCampaignOverlayProjector();

        var region = projector.upsertRegion(state, new CampaignRegionInput(
                7L, "Duchy of Emberfall", "hills", "temperate", List.of("0,0"), 4));
        assertNotNull(region);
        assertEquals("region.duchy_of_emberfall", region.getId());
        assertEquals(7L, region.getSourceRegionId());
        assertEquals(0.6, region.getSafety());
        assertTrue(region.getHexCoordinates().contains("0,0"));

        var renamed = projector.upsertRegion(state, new CampaignRegionInput(
                7L, "Emberfall", null, null, List.of("1,0"), null));
        assertEquals(region.getId(), renamed.getId());
        assertEquals("Emberfall", renamed.getName());
        assertEquals(1, state.getRegions().size());
        assertTrue(renamed.getHexCoordinates().contains("1,0"));

        var faction = projector.upsertFaction(state, new CampaignFactionInput(
                11L, "Ashen Guard", "lawful", 6, "protect the coast"));
        assertNotNull(faction);
        assertEquals("faction.ashen_guard", faction.getId());
        assertEquals(11L, faction.getSourceFactionOrganizationId());
        assertEquals("military", faction.getType());
        assertEquals(0.6, faction.getPower());
        assertEquals(0.6, faction.getInfluence());
        assertEquals(0.6, faction.getAgendaVector().get("protect_the_coast"));

        projector.upsertPointOfInterest(state, new CampaignPoiInput(
                "Thornkeep", "0,0", "village", 2, "active"),
                new SimRng("campaign-seed", state.getSimConfigVersion(), state.getWeek()));
        assertTrue(state.getSettlements().containsKey("settlement.thornkeep"));
        assertEquals("region.duchy_of_emberfall",
                state.getSettlements().get("settlement.thornkeep").getRegionId());

        projector.upsertPointOfInterest(state, new CampaignPoiInput(
                "Black Fen", "0,0", "ruin", 7, "active"),
                new SimRng("campaign-seed", state.getSimConfigVersion(), state.getWeek()));
        assertTrue(state.getRumors().containsKey("rum.seed.poi.black_fen"));
        assertTrue(state.getRegions().get(region.getId()).getLocalFear() > 0.0);
    }
}
