package ai.elthoria.contenttooling.importvalidation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImportSnapshotImmutabilityTest {

    @Test
    void inputCollectionsAreDefensivelyCopied() {
        List<ImportItemSnapshot> incoming = new ArrayList<>();
        incoming.add(new ImportItemSnapshot("items", 1L, "Potion", 0));
        ImportBatch batch = new ImportBatch(ImportMode.UPDATE, incoming);
        incoming.add(new ImportItemSnapshot("items", 2L, "Sword", 1));

        List<ContentItemSnapshot> persistedItems = new ArrayList<>();
        persistedItems.add(new ContentItemSnapshot("items", 1L, "Potion"));
        Map<String, List<ContentItemSnapshot>> persisted = new HashMap<>();
        persisted.put("items", persistedItems);
        ContentSnapshot snapshot = new ContentSnapshot(persisted);
        persistedItems.add(new ContentItemSnapshot("items", 2L, "Sword"));
        persisted.put("feats", List.of());

        assertEquals(1, batch.items().size());
        assertEquals(1, snapshot.itemsOf("items").size());
        assertEquals(List.of("items"), new ArrayList<>(snapshot.itemsByType().keySet()));

        assertThrows(UnsupportedOperationException.class,
                () -> batch.items().add(new ImportItemSnapshot("items", 3L, "Bow", 2)));
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.itemsOf("items").clear());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.itemsByType().put("feats", List.of()));
    }

    @Test
    void usageAndResultNestedCollectionsRejectMutation() {
        List<UsageReference> references = new ArrayList<>();
        references.add(new UsageReference("character", 1L, "Aria", null, null));
        UsageSnapshot usage = new UsageSnapshot(Map.of(new ContentKey("items", 1L), references));
        references.add(new UsageReference("character", 2L, "Borin", null, null));

        assertEquals(1, usage.referencesFor("items", 1L).size());
        assertThrows(UnsupportedOperationException.class,
                () -> usage.referencesFor("items", 1L).add(null));

        ImportValidationResult result = new ImportValidator().validate(
                new ImportBatch(ImportMode.ADD,
                        List.of(new ImportItemSnapshot("items", null, "New", 0))),
                new ContentSnapshot(Map.of()),
                usage);
        assertThrows(UnsupportedOperationException.class,
                () -> result.items().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> result.warnings().add("not allowed"));
        assertThrows(UnsupportedOperationException.class,
                () -> result.errors().add("not allowed"));
    }
}
