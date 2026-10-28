package ai.elthoria.contenttooling.importvalidation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable import input handed to the pure validator.
 */
public record ImportBatch(ImportMode mode, List<ImportItemSnapshot> items) {

    public ImportBatch {
        Objects.requireNonNull(items, "items");
        items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    public static ImportBatch fromWireValue(String mode, List<ImportItemSnapshot> items) {
        return new ImportBatch(ImportMode.fromString(mode), items);
    }

    public List<ImportItemSnapshot> getItems() {
        return items;
    }

    public ImportMode getMode() {
        return mode;
    }
}
