package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Deterministic version-one JSON codec for {@link ContentBundle}.
 *
 * <p>The supplied mapper is copied so deterministic ordering and strict parser
 * options never mutate host-wide JSON behavior. Bundle section order follows
 * {@link ContentType}; nested payload object keys are recursively sorted.
 * Payload array order remains caller-owned.</p>
 */
public final class JacksonContentBundleCodec implements ContentBundleCodec {

    private static final Set<String> ROOT_FIELDS = Set.of("manifest", "sections");
    private static final Set<String> MANIFEST_FIELDS =
            Set.of("format", "schemaVersion", "sectionCounts");

    private final ObjectMapper mapper;

    public JacksonContentBundleCodec(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper").copy();
        this.mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        this.mapper.configure(SerializationFeature.INDENT_OUTPUT, false);
        this.mapper.configure(DeserializationFeature.FAIL_ON_TRAILING_TOKENS, true);
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        this.mapper.configure(DeserializationFeature.FAIL_ON_INVALID_SUBTYPE, true);
        this.mapper.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    }

    @Override
    public String encode(ContentBundle bundle) {
        Objects.requireNonNull(bundle, "bundle");
        ContentBundleManifest manifest = ContentBundleManifest.current(bundle);
        ObjectNode root = mapper.createObjectNode();
        ObjectNode manifestNode = root.putObject("manifest");
        manifestNode.put("format", manifest.format());
        manifestNode.put("schemaVersion", manifest.schemaVersion());

        ObjectNode countNode = manifestNode.putObject("sectionCounts");
        ObjectNode sectionsNode = root.putObject("sections");
        for (ContentType type : ContentType.values()) {
            if (!bundle.contains(type)) {
                continue;
            }
            String wireType = type.wireType();
            List<?> items = bundle.items(type);
            if (items == null) {
                countNode.putNull(wireType);
                sectionsNode.putNull(wireType);
            } else {
                countNode.put(wireType, items.size());
                try {
                    sectionsNode.set(
                            wireType,
                            canonicalize(mapper.valueToTree(items)));
                } catch (IllegalArgumentException exception) {
                    throw failure(
                            ContentBundleCodecError.SERIALIZATION_FAILED,
                            "$.sections." + wireType,
                            "Could not serialize section " + wireType,
                            exception);
                }
            }
        }

        try {
            return mapper.writeValueAsString(root);
        } catch (JsonProcessingException exception) {
            throw failure(
                    ContentBundleCodecError.SERIALIZATION_FAILED,
                    "$",
                    "Could not serialize content bundle",
                    exception);
        }
    }

    @Override
    public ContentBundleDocument decode(
            String document,
            ContentPayloadSchema payloadSchema) {
        Objects.requireNonNull(payloadSchema, "payloadSchema");
        if (document == null || document.isBlank()) {
            throw failure(
                    ContentBundleCodecError.INVALID_JSON,
                    "$",
                    "Content bundle document must not be blank");
        }

        JsonNode parsed;
        try {
            parsed = mapper.readTree(document);
        } catch (JsonProcessingException exception) {
            throw failure(
                    ContentBundleCodecError.INVALID_JSON,
                    "$",
                    "Content bundle document is not valid JSON",
                    exception);
        }
        ObjectNode root = requireObject(parsed, "$");
        requireExactFields(root, ROOT_FIELDS, "$");

        ObjectNode manifestNode = requireObject(root.get("manifest"), "$.manifest");
        requireExactFields(manifestNode, MANIFEST_FIELDS, "$.manifest");
        String format = requireText(manifestNode.get("format"), "$.manifest.format");
        if (!ContentBundleManifest.FORMAT.equals(format)) {
            throw failure(
                    ContentBundleCodecError.UNSUPPORTED_FORMAT,
                    "$.manifest.format",
                    "Unsupported content bundle format: " + format);
        }

        int schemaVersion = requireInteger(
                manifestNode.get("schemaVersion"),
                "$.manifest.schemaVersion");
        if (schemaVersion != ContentBundleManifest.CURRENT_SCHEMA_VERSION) {
            throw failure(
                    ContentBundleCodecError.UNSUPPORTED_SCHEMA_VERSION,
                    "$.manifest.schemaVersion",
                    "Unsupported content bundle schema version: " + schemaVersion);
        }

        ObjectNode countNode = requireObject(
                manifestNode.get("sectionCounts"),
                "$.manifest.sectionCounts");
        ObjectNode sectionsNode = requireObject(root.get("sections"), "$.sections");

        Map<String, Integer> counts = readCounts(countNode);
        validateSectionNames(sectionsNode, "$.sections");
        Set<String> sectionNames = fieldNames(sectionsNode);
        if (!counts.keySet().equals(sectionNames)) {
            throw failure(
                    ContentBundleCodecError.INVALID_DOCUMENT,
                    "$.sections",
                    "Manifest sectionCounts and sections must contain identical content types");
        }

        Map<String, List<?>> sections = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            String wireType = type.wireType();
            if (!counts.containsKey(wireType)) {
                continue;
            }
            Class<?> payloadType;
            try {
                payloadType = payloadSchema.require(type);
            } catch (IllegalArgumentException exception) {
                throw failure(
                        ContentBundleCodecError.MISSING_PAYLOAD_TYPE,
                        "$.sections." + wireType,
                        exception.getMessage(),
                        exception);
            }

            JsonNode sectionNode = sectionsNode.get(wireType);
            Integer expectedCount = counts.get(wireType);
            if (sectionNode == null || sectionNode.isNull()) {
                if (expectedCount != null) {
                    throw failure(
                            ContentBundleCodecError.INVALID_DOCUMENT,
                            "$.sections." + wireType,
                            "Null section " + wireType + " must have a null manifest count");
                }
                sections.put(wireType, null);
                continue;
            }
            if (!sectionNode.isArray()) {
                throw failure(
                        ContentBundleCodecError.INVALID_DOCUMENT,
                        "$.sections." + wireType,
                        "Content section " + wireType + " must be an array or null");
            }
            if (expectedCount == null || sectionNode.size() != expectedCount) {
                throw failure(
                        ContentBundleCodecError.INVALID_DOCUMENT,
                        "$.manifest.sectionCounts." + wireType,
                        "Manifest count does not match section " + wireType);
            }

            List<Object> payloads = new ArrayList<>(sectionNode.size());
            for (int index = 0; index < sectionNode.size(); index++) {
                JsonNode payloadNode = sectionNode.get(index);
                if (payloadNode == null || payloadNode.isNull()) {
                    payloads.add(null);
                    continue;
                }
                try {
                    payloads.add(mapper.treeToValue(payloadNode, payloadType));
                } catch (JsonProcessingException | IllegalArgumentException exception) {
                    throw failure(
                            ContentBundleCodecError.INVALID_PAYLOAD,
                            "$.sections." + wireType + "[" + index + "]",
                            "Could not decode " + wireType + " payload at index " + index
                                    + " as " + payloadType.getName(),
                            exception);
                }
            }
            sections.put(wireType, payloads);
        }

