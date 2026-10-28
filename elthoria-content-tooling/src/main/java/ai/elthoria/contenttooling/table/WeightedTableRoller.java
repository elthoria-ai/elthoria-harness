package ai.elthoria.contenttooling.table;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

/**
 * Stateless weighted selection over an immutable table.
 */
public final class WeightedTableRoller {

    public OptionalInt selectIndex(WeightedTable<?> table, RandomGenerator random) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(random, "random");

        List<? extends WeightedEntry<?>> entries = table.entries();
        if (entries.isEmpty()) {
            return OptionalInt.empty();
        }

        boolean hasPositiveWeight = entries.stream().anyMatch(entry -> entry.weight() > 0);
        if (!hasPositiveWeight) {
            return OptionalInt.of(random.nextInt(entries.size()));
        }

        long totalWeight = 0L;
        for (WeightedEntry<?> entry : entries) {
            if (entry.weight() > 0) {
                totalWeight += entry.weight();
            }
        }

        long ticket = random.nextLong(totalWeight);
        long cumulative = 0L;
        for (int index = 0; index < entries.size(); index++) {
            int weight = entries.get(index).weight();
            if (weight <= 0) {
                continue;
            }
            cumulative += weight;
            if (ticket < cumulative) {
                return OptionalInt.of(index);
            }
        }

        // totalWeight is the sum used for the bound, so this is unreachable for
        // a conforming RandomGenerator. Retain an empty result rather than
        // mutating or guessing at a table entry if a custom generator misbehaves.
        return OptionalInt.empty();
    }
}
