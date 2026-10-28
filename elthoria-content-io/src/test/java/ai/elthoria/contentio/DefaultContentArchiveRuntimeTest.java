package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultContentArchiveRuntimeTest {

    private static final Instant FIRST_INSTANT =
            Instant.parse("2026-08-15T01:02:03Z");
    private static final ContentPayloadSchema SPELL_SCHEMA =
            ContentPayloadSchema.of(ContentType.SPELLS, ExternalSpell.class);

    @Test
    void createsLoadsAndDecodesPortableCanonicalArchive() {
        InMemoryStore store = new InMemoryStore();
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ContentArchiveRuntime runtime = runtime(codec, store, FIRST_INSTANT);
        ContentBundle bundle = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalSpell(7L, "Fireball", 3)));

        ContentArchiveMetadata metadata =
                runtime.create("  Core   Rules  ", bundle);
        ContentArchive loaded = runtime.load(metadata.id());
        ContentBundleDocument decoded =
                runtime.decode(metadata.id(), SPELL_SCHEMA);

        assertTrue(metadata.id().matches("archive-[0-9a-f]{64}"));
        assertEquals("Core Rules", metadata.label());
        assertEquals(FIRST_INSTANT, metadata.createdAt());
        assertEquals(Map.of("spells", 1), metadata.sectionCounts());
        assertEquals(metadata.byteLength(), loaded.content().length);
        assertEquals(
                new ExternalSpell(7L, "Fireball", 3),
                decoded.bundle().items(
                        ContentType.SPELLS,
                        ExternalSpell.class).get(0));
    }

    @Test
    void repeatedLabelAndContentIsIdempotentWhileDifferentLabelsAreDistinct() {
        InMemoryStore store = new InMemoryStore();
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ContentArchiveRuntime runtime = runtime(codec, store, FIRST_INSTANT);
        ContentBundle bundle = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalSpell(1L, "Shield", 1)));

        ContentArchiveMetadata first = runtime.create("Baseline", bundle);
        ContentArchiveMetadata repeated = runtime.create("Baseline", bundle);
        ContentArchiveMetadata relabeled = runtime.create("Release", bundle);

        assertEquals(first, repeated);
        assertNotEquals(first.id(), relabeled.id());
        assertEquals(2, store.archives.size());
    }

    @Test
    void listsNewestFirstWithArchiveIdTieBreaker() {
        InMemoryStore store = new InMemoryStore();
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ContentBundle bundle = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalSpell(1L, "Shield", 1)));

        ContentArchiveMetadata first =
                runtime(codec, store, FIRST_INSTANT).create("First", bundle);
        ContentArchiveMetadata second =
                runtime(codec, store, FIRST_INSTANT.plusSeconds(10))
                        .create("Second", bundle);

        assertEquals(
                List.of(second.id(), first.id()),
                runtime(codec, store, FIRST_INSTANT)
                        .list().stream()
                        .map(ContentArchiveMetadata::id)
                        .toList());
    }

    @Test
    void rejectsInvalidLabelsIdsAndMissingArchivesWithStableErrors() {
        ContentArchiveRuntime runtime = runtime(
                new JacksonContentBundleCodec(new ObjectMapper()),
                new InMemoryStore(),
                FIRST_INSTANT);
        ContentBundle bundle = new ContentBundle(Map.of());

        assertFailure(
                ContentArchiveError.INVALID_LABEL,
                () -> runtime.create("   ", bundle));
        assertFailure(
                ContentArchiveError.INVALID_ARCHIVE_ID,
                () -> runtime.load("../escape"));
        assertFailure(
                ContentArchiveError.NOT_FOUND,
                () -> runtime.load("archive-" + "0".repeat(64)));
    }

    @Test
    void detectsContentCorruptionBeforeDecode() {
        InMemoryStore store = new InMemoryStore();
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ContentArchiveRuntime runtime = runtime(codec, store, FIRST_INSTANT);
        ContentArchiveMetadata metadata = runtime.create(
                "Baseline",
                ContentBundle.single(
                        ContentType.SPELLS,
                        List.of(new ExternalSpell(1L, "Shield", 1))));
        ContentArchive original = store.archives.get(metadata.id());
        byte[] corrupted = original.content();
        corrupted[corrupted.length - 2] ^= 1;
        store.archives.put(
                metadata.id(),
                new ContentArchive(metadata, corrupted));

        assertFailure(
                ContentArchiveError.CORRUPT_ARCHIVE,
                () -> runtime.load(metadata.id()));
    }

    @Test
    void detectsMetadataManifestMismatchDuringTypedDecode() {
        InMemoryStore store = new InMemoryStore();
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ContentArchiveRuntime runtime = runtime(codec, store, FIRST_INSTANT);
        ContentArchiveMetadata metadata = runtime.create(
                "Baseline",
                ContentBundle.single(
                        ContentType.SPELLS,
                        List.of(new ExternalSpell(1L, "Shield", 1))));
        ContentArchive original = store.archives.get(metadata.id());
        ContentArchiveMetadata mismatched = new ContentArchiveMetadata(
                metadata.id(),
                metadata.label(),
                metadata.createdAt(),
                metadata.sha256(),
                metadata.byteLength(),
                metadata.schemaVersion(),
                Map.of("spells", 2));
        store.archives.put(
                metadata.id(),
                new ContentArchive(mismatched, original.content()));

        assertFailure(
                ContentArchiveError.CORRUPT_ARCHIVE,
                () -> runtime.decode(metadata.id(), SPELL_SCHEMA));
    }

    @Test
    void missingHostPayloadRegistrationRemainsAStableCodecError() {
        InMemoryStore store = new InMemoryStore();
        ContentArchiveRuntime runtime = runtime(
                new JacksonContentBundleCodec(new ObjectMapper()),
                store,
                FIRST_INSTANT);
        ContentArchiveMetadata metadata = runtime.create(
                "Baseline",
                ContentBundle.single(
                        ContentType.SPELLS,
                        List.of(new ExternalSpell(1L, "Shield", 1))));

        ContentBundleCodecException exception = assertThrows(
                ContentBundleCodecException.class,
                () -> runtime.decode(metadata.id(), new ContentPayloadSchema(Map.of())));

        assertEquals(ContentBundleCodecError.MISSING_PAYLOAD_TYPE, exception.error());
        assertEquals("$.sections.spells", exception.path());
    }

    @Test
    void contentBytesAreDefensiveAndDeleteIsIdempotent() {
        InMemoryStore store = new InMemoryStore();
        ContentArchiveRuntime runtime = runtime(
                new JacksonContentBundleCodec(new ObjectMapper()),
                store,
                FIRST_INSTANT);
        ContentArchiveMetadata metadata = runtime.create(
                "Baseline",
                new ContentBundle(Map.of()));
        ContentArchive archive = runtime.load(metadata.id());
        byte[] first = archive.content();
        byte[] expected = archive.content();

        first[0] ^= 1;

        assertArrayEquals(expected, archive.content());
        assertTrue(runtime.delete(metadata.id()));
        assertFalse(runtime.delete(metadata.id()));
    }

    private static ContentArchiveRuntime runtime(
            ContentBundleCodec codec,
            ContentArchiveStore store,
            Instant instant) {
        return new DefaultContentArchiveRuntime(
                codec,
                store,
                Clock.fixed(instant, ZoneOffset.UTC));
    }

    private static void assertFailure(
            ContentArchiveError error,
            Runnable operation) {
        ContentArchiveException exception =
                assertThrows(ContentArchiveException.class, operation::run);
        assertEquals(error, exception.error());
    }

    private static final class InMemoryStore implements ContentArchiveStore {
        private final Map<String, ContentArchive> archives =
                new LinkedHashMap<>();

        @Override
        public void save(ContentArchive archive) {
            if (archives.putIfAbsent(archive.metadata().id(), archive) != null) {
                throw new ContentArchiveException(
                        ContentArchiveError.ALREADY_EXISTS,
                        archive.metadata().id(),
                        "Archive already exists");
            }
        }

        @Override
        public List<ContentArchiveMetadata> list() {
            return archives.values().stream()
                    .map(ContentArchive::metadata)
                    .toList();
        }

        @Override
        public Optional<ContentArchive> find(String archiveId) {
            return Optional.ofNullable(archives.get(archiveId));
        }

        @Override
        public boolean delete(String archiveId) {
            return archives.remove(archiveId) != null;
        }
    }

    private record ExternalSpell(Long id, String name, int level) {
    }
}
