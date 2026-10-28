package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JacksonContentBundleCodecTest {

    private final ContentBundleCodec codec =
            new JacksonContentBundleCodec(new ObjectMapper());

    @Test
    void encodesCanonicalVersionedDocumentAndRoundTripsTypedPayloads() {
        Map<String, Object> wizardAttributes = new HashMap<>();
        wizardAttributes.put("z", 2);
        wizardAttributes.put("a", 1);

        Map<String, List<?>> unordered = new LinkedHashMap<>();
        unordered.put(
                ContentType.FEATS.wireType(),
                List.of(new SamplePayload("Power Attack", Map.of("enabled", true))));
        unordered.put(
                ContentType.RPG_CLASSES.wireType(),
                List.of(new SamplePayload("Wizard", wizardAttributes)));

        String encoded = codec.encode(new ContentBundle(unordered));

        assertEquals(
                "{\"manifest\":{\"format\":\"elthoria.content-bundle\","
                        + "\"schemaVersion\":1,\"sectionCounts\":{\"rpgClasses\":1,\"feats\":1}},"
                        + "\"sections\":{\"rpgClasses\":[{\"attributes\":{\"a\":1,\"z\":2},"
                        + "\"name\":\"Wizard\"}],\"feats\":[{\"attributes\":{\"enabled\":true},"
                        + "\"name\":\"Power Attack\"}]}}",
                encoded);
        assertEquals(encoded, codec.encode(new ContentBundle(unordered)));

        ContentBundleDocument decoded = codec.decode(
                encoded,
                new ContentPayloadSchema(Map.of(
                        ContentType.RPG_CLASSES, SamplePayload.class,
                        ContentType.FEATS, SamplePayload.class)));

        assertEquals(ContentBundleManifest.FORMAT, decoded.manifest().format());
        assertEquals(
                ContentBundleManifest.CURRENT_SCHEMA_VERSION,
                decoded.manifest().schemaVersion());
        assertEquals(
                List.of("rpgClasses", "feats"),
                decoded.manifest().sectionCounts().keySet().stream().toList());
        SamplePayload wizard = decoded.bundle()
                .items(ContentType.RPG_CLASSES, SamplePayload.class)
                .get(0);
        assertEquals("Wizard", wizard.name());
        assertEquals(1, wizard.attributes().get("a"));
    }

    @Test
    void canonicalBytesDoNotInheritHostPrettyPrinting() {
        ObjectMapper prettyMapper =
                new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        ContentBundleCodec prettyHostCodec =
                new JacksonContentBundleCodec(prettyMapper);
        ContentBundle bundle = ContentBundle.single(
                ContentType.FEATS,
                List.of(new SamplePayload("Alert", Map.of())));

        assertEquals(codec.encodeBytes(bundle).length,
                prettyHostCodec.encodeBytes(bundle).length);
        assertEquals(codec.encode(bundle), prettyHostCodec.encode(bundle));
    }

    @Test
    void preservesPresentNullSectionsAndNullPayloadSlots() {
        Map<String, List<?>> sections = new LinkedHashMap<>();
        sections.put(ContentType.RACES.wireType(), null);
        sections.put(
                ContentType.FEATS.wireType(),
                java.util.Arrays.asList((SamplePayload) null, new SamplePayload("Alert", Map.of())));

        String encoded = codec.encode(new ContentBundle(sections));
        ContentBundleDocument decoded = codec.decode(
                encoded,
                new ContentPayloadSchema(Map.of(
                        ContentType.RACES, SamplePayload.class,
                        ContentType.FEATS, SamplePayload.class)));

        assertNull(decoded.manifest().sectionCount(ContentType.RACES));
        assertNull(decoded.bundle().items(ContentType.RACES));
        assertNull(decoded.bundle().items(ContentType.FEATS).get(0));
        assertInstanceOf(SamplePayload.class, decoded.bundle().items(ContentType.FEATS).get(1));
    }

    @Test
    void rejectsUnsupportedFormatAndSchemaVersionWithStableErrors() {
        ContentBundleCodecException format = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document("other.bundle", 1, "{\"feats\":0}", "{\"feats\":[]}"),
                        ContentPayloadSchema.of(ContentType.FEATS, SamplePayload.class)));
        assertEquals(ContentBundleCodecError.UNSUPPORTED_FORMAT, format.error());
        assertEquals("$.manifest.format", format.path());

        ContentBundleCodecException version = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document("elthoria.content-bundle", 2, "{\"feats\":0}", "{\"feats\":[]}"),
                        ContentPayloadSchema.of(ContentType.FEATS, SamplePayload.class)));
        assertEquals(ContentBundleCodecError.UNSUPPORTED_SCHEMA_VERSION, version.error());
        assertEquals("$.manifest.schemaVersion", version.path());
    }

    @Test
    void rejectsUnknownTypesAndManifestSectionMismatches() {
        ContentBundleCodecException unknown = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document(
                                "elthoria.content-bundle",
                                1,
                                "{\"monsters\":0}",
                                "{\"monsters\":[]}"),
                        new ContentPayloadSchema(Map.of())));
        assertEquals(ContentBundleCodecError.UNKNOWN_CONTENT_TYPE, unknown.error());
        assertEquals("$.manifest.sectionCounts.monsters", unknown.path());

        ContentBundleCodecException mismatch = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document(
                                "elthoria.content-bundle",
                                1,
                                "{\"feats\":2}",
                                "{\"feats\":[{\"name\":\"Alert\",\"attributes\":{}}]}"),
                        ContentPayloadSchema.of(ContentType.FEATS, SamplePayload.class)));
        assertEquals(ContentBundleCodecError.INVALID_DOCUMENT, mismatch.error());
        assertEquals("$.manifest.sectionCounts.feats", mismatch.path());
    }

    @Test
    void rejectsMissingPayloadRegistrationBeforeMaterializingContent() {
        ContentBundleCodecException exception = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document(
                                "elthoria.content-bundle",
                                1,
                                "{\"spells\":0}",
                                "{\"spells\":[]}"),
                        new ContentPayloadSchema(Map.of())));

        assertEquals(ContentBundleCodecError.MISSING_PAYLOAD_TYPE, exception.error());
        assertEquals("$.sections.spells", exception.path());
    }

    @Test
    void reportsPayloadTypeFailuresAtTheExactSourceIndex() {
        ContentBundleCodecException exception = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(
                        document(
                                "elthoria.content-bundle",
                                1,
                                "{\"feats\":1}",
                                "{\"feats\":[\"not-an-object\"]}"),
                        ContentPayloadSchema.of(ContentType.FEATS, SamplePayload.class)));

        assertEquals(ContentBundleCodecError.INVALID_PAYLOAD, exception.error());
        assertEquals("$.sections.feats[0]", exception.path());
        assertTrue(exception.getMessage().contains(SamplePayload.class.getName()));
    }

    @Test
    void rejectsMalformedDuplicateAndStructurallyUnknownJson() {
        ContentBundleCodecException malformed = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode("{", new ContentPayloadSchema(Map.of())));
        assertEquals(ContentBundleCodecError.INVALID_JSON, malformed.error());

        String duplicate = "{\"manifest\":{\"format\":\"elthoria.content-bundle\","
                + "\"schemaVersion\":1,\"schemaVersion\":1,\"sectionCounts\":{}},"
                + "\"sections\":{}}";
        ContentBundleCodecException duplicateFailure = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(duplicate, new ContentPayloadSchema(Map.of())));
        assertEquals(ContentBundleCodecError.INVALID_JSON, duplicateFailure.error());

        String unknownRoot = "{\"manifest\":{\"format\":\"elthoria.content-bundle\","
                + "\"schemaVersion\":1,\"sectionCounts\":{}},"
                + "\"sections\":{},\"extra\":true}";
        ContentBundleCodecException structural = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(unknownRoot, new ContentPayloadSchema(Map.of())));
        assertEquals(ContentBundleCodecError.INVALID_DOCUMENT, structural.error());
        assertEquals("$", structural.path());
    }

    private static String document(
            String format,
            int schemaVersion,
            String counts,
            String sections) {
        return "{\"manifest\":{\"format\":\"" + format + "\","
                + "\"schemaVersion\":" + schemaVersion + ","
                + "\"sectionCounts\":" + counts + "},"
                + "\"sections\":" + sections + "}";
    }

    private record SamplePayload(String name, Map<String, Object> attributes) {
    }
}
