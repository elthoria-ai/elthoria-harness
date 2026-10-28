package ai.elthoria.contenttooling.table;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeightedTableTest {

    @Test
    void entriesAreImmutableAndDefensivelyCopied() {
        List<WeightedEntry<String>> source = new ArrayList<>();
        source.add(new WeightedEntry<>("first", 2));

        WeightedTable<String> table = new WeightedTable<>(source);
        source.add(new WeightedEntry<>("later", 7));

        assertEquals(List.of(new WeightedEntry<>("first", 2)), table.entries());
        assertThrows(UnsupportedOperationException.class,
                () -> table.entries().add(new WeightedEntry<>("nope", 1)));
        assertEquals("first", table.entries().get(0).value());
        assertEquals(2, table.entries().get(0).weight());
    }

    @Test
    void entryRejectsNullValue() {
        assertThrows(NullPointerException.class, () -> new WeightedEntry<>(null, 1));
    }

    @Test
    void convenienceFactoriesPreserveOrderAndAllowEmptyTables() {
        WeightedTable<String> table = WeightedTable.of(
                new WeightedEntry<>("one", 1),
                new WeightedEntry<>("two", 2));

        assertEquals(List.of("one", "two"),
                table.entries().stream().map(WeightedEntry::value).toList());
        assertEquals(2, table.size());
        assertEquals(0, WeightedTable.<String>ofEntries(List.of()).size());
        assertEquals(WeightedTable.<String>ofEntries(List.of()).entries(),
                WeightedTable.<String>ofEntries(List.of()).getEntries());
    }
}
