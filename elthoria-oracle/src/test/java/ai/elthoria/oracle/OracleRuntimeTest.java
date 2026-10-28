package ai.elthoria.oracle;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OracleRuntimeTest {

    @Test
    void resolvesMythicFateBandsAndRandomEventDoubles() {
        MythicFateChart.Result result = MythicFateChart.resolve("50/50", 5, 44);

        assertEquals(50, result.yesTarget());
        assertEquals("YES", result.answer());
        assertTrue(result.randomEvent());
    }

    @Test
    void rollsWeightedTablesDeterministicallyForAnExternalHost() {
        OracleTable table = new OracleTable(
                "weather",
                "Weather",
                List.of("world"),
                List.of(
                        new OracleTableEntry("clear", 1.0),
                        new OracleTableEntry("storm", 3.0)
                )
        );
        OracleTableRuntime runtime = new OracleTableRuntime(List.of(table));

        List<String> first = runtime.roll(" WEATHER ", 5, new Random(17));
        List<String> second = runtime.roll("weather", 5, new Random(17));

        assertEquals(first, second);
        assertEquals(List.of("storm", "storm", "clear", "storm", "clear"), first);
        assertEquals(List.of("weather"), runtime.tableIds());
    }

    @Test
    void rejectsDuplicateTablesAndNegativeCounts() {
        OracleTable table = OracleTable.uniform("one", List.of("a"));
        assertThrows(IllegalArgumentException.class,
                () -> new OracleTableRuntime(List.of(table, table)));
        assertThrows(IllegalArgumentException.class,
                () -> OracleTableRuntime.roll(table.entries(), -1, new Random(1)));
    }
}
