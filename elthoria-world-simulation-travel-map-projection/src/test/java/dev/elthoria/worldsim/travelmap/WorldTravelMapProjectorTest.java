package dev.elthoria.worldsim.travelmap;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;
import ai.elthoria.worldsim.travelmap.WorldTravelMapProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldTravelMapProjectorTest {

    @Test
    void projectsParsedMapCollectionsIntoTheTravelSnapshot() {
        ParsedHexMapData parsed = new ParsedHexMapData();
        parsed.setHexGrid(List.of(List.of("plains")));
        parsed.getHeader().setScale(new ParsedHexMapData.ScaleInfo(12, "miles"));
        ParsedHexMapData.Region region = new ParsedHexMapData.Region();
        region.setTerrainType("forest");
        region.setHexes(List.of("0,0"));
        parsed.getRegions().put("north", region);
        ParsedHexMapData.Connection connection = new ParsedHexMapData.Connection();
        connection.setId("road");
        connection.setFrom("village");
        connection.setTo("tower");
        connection.setType("road");
        connection.setTravelTime("4 hours");
        parsed.getConnections().put("road", connection);
        ParsedHexMapData.TravelModifier modifier = new ParsedHexMapData.TravelModifier();
        modifier.setTerrainType("forest");
        modifier.setHexes(List.of("0,0"));
        modifier.setMovementCost(1.5);
        parsed.getTravelModifiers().put("forest", modifier);

        WorldTravelMapSnapshot result = WorldTravelMapProjector.project(parsed);

        assertEquals(12.0, result.scaleMiles());
        assertEquals(List.of(List.of("plains")), result.hexGrid());
        assertEquals("forest", result.regions().get(0).terrainType());
        assertEquals("4 hours", result.connections().get(0).travelTime());
        assertEquals(1.5, result.travelModifiers().get(0).movementCost());
    }

    @Test
    void usesTheStableScaleForMissingMaps() {
        assertEquals(6.0, WorldTravelMapProjector.project(null).scaleMiles());
    }
}
