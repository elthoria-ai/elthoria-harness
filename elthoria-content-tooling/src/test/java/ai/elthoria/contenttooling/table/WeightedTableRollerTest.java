package ai.elthoria.contenttooling.table;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WeightedTableRollerTest {

    private static final WeightedTable<String> BOUNDARY_TABLE = new WeightedTable<>(List.of(
            new WeightedEntry<>("first", 2),
            new WeightedEntry<>("second", 3)));

    private final WeightedTableRoller roller = new WeightedTableRoller();

    @Test
    void cumulativeBoundariesAreLowerInclusiveAndUpperExclusive() {
        assertEquals(OptionalInt.of(0), roller.selectIndex(BOUNDARY_TABLE, new FixedRandom(0)));
        assertEquals(OptionalInt.of(0), roller.selectIndex(BOUNDARY_TABLE, new FixedRandom(1)));
        assertEquals(OptionalInt.of(1), roller.selectIndex(BOUNDARY_TABLE, new FixedRandom(2)));
        assertEquals(OptionalInt.of(1), roller.selectIndex(BOUNDARY_TABLE, new FixedRandom(4)));
    }

    @Test
    void duplicateValuesStillReturnTheirDistinctIndexes() {
        WeightedTable<String> table = new WeightedTable<>(List.of(
                new WeightedEntry<>("same", 1),
                new WeightedEntry<>("same", 1)));

        assertEquals(OptionalInt.of(1), roller.selectIndex(table, new FixedRandom(1)));
    }

    @Test
    void positiveWeightsMakeNonPositiveEntriesIneligible() {
        WeightedTable<String> table = new WeightedTable<>(List.of(
                new WeightedEntry<>("negative", -10),
                new WeightedEntry<>("zero", 0),
                new WeightedEntry<>("positive", 2)));

        FixedRandom random = new FixedRandom(1);
        assertEquals(OptionalInt.of(2), roller.selectIndex(table, random));
        assertEquals(2L, random.lastLongBound);
    }

    @Test
    void allNonPositiveWeightsFallBackToEqualSelection() {
        WeightedTable<String> table = new WeightedTable<>(List.of(
                new WeightedEntry<>("negative", -1),
                new WeightedEntry<>("zero", 0),
                new WeightedEntry<>("also-zero", 0)));

        assertEquals(OptionalInt.of(0), roller.selectIndex(table, new FixedRandom(0)));
        assertEquals(OptionalInt.of(1), roller.selectIndex(table, new FixedRandom(1)));
        assertEquals(OptionalInt.of(2), roller.selectIndex(table, new FixedRandom(2)));
    }

    @Test
    void emptyTablesReturnEmpty() {
        assertFalse(roller.selectIndex(new WeightedTable<>(List.of()), new FixedRandom(0)).isPresent());
    }

    @Test
    void totalWeightUsesLongAndDoesNotOverflow() {
        WeightedTable<String> table = new WeightedTable<>(List.of(
                new WeightedEntry<>("first", Integer.MAX_VALUE),
                new WeightedEntry<>("second", Integer.MAX_VALUE)));

        FixedRandom random = new FixedRandom(0);
        random.longTicket = (long) Integer.MAX_VALUE * 2L - 1L;

        assertEquals(OptionalInt.of(1), roller.selectIndex(table, random));
        assertEquals((long) Integer.MAX_VALUE * 2L, random.lastLongBound);
    }

    @Test
    void selectingDoesNotMutateTheTable() {
        WeightedTable<String> table = new WeightedTable<>(List.of(
                new WeightedEntry<>("a", 4),
                new WeightedEntry<>("b", 1)));
        List<WeightedEntry<String>> before = table.entries();

        roller.selectIndex(table, new FixedRandom(4));

        assertEquals(before, table.entries());
    }

    private static final class FixedRandom implements RandomGenerator {
        private long longTicket;
        private long lastLongBound;

        private FixedRandom(long ticket) {
            this.longTicket = ticket;
        }

        @Override
        public long nextLong() {
            return longTicket;
        }

        @Override
        public long nextLong(long bound) {
            lastLongBound = bound;
            return longTicket;
        }

        @Override
        public int nextInt(int bound) {
            return (int) Math.floorMod(longTicket, bound);
        }
    }
}
