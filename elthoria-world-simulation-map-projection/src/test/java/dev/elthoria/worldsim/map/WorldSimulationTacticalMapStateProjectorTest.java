package dev.elthoria.worldsim.map;

import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector.TacticalMapInput;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector.TacticalMapState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationTacticalMapStateProjectorTest {

    @Test
    void mergesGridStateAndReplacesOnlyTheImportedGridCells() {
        ParsedAntlrData first = new ParsedAntlrData();
        first.setGrid(List.of(".#"));
        first.setTerrainLegend(Map.of("#", "wall"));
        first.setEntities(Map.of("enemy", Map.of("x", 1, "y", 0)));

        ParsedAntlrData second = new ParsedAntlrData();
        second.setGrid(List.of("..#"));
        second.setTerrainLegend(Map.of("#", "door"));

        WorldSimulationTacticalMapStateProjector projector =
                new WorldSimulationTacticalMapStateProjector();
        TacticalMapState state = projector.merge(null, null, new TacticalMapInput(
                "savedGrid.7",
                WorldSimulationTacticalMapStateProjector.metadata(
                        7L, null, "Arena", null, null, 10, 8, " 2, 3 "),
                first,
                Map.of("grid", first.getGrid(), "entities", first.getEntities())));
        state = projector.merge(state.attributes(), state.cells(), new TacticalMapInput(
                "runtimeGrid.preview",
                Map.of("name", "Preview"),
                second,
                Map.of("grid", second.getGrid())));

        assertEquals(2, state.attributes().get("gridCount"));
        assertEquals(5, state.attributes().get("cellCount"));
        Map<?, ?> savedGrid = (Map<?, ?>) ((Map<?, ?>) state.attributes().get("grids"))
                .get("savedGrid.7");
        assertEquals("2,3", ((Map<?, ?>) savedGrid.get("metadata")).get("linkedHex"));
        assertTrue(state.cells().containsKey("savedGrid.7@1,0"));
        assertTrue(state.cells().containsKey("runtimeGrid.preview@2,0"));
        assertEquals(List.of("enemy"), state.cells().get("savedGrid.7@1,0").get("entities"));

        ParsedAntlrData replacement = new ParsedAntlrData();
        replacement.setGrid(List.of("."));
        state = projector.merge(state.attributes(), state.cells(), new TacticalMapInput(
                "savedGrid.7", Map.of(), replacement, Map.of("grid", replacement.getGrid())));
        assertEquals(4, state.cells().size());
        assertTrue(state.cells().containsKey("runtimeGrid.preview@2,0"));
        assertTrue(state.cells().containsKey("savedGrid.7@0,0"));
    }

    @Test
    void keyPolicyIsStableForExternalConsumers() {
        assertEquals("savedGrid.4",
                WorldSimulationTacticalMapStateProjector.keyFor(4L, "runtime"));
        assertEquals("runtimeGrid.preview",
                WorldSimulationTacticalMapStateProjector.keyFor(null, "preview"));
        assertEquals("runtimeGrid.unnamed",
                WorldSimulationTacticalMapStateProjector.keyFor(null, ""));
    }
}
