package ai.elthoria.oracle;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Immutable provider-neutral oracle table definition.
 */
public record OracleTable(
        String id,
        String name,
        List<String> tags,
        List<OracleTableEntry> entries
) {
    public OracleTable {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Oracle table ids must be non-blank.");
        }
        id = id.trim();
        name = name == null || name.isBlank() ? id : name.trim();
        tags = tags == null ? List.of() : List.copyOf(tags);
        entries = entries == null ? List.of() : List.copyOf(entries);
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Oracle tables must contain at least one entry.");
        }
        entries.forEach(Objects::requireNonNull);
    }

    public static OracleTable uniform(String id, Collection<String> values) {
        if (values == null) {
            throw new IllegalArgumentException("Oracle table values are required.");
        }
        return new OracleTable(
                id,
                id,
                List.of(),
                values.stream().map(OracleTableEntry::uniform).toList()
        );
    }
}
