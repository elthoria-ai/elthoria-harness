package ai.elthoria.contenttooling.table;

import java.util.Objects;

/**
 * An immutable value and its selection weight.
 *
 * @param value the value represented by this entry
 * @param weight the entry's integer weight
 * @param <T> value type
 */
public record WeightedEntry<T>(T value, int weight) {

    public WeightedEntry {
        Objects.requireNonNull(value, "value");
    }

    /**
     * JavaBean-style alias for consumers that prefer getter naming.
     */
    public T getValue() {
        return value;
    }

    /**
     * JavaBean-style alias for consumers that prefer getter naming.
     */
    public int getWeight() {
        return weight;
    }
}
