package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Deterministic structural bundle differ backed by a copied host Jackson mapper.
 *
 * <p>Pairs are resolved directionally from the desired bundle to the baseline: positive
 * persisted id first, then NFKC/case/whitespace-normalized name. This matches import
 * preview semantics while remaining independent of application DTOs.</p>
 */
public final class JacksonContentBundleDiffer implements ContentBundleDiffer {

    private static final Comparator<ContentItemDiff> ITEM_ORDER =
            Comparator.comparing(
                    ContentItemDiff::identity,
                    Comparator.comparing(ContentItemIdentity::kind)
                            .thenComparing(
                                    ContentItemIdentity::id,
                                    Comparator.nullsLast(Long::compareTo))
                            .thenComparing(ContentItemIdentity::value)
                            .thenComparing(ContentItemIdentity::name));

    private final ObjectMapper mapper;

    public JacksonContentBundleDiffer(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper").copy();
        this.mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        this.mapper.configure(SerializationFeature.INDENT_OUTPUT, false);
    }

    @Override
    public ContentBundleDiff diff(
            ContentBundle before,
            ContentBundle after,
            ContentDiffSchema schema) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        Objects.requireNonNull(schema, "schema");

        Map<String, ContentSectionDiff> sections = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            if (!before.contains(type) && !after.contains(type)) {
                continue;
            }
            ContentDiffBinding<?> binding;
            try {
                binding = schema.require(type);
            } catch (IllegalArgumentException exception) {
                throw failure(
                        ContentBundleDiffError.MISSING_BINDING,
                        "$.sections." + type.wireType(),
                        exception.getMessage(),
                        exception);
            }
            sections.put(
                    type.wireType(),
                    diffSection(type, before, after, binding));
        }
        return new ContentBundleDiff(sections);
    }

    private <T> ContentSectionDiff diffSection(
            ContentType type,
            ContentBundle before,
            ContentBundle after,
            ContentDiffBinding<T> binding) {
        IndexedSection<T> baseline = index(
                type,
                sideItems(before, type, "before"),
                binding,
                "before");
        IndexedSection<T> desired = index(
                type,
                sideItems(after, type, "after"),
                binding,
                "after");

        Map<Integer, Match<T>> matches = new HashMap<>();
        Set<Integer> usedBefore = new HashSet<>();

        for (IndexedItem<T> item : desired.items()) {
            if (item.id() == null) {
                continue;
            }
            IndexedItem<T> matched = baseline.byId().get(item.id());
            if (matched != null) {
                matches.put(
                        item.index(),
                        new Match<>(matched, ContentIdentityKind.ID));
                usedBefore.add(matched.index());
            }
        }

        for (IndexedItem<T> item : desired.items()) {
            if (matches.containsKey(item.index())) {
                continue;
            }
            IndexedItem<T> matched = baseline.byName().get(item.normalizedName());
            if (matched != null && !usedBefore.contains(matched.index())) {
                matches.put(
                        item.index(),
                        new Match<>(matched, ContentIdentityKind.NAME));
                usedBefore.add(matched.index());
            }
        }

        List<ContentItemDiff> added = new ArrayList<>();
        List<ContentItemDiff> removed = new ArrayList<>();
        List<ContentItemDiff> changed = new ArrayList<>();
        int unchanged = 0;

        for (IndexedItem<T> desiredItem : desired.items()) {
            Match<T> match = matches.get(desiredItem.index());
            if (match == null) {
                added.add(new ContentItemDiff(
                        identity(desiredItem, preferredKind(desiredItem)),
                        null,
                        desiredItem.index(),
                        null,
                        desiredItem.payload()));
                continue;
            }
            IndexedItem<T> beforeItem = match.item();
            if (beforeItem.fingerprint().equals(desiredItem.fingerprint())) {
                unchanged++;
            } else {
                changed.add(new ContentItemDiff(
                        identity(desiredItem, match.kind()),
                        beforeItem.index(),
                        desiredItem.index(),
                        beforeItem.payload(),
                        desiredItem.payload()));
            }
        }

        for (IndexedItem<T> beforeItem : baseline.items()) {
            if (!usedBefore.contains(beforeItem.index())) {
                removed.add(new ContentItemDiff(
                        identity(beforeItem, preferredKind(beforeItem)),
                        beforeItem.index(),
                        null,
                        beforeItem.payload(),
                        null));
            }
        }

        added.sort(ITEM_ORDER);
        removed.sort(ITEM_ORDER);
        changed.sort(ITEM_ORDER);
        return new ContentSectionDiff(type, added, removed, changed, unchanged);
    }

    private static List<?> sideItems(
            ContentBundle bundle,
            ContentType type,
            String side) {
        if (!bundle.contains(type)) {
            return List.of();
        }
        List<?> items = bundle.items(type);
        if (items == null) {
            throw failure(
                    ContentBundleDiffError.NULL_SECTION,
                    "$." + side + ".sections." + type.wireType(),
                    "Content section " + type.wireType() + " must not be null");
        }
        return items;
    }

    private <T> IndexedSection<T> index(
            ContentType type,
            List<?> rawItems,
            ContentDiffBinding<T> binding,
            String side) {
        List<IndexedItem<T>> items = new ArrayList<>(rawItems.size());
        Map<Long, IndexedItem<T>> byId = new HashMap<>();
        Map<String, IndexedItem<T>> byName = new HashMap<>();
        String sectionPath = "$." + side + ".sections." + type.wireType();

        for (int index = 0; index < rawItems.size(); index++) {
            String path = sectionPath + "[" + index + "]";
            Object raw = rawItems.get(index);
            if (raw == null) {
                throw failure(
                        ContentBundleDiffError.NULL_PAYLOAD,
                        path,
                        "Content payload must not be null");
            }

            T payload;
            try {
                payload = binding.payloadType().cast(raw);
            } catch (ClassCastException exception) {
                throw failure(
                        ContentBundleDiffError.INVALID_PAYLOAD_TYPE,
                        path,
                        "Payload must be " + binding.payloadType().getName(),
                        exception);
            }

            Long id;
            String name;
            try {
                id = binding.id().apply(payload);
                name = binding.name().apply(payload);
            } catch (RuntimeException exception) {
                throw failure(
                        ContentBundleDiffError.INVALID_IDENTITY,
                        path,
                        "Could not read payload identity",
                        exception);
            }
            if (id != null && id < 0) {
                throw failure(
                        ContentBundleDiffError.INVALID_IDENTITY,
                        path + ".id",
                        "Content id must not be negative");
            }
            if (id != null && id == 0) {
                id = null;
            }
            String normalizedName = normalizeName(name);
            if (normalizedName.isEmpty()) {
                throw failure(
                        ContentBundleDiffError.INVALID_IDENTITY,
                        path + ".name",
                        "Content name must not be blank");
            }

            IndexedItem<T> item = new IndexedItem<>(
                    index,
                    payload,
                    id,
                    name.trim(),
                    normalizedName,
                    fingerprint(payload, path));
            if (id != null && byId.putIfAbsent(id, item) != null) {
                throw failure(
                        ContentBundleDiffError.DUPLICATE_ID,
                        path + ".id",
                        "Duplicate content id " + id + " in " + side + " "
                                + type.wireType());
            }
            if (byName.putIfAbsent(normalizedName, item) != null) {
                throw failure(
                        ContentBundleDiffError.DUPLICATE_NAME,
                        path + ".name",
                        "Duplicate normalized content name '" + normalizedName
                                + "' in " + side + " " + type.wireType());
            }
            items.add(item);
        }
        return new IndexedSection<>(
                List.copyOf(items),
                Map.copyOf(byId),
                Map.copyOf(byName));
    }

    private String fingerprint(Object payload, String path) {
        try {
            return mapper.writeValueAsString(canonicalize(mapper.valueToTree(payload)));
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw failure(
                    ContentBundleDiffError.CANONICALIZATION_FAILED,
                    path,
                    "Could not canonicalize content payload",
                    exception);
        }
    }

    private JsonNode canonicalize(JsonNode node) {
        if (node == null || node.isNull()) {
            return mapper.nullNode();
        }
        if (node.isArray()) {
            ArrayNode ordered = mapper.createArrayNode();
            node.forEach(child -> ordered.add(canonicalize(child)));
            return ordered;
        }
        if (node.isObject()) {
            List<String> names = new ArrayList<>();
            node.fieldNames().forEachRemaining(names::add);
            Collections.sort(names);
            ObjectNode ordered = mapper.createObjectNode();
            names.forEach(name -> ordered.set(name, canonicalize(node.get(name))));
            return ordered;
        }
        return node;
    }

    private static String normalizeName(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private static ContentIdentityKind preferredKind(IndexedItem<?> item) {
        return item.id() == null
                ? ContentIdentityKind.NAME
                : ContentIdentityKind.ID;
    }

    private static ContentItemIdentity identity(
            IndexedItem<?> item,
            ContentIdentityKind kind) {
        return new ContentItemIdentity(
                kind,
                kind == ContentIdentityKind.ID
                        ? item.id().toString()
                        : item.normalizedName(),
                item.id(),
                item.name());
    }

    private static ContentBundleDiffException failure(
            ContentBundleDiffError error,
            String path,
            String message) {
        return new ContentBundleDiffException(error, path, message);
    }

    private static ContentBundleDiffException failure(
            ContentBundleDiffError error,
            String path,
            String message,
            Throwable cause) {
        return new ContentBundleDiffException(error, path, message, cause);
    }

    private record IndexedSection<T>(
            List<IndexedItem<T>> items,
            Map<Long, IndexedItem<T>> byId,
            Map<String, IndexedItem<T>> byName) {
    }

    private record IndexedItem<T>(
            int index,
            T payload,
            Long id,
            String name,
            String normalizedName,
            String fingerprint) {
    }

    private record Match<T>(
            IndexedItem<T> item,
            ContentIdentityKind kind) {
    }
}
