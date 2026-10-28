package dev.elthoria.worldsim.seeding;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationMapSeedProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationMapSeedProjectorTest {

    @Test
    void projectsMapRegionsSettlementsFactionsEventsAndThemeDeterministically() {
        ParsedHexMapData map = new ParsedHexMapData();

        ParsedHexMapData.Region region = new ParsedHexMapData.Region();
        region.setName("The North");
        region.setClimate("temperate");
        region.setTerrainType("forest");
        region.setHexes(List.of("0,0"));
        map.setRegions(Map.of("north", region));

        ParsedHexMapData.HexLocation location = new ParsedHexMapData.HexLocation();
        location.setName("Ash Port");
        location.setType("port");
        location.setPopulation(1200);
        location.setDangerLevel(2);
        location.setServices(List.of("market", "guild"));
        location.setRumor("Ships vanish beyond the reef.");
        map.setLocations(Map.of("0,0", location));

        ParsedHexMapData.Faction faction = new ParsedHexMapData.Faction();
        faction.setName("Ashen Guard");
        faction.setAlignment("lawful");
        faction.setInfluence(8);
        faction.setTerritory(List.of("0,0"));
        faction.setGoals(List.of("protect the coast"));
        faction.setRelationships(Map.of("Trade Guild", "allied"));
        map.setFactions(Map.of("guard", faction));

        ParsedHexMapData.Event event = new ParsedHexMapData.Event();
        event.setName("Eclipse");
        event.setHexes(List.of("0,0"));
        map.setEvents(Map.of("eclipse", event));

        WorldSimState state = WorldSimState.builder()
                .seed("seed-7")
                .build();

        new WorldSimulationMapSeedProjector().project(
                state, map, "WAR_TORN",
                new SimRng("seed-7", state.getSimConfigVersion(), state.getWeek()),
                Map.of("source", "fixture"));

        assertEquals("fixture", state.getMapAttributes().get("source"));
        assertEquals("The North", state.getRegions().get("region.the_north").getName());
        assertEquals("Ash Port", state.getSettlements().get("settlement.ash_port").getName());
        assertEquals("faction.ashen_guard",
                state.getSettlements().get("settlement.ash_port").getRegionId() == null
                        ? null
                        : state.getFactions().get("faction.ashen_guard").getId());
        assertTrue(state.getRumors().containsKey("rum.seed.ash_port"));
        assertTrue(state.getPressurePackets().stream().anyMatch(packet -> "pp.seed.eclipse".equals(packet.getId())));
        assertTrue(state.getMacro().getActiveWars().containsKey("war.border"));
        assertEquals(0.45, state.getMacro().getWarPrevalence());
        assertTrue(state.getHexMapAttributes().containsKey("0,0"));
    }
}
