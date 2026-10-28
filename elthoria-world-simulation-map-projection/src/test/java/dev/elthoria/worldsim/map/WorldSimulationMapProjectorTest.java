package dev.elthoria.worldsim.map;

import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.map.WorldSimulationMapProjector;
import ai.elthoria.worldsim.map.WorldSimulationTacticalProjection;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationMapProjectorTest {

    @Test
    void projectsHexTerrainAndContentLayersByCoordinate() {
        ParsedHexMapData map = new ParsedHexMapData();
        map.setHexGrid(List.of(List.of("P", "F")));
        ParsedHexMapData.HexLocation location = new ParsedHexMapData.HexLocation();
        location.setCoordinate("0,0");
        location.setDangerLevel(3);
        map.setLocations(Map.of("town", location));

        Map<String, Map<String, Object>> result =
                new WorldSimulationMapProjector().projectHexAttributes(map);

        assertEquals("plains", result.get("0,0").get("terrain"));
        assertEquals(List.of("town"), result.get("0,0").get("locations"));
        assertEquals(3, result.get("0,0").get("dangerLevel"));
        assertEquals("forest", result.get("1,0").get("terrain"));
    }

    @Test
    void projectsTacticalCellsAndLayerDetailsWithoutHostServices() {
        ParsedAntlrData parsed = new ParsedAntlrData();
        parsed.setGrid(List.of(".#"));
        parsed.setTerrainLegend(Map.of("#", "wall"));
        parsed.setEntities(Map.of("enemy", Map.of("x", 1, "y", 0)));

        WorldSimulationTacticalProjection result = new WorldSimulationMapProjector()
                .projectTacticalGrid(
                        "savedGrid.7",
                        Map.of("linkedHex", " 2, 3 "),
                        parsed,
                        Map.of("grid", List.of(".#"), "entities", parsed.getEntities()));

        assertEquals(2, result.cells().size());
        assertEquals("floor", result.cells().get("savedGrid.7@0,0").get("terrain"));
        assertEquals("wall", result.cells().get("savedGrid.7@1,0").get("terrain"));
        assertEquals(List.of("enemy"), result.cells().get("savedGrid.7@1,0").get("entities"));
        assertEquals("2,3", result.cells().get("savedGrid.7@1,0").get("linkedHex"));
        assertTrue(((Map<?, ?>) result.gridEntry().get("sectionCounts")).containsKey("entities"));
    }
}
