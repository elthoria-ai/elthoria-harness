package ai.elthoria.grid;

import ai.elthoria.grid.model.Grid;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ProceduralGenerationModuleTest {

    @Test
    void generatesDeterministicGridsWithoutTheExecutableApplication() {
        Grid first = new CellularAutomataDungeonGenerator(24, 18, 1729L, Map.of()).generate();
        Grid second = new CellularAutomataDungeonGenerator(24, 18, 1729L, Map.of()).generate();

        assertEquals(24, first.getWidth());
        assertEquals(18, first.getHeight());
        assertNotNull(first.getCells());
        for (int row = 0; row < first.getHeight(); row++) {
            assertArrayEquals(first.getCells()[row], second.getCells()[row]);
        }
    }
}
