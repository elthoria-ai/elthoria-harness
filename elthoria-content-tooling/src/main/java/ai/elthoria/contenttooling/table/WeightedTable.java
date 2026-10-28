package ai.elthoria.contenttooling.table;

import java.util.List;
import java.util.Objects;

/**
 * An immutable ordered collection of weighted entries.
 *
 * @param entries entries are retained in their supplied order
 * @param <T> value type
 */
public final class WeightedTable<T> {

    private final List<WeightedEntry<T>> entries;

    public WeightedTable(List<? extends WeightedEntry<T>> entries) {
        this.entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
    }

    @SafeVarargs
    public static <T> WeightedTable<T> of(WeightedEntry<T>... entries) {
        return new WeightedTable<>(List.of(entries));
    }

    public static <T> WeightedTable<T> ofEntries(List<? extends WeightedEntry<T>> entries) {
        return new WeightedTable<>(entries);
    }

    public List<WeightedEntry<T>> entries() {
        return entries;
    }

    /**
     * JavaBean-style alias for consumers that prefer getter naming.
     */
    public List<WeightedEntry<T>> getEntries() {
        return entries;
    }

    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
