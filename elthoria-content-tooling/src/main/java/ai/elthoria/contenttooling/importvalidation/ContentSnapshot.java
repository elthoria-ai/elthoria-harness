package ai.elthoria.contenttooling.importvalidation;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable, deterministically ordered view of persisted content identities.
 */
public record ContentSnapshot(Map<String, List<ContentItemSnapshot>> itemsByType) {

    public ContentSnapshot {
        Objects.requireNonNull(itemsByType, "itemsByType");
        List<Map.Entry<String, List<ContentItemSnapshot>>> entries =
                new ArrayList<>(itemsByType.entrySet());
        entries.sort(Map.Entry.comparingByKey(Comparator.nullsFirst(String::compareTo)));

        Map<String, List<ContentItemSnapshot>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<ContentItemSnapshot>> entry : entries) {
            Objects.requireNonNull(entry.getKey(), "content type");
            Objects.requireNonNull(entry.getValue(), "items for " + entry.getKey());
            copy.put(entry.getKey(), immutableList(entry.getValue()));
        }
        itemsByType = Collections.unmodifiableMap(copy);
    }

    public List<ContentItemSnapshot> itemsOf(String type) {
        List<ContentItemSnapshot> items = itemsByType.get(type);
        return items == null ? List.of() : items;
    }

    public List<ContentItemSnapshot> findById(String type, Long id) {
        if (type == null || id == null) {
            return List.of();
        }
        return itemsOf(type).stream()
                .filter(Objects::nonNull)
                .filter(item -> Objects.equals(item.id(), id))
                .toList();
    }

    public List<ContentItemSnapshot> findByName(String type, String name) {
        String normalized = ImportValidator.normalizeName(name);
        if (normalized.isEmpty()) {
            return List.of();
        }
        return itemsOf(type).stream()
                .filter(Objects::nonNull)
                .filter(item -> normalized.equals(ImportValidator.normalizeName(item.name())))
                .toList();
    }

    public Map<String, List<ContentItemSnapshot>> getItemsByType() {
        return itemsByType;
    }

    private static <T> List<T> immutableList(List<T> source) {
        return Collections.unmodifiableList(new ArrayList<>(source));
    }
}
