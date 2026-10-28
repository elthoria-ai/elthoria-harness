package ai.elthoria.oracle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Immutable registry and weighted roller for provider-neutral oracle tables.
 *
 * <p>Table storage, resource loading, and vendor-specific catalogs stay outside
 * this runtime. A host supplies table definitions and a random source; the
 * runtime owns normalization, validation, lookup, and weighted selection.</p>
 */
public final class OracleTableRuntime {

    private final Map<String, OracleTable> tables;

    public OracleTableRuntime(Collection<OracleTable> definitions) {
        if (definitions == null) {
            throw new IllegalArgumentException("Oracle table definitions are required.");
        }
        Map<String, OracleTable> normalized = new LinkedHashMap<>();
        for (OracleTable table : definitions) {
            Objects.requireNonNull(table, "Oracle table definitions cannot contain null values.");
            String key = normalize(table.id());
            if (normalized.putIfAbsent(key, table) != null) {
                throw new IllegalArgumentException("Duplicate oracle table id: " + table.id());
            }
        }
        this.tables = Map.copyOf(normalized);
    }

    public List<String> tableIds() {
        return tables.values().stream().map(OracleTable::id).sorted().toList();
    }

    public Optional<OracleTable> find(String tableId) {
        return tableId == null ? Optional.empty() : Optional.ofNullable(tables.get(normalize(tableId)));
    }

    public List<String> roll(String tableId, int count, RandomGenerator random) {
        OracleTable table = find(tableId)
                .orElseThrow(() -> new IllegalArgumentException("Oracle table not found: " + tableId));
        return roll(table.entries(), count, random);
    }

    public static List<String> roll(List<OracleTableEntry> entries, int count, RandomGenerator random) {
        Objects.requireNonNull(entries, "Oracle entries");
        Objects.requireNonNull(random, "Random source");
        if (count < 0) {
            throw new IllegalArgumentException("Oracle roll count cannot be negative.");
        }
        if (entries.isEmpty() && count > 0) {
            throw new IllegalArgumentException("Oracle entries cannot be empty.");
        }
        if (count == 0) {
            return List.of();
        }

        double totalWeight = entries.stream()
                .mapToDouble(OracleTableEntry::weight)
                .sum();
        if (!Double.isFinite(totalWeight) || totalWeight <= 0.0) {
            throw new IllegalArgumentException("Oracle table weights must sum to a positive finite value.");
        }

        List<String> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double pick = random.nextDouble() * totalWeight;
            double cumulative = 0.0;
            OracleTableEntry selected = entries.get(entries.size() - 1);
            for (OracleTableEntry entry : entries) {
                cumulative += entry.weight();
                if (pick < cumulative) {
                    selected = entry;
                    break;
                }
            }
            results.add(selected.value());
        }
        return List.copyOf(results);
    }

    private static String normalize(String tableId) {
        return tableId.trim().toLowerCase(Locale.ROOT);
    }
}