        ContentBundle bundle = new ContentBundle(sections);
        ContentBundleManifest manifest =
                new ContentBundleManifest(format, schemaVersion, counts);
        return new ContentBundleDocument(manifest, bundle);
    }

    private Map<String, Integer> readCounts(ObjectNode countNode) {
        validateSectionNames(countNode, "$.manifest.sectionCounts");
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            String wireType = type.wireType();
            if (!countNode.has(wireType)) {
                continue;
            }
            JsonNode count = countNode.get(wireType);
            if (count == null || count.isNull()) {
                counts.put(wireType, null);
            } else {
                int value = requireInteger(
                        count,
                        "$.manifest.sectionCounts." + wireType);
                if (value < 0) {
                    throw failure(
                            ContentBundleCodecError.INVALID_DOCUMENT,
                            "$.manifest.sectionCounts." + wireType,
                            "Section count must not be negative for " + wireType);
                }
                counts.put(wireType, value);
            }
        }
        return counts;
    }

    private void validateSectionNames(ObjectNode node, String path) {
        Iterator<String> names = node.fieldNames();
        while (names.hasNext()) {
            String wireType = names.next();
            if (!ContentType.isSupported(wireType)) {
                throw failure(
                        ContentBundleCodecError.UNKNOWN_CONTENT_TYPE,
                        path + "." + wireType,
                        "Unknown content type: " + wireType);
            }
        }
    }

    private ObjectNode requireObject(JsonNode node, String path) {
        if (node == null || !node.isObject()) {
            throw failure(
                    ContentBundleCodecError.INVALID_DOCUMENT,
                    path,
                    path + " must be a JSON object");
        }
        return (ObjectNode) node;
    }

    private String requireText(JsonNode node, String path) {
        if (node == null || !node.isTextual() || node.textValue().isBlank()) {
            throw failure(
                    ContentBundleCodecError.INVALID_DOCUMENT,
                    path,
                    path + " must be a non-blank string");
        }
        return node.textValue();
    }

    private int requireInteger(JsonNode node, String path) {
        if (node == null || !node.isIntegralNumber() || !node.canConvertToInt()) {
            throw failure(
                    ContentBundleCodecError.INVALID_DOCUMENT,
                    path,
                    path + " must be a 32-bit integer");
        }
        return node.intValue();
    }

    private void requireExactFields(
            ObjectNode node,
            Set<String> expected,
            String path) {
        Set<String> actual = fieldNames(node);
        if (!actual.equals(expected)) {
            Set<String> missing = new LinkedHashSet<>(expected);
            missing.removeAll(actual);
            Set<String> unknown = new LinkedHashSet<>(actual);
            unknown.removeAll(expected);
            throw failure(
                    ContentBundleCodecError.INVALID_DOCUMENT,
                    path,
                    path + " has missing fields " + missing + " and unknown fields " + unknown);
        }
    }

    private static Set<String> fieldNames(ObjectNode node) {
        Set<String> names = new LinkedHashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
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

    private static ContentBundleCodecException failure(
            ContentBundleCodecError error,
            String path,
            String message) {
        return new ContentBundleCodecException(error, path, message);
    }

    private static ContentBundleCodecException failure(
            ContentBundleCodecError error,
            String path,
            String message,
            Throwable cause) {
        return new ContentBundleCodecException(error, path, message, cause);
    }
}
