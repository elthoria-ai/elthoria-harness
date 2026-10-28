package ai.elthoria.contentio;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemContentArchiveStoreTest {

    @TempDir
    Path tempDirectory;

    @Test
    void savesFindsAndListsThePortableTwoFileLayout() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "portable bundle");

        store.save(archive);

        Path archiveDirectory = tempDirectory.resolve(archive.metadata().id());
        assertTrue(Files.isRegularFile(
                archiveDirectory.resolve(FileSystemContentArchiveStore.METADATA_FILE)));
        assertTrue(Files.isRegularFile(
                archiveDirectory.resolve(FileSystemContentArchiveStore.BUNDLE_FILE)));
        try (var entries = Files.list(archiveDirectory)) {
            assertEquals(
                    List.of("bundle.json", "metadata.json"),
                    entries.map(path -> path.getFileName().toString()).sorted().toList());
        }
        assertEquals(archive.metadata(), store.list().get(0));
        ContentArchive loaded = store.find(archive.metadata().id()).orElseThrow();
        assertEquals(archive.metadata(), loaded.metadata());
        assertArrayEquals(archive.content(), loaded.content());
    }

    @Test
    void saveIsCreateOnly() {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("b", "same immutable bundle");
        store.save(archive);

        ContentArchiveException exception =
                assertThrows(ContentArchiveException.class, () -> store.save(archive));

        assertEquals(ContentArchiveError.ALREADY_EXISTS, exception.error());
        assertArrayEquals(
                archive.content(),
                store.find(archive.metadata().id()).orElseThrow().content());
    }

    @Test
    void rejectsTraversalBeforeTouchingTheFilesystem() {
        FileSystemContentArchiveStore store = store();

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class,
                () -> store.find("../outside"));

        assertEquals(ContentArchiveError.INVALID_ARCHIVE_ID, exception.error());
        assertFalse(Files.exists(tempDirectory.resolve("outside")));
    }

    @Test
    void reportsCorruptMetadata() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("c", "metadata corruption");
        store.save(archive);
        Files.writeString(
                tempDirectory.resolve(archive.metadata().id())
                        .resolve(FileSystemContentArchiveStore.METADATA_FILE),
                "{not-json",
                StandardCharsets.UTF_8);

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class,
                () -> store.find(archive.metadata().id()));

        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE, exception.error());
    }

    @Test
    void reportsMissingBundle() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("d", "missing bundle");
        store.save(archive);
        Files.delete(tempDirectory.resolve(archive.metadata().id())
                .resolve(FileSystemContentArchiveStore.BUNDLE_FILE));

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class,
                () -> store.find(archive.metadata().id()));

        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE, exception.error());
    }

    @Test
    void archivesSurviveAdapterRestartWhileIncompleteWorkDirectoriesStayInvisible()
            throws IOException {
        FileSystemContentArchiveStore firstStore = store();
        ContentArchive archive = archive("f", "restart persistence");
        firstStore.save(archive);
        Path incomplete = Files.createDirectory(tempDirectory.resolve(".pending-crashed-writer"));
        Files.writeString(incomplete.resolve("partial"), "not published", StandardCharsets.UTF_8);
        Files.createDirectory(tempDirectory.resolve(".deleting-crashed-writer"));

        FileSystemContentArchiveStore restarted = store();

        assertEquals(List.of(archive.metadata()), restarted.list());
        assertArrayEquals(
                archive.content(),
                restarted.find(archive.metadata().id()).orElseThrow().content());
    }

    @Test
    void deleteAtomicallyRemovesTheVisibleArchiveAndLeavesNoWorkDirectories() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("e", "delete me");
        store.save(archive);

        assertTrue(store.delete(archive.metadata().id()));
        assertFalse(store.delete(archive.metadata().id()));
        assertTrue(store.find(archive.metadata().id()).isEmpty());
        try (var entries = Files.list(tempDirectory)) {
            assertTrue(entries.noneMatch(path -> path.getFileName().toString().startsWith(".")));
        }
    }

    @Test
    void normalizesTheRootAndCreatesItOnlyWhenUsed() {
        Path root = tempDirectory.resolve("unused").resolve("..").resolve("archives");
        FileSystemContentArchiveStore store = new FileSystemContentArchiveStore(
                root, new ObjectMapper().findAndRegisterModules());

        assertEquals(tempDirectory.resolve("archives").toAbsolutePath(), store.root());
        assertFalse(Files.exists(store.root()));
        assertTrue(store.list().isEmpty());
        assertTrue(Files.isDirectory(store.root()));
    }

    @Test
    void rejectsInvalidFindAndDeleteIdsWithoutCreatingTheRoot() {
        Path root = tempDirectory.resolve("uninitialized");
        FileSystemContentArchiveStore store = new FileSystemContentArchiveStore(
                root, new ObjectMapper());

        for (String invalid : List.of("../outside", "/outside", ".pending-partial", "archive-a")) {
            assertEquals(ContentArchiveError.INVALID_ARCHIVE_ID,
                    assertThrows(ContentArchiveException.class,
                            () -> store.find(invalid)).error());
            assertEquals(ContentArchiveError.INVALID_ARCHIVE_ID,
                    assertThrows(ContentArchiveException.class,
                            () -> store.delete(invalid)).error());
        }
        assertFalse(Files.exists(root));
    }

    @Test
    void cannotOverwriteExistingArchiveWithDifferentMetadataOrContent() {
        FileSystemContentArchiveStore store = store();
        ContentArchive original = archive("a", "original immutable content");
        ContentArchive replacement = archive("a", "different content under the same id");
        store.save(original);

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class, () -> store.save(replacement));

        assertEquals(ContentArchiveError.ALREADY_EXISTS, exception.error());
        assertEquals(original.metadata().id(), exception.archiveId());
        ContentArchive loaded = store.find(original.metadata().id()).orElseThrow();
        assertEquals(original.metadata(), loaded.metadata());
        assertArrayEquals(original.content(), loaded.content());
    }

    @Test
    void failedMetadataWriteCleansStagingAndNeverPublishesPartialArchive() throws IOException {
        SimpleModule failingModule = new SimpleModule();
        failingModule.addSerializer(ContentArchiveMetadata.class,
                new JsonSerializer<ContentArchiveMetadata>() {
                    @Override
                    public void serialize(
                            ContentArchiveMetadata value,
                            JsonGenerator generator,
                            SerializerProvider provider) throws IOException {
                        throw new IOException("Simulated metadata write failure");
                    }
                });
        ObjectMapper failingMapper = new ObjectMapper().registerModule(failingModule);
        FileSystemContentArchiveStore store = new FileSystemContentArchiveStore(
                tempDirectory, failingMapper);
        ContentArchive archive = archive("a", "must not be published");

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class, () -> store.save(archive));

        assertEquals(ContentArchiveError.STORE_FAILURE, exception.error());
        assertEquals(archive.metadata().id(), exception.archiveId());
        assertTrue(store.list().isEmpty());
        assertTrue(store.find(archive.metadata().id()).isEmpty());
        try (var entries = Files.list(tempDirectory)) {
            assertEquals(0, entries.count());
        }
        FileSystemContentArchiveStore healthyStore = store();
        healthyStore.save(archive);
        assertArrayEquals(archive.content(),
                healthyStore.find(archive.metadata().id()).orElseThrow().content());
    }

    @Test
    void reportsMetadataThatNamesADifferentArchive() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "original content");
        store.save(archive);
        new ObjectMapper().findAndRegisterModules().writeValue(
                tempDirectory.resolve(archive.metadata().id())
                        .resolve(FileSystemContentArchiveStore.METADATA_FILE).toFile(),
                archive("b", "other content").metadata());

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class, () -> store.find(archive.metadata().id()));

        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE, exception.error());
        assertEquals(archive.metadata().id(), exception.archiveId());
    }

    @Test
    void reportsBundleLengthThatDoesNotMatchMetadata() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "complete content");
        store.save(archive);
        Files.writeString(tempDirectory.resolve(archive.metadata().id())
                .resolve(FileSystemContentArchiveStore.BUNDLE_FILE), "truncated");

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class, () -> store.find(archive.metadata().id()));

        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE, exception.error());
        assertEquals(archive.metadata().id(), exception.archiveId());
    }

    @Test
    void reportsMissingMetadataWhenFindingOrListing() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "missing metadata");
        store.save(archive);
        Files.delete(tempDirectory.resolve(archive.metadata().id())
                .resolve(FileSystemContentArchiveStore.METADATA_FILE));

        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class,
                        () -> store.find(archive.metadata().id())).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class, store::list).error());
    }

    @Test
    void rejectsARegularFileAtAnArchivePathWithoutOverwritingOrDeletingIt() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "new archive");
        Path collision = tempDirectory.resolve(archive.metadata().id());
        Files.writeString(collision, "unrelated file");

        assertEquals(ContentArchiveError.ALREADY_EXISTS,
                assertThrows(ContentArchiveException.class,
                        () -> store.save(archive)).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class,
                        () -> store.find(archive.metadata().id())).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class, store::list).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class,
                        () -> store.delete(archive.metadata().id())).error());
        assertEquals("unrelated file", Files.readString(collision));
    }

    @Test
    void rejectsSymlinkedArchiveDirectoryWithoutFollowingOrDeletingItsTarget() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "new archive");
        Path outsideRoot = Files.createDirectory(tempDirectory.resolve("outside"));
        Path marker = Files.writeString(outsideRoot.resolve("marker"), "must survive");
        Path link = Files.createSymbolicLink(
                tempDirectory.resolve(archive.metadata().id()), outsideRoot);

        assertEquals(ContentArchiveError.ALREADY_EXISTS,
                assertThrows(ContentArchiveException.class,
                        () -> store.save(archive)).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class,
                        () -> store.find(archive.metadata().id())).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class, store::list).error());
        assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                assertThrows(ContentArchiveException.class,
                        () -> store.delete(archive.metadata().id())).error());
        assertTrue(Files.isSymbolicLink(link));
        assertEquals("must survive", Files.readString(marker));
    }

    @Test
    void rejectsSymlinkedMetadataAndBundleFiles() throws IOException {
        FileSystemContentArchiveStore store = store();
        ContentArchive archive = archive("a", "real archive content");
        store.save(archive);
        Path archiveDirectory = tempDirectory.resolve(archive.metadata().id());

        for (String name : List.of(FileSystemContentArchiveStore.METADATA_FILE,
                FileSystemContentArchiveStore.BUNDLE_FILE)) {
            Path file = archiveDirectory.resolve(name);
            byte[] content = Files.readAllBytes(file);
            Path target = Files.write(tempDirectory.resolve("outside-" + name), content);
            Files.delete(file);
            Files.createSymbolicLink(file, target);

            assertEquals(ContentArchiveError.CORRUPT_ARCHIVE,
                    assertThrows(ContentArchiveException.class,
                            () -> store.find(archive.metadata().id())).error());
            assertArrayEquals(content, Files.readAllBytes(target));
            Files.delete(file);
            Files.write(file, content);
        }
        assertArrayEquals(archive.content(),
                store.find(archive.metadata().id()).orElseThrow().content());
    }

    @Test
    void rejectsSymlinkedRootWithoutChangingItsTarget() throws IOException {
        Path target = Files.createDirectory(tempDirectory.resolve("outside"));
        Path link = Files.createSymbolicLink(tempDirectory.resolve("archives"), target);
        FileSystemContentArchiveStore store = new FileSystemContentArchiveStore(
                link, new ObjectMapper().findAndRegisterModules());

        assertEquals(ContentArchiveError.STORE_FAILURE,
                assertThrows(ContentArchiveException.class,
                        () -> store.save(archive("a", "must not be saved"))).error());
        assertEquals(ContentArchiveError.STORE_FAILURE,
                assertThrows(ContentArchiveException.class, store::list).error());
        try (var entries = Files.list(target)) {
            assertEquals(0, entries.count());
        }
    }

    @Test
    void reportsAFileUsedAsTheRootWithoutChangingIt() throws IOException {
        Path root = Files.writeString(tempDirectory.resolve("not-a-directory"), "keep me");
        FileSystemContentArchiveStore store = new FileSystemContentArchiveStore(
                root, new ObjectMapper());

        assertEquals(ContentArchiveError.STORE_FAILURE,
                assertThrows(ContentArchiveException.class, store::list).error());
        assertEquals("keep me", Files.readString(root));
    }

    private FileSystemContentArchiveStore store() {
        return new FileSystemContentArchiveStore(
                tempDirectory,
                new ObjectMapper().findAndRegisterModules());
    }

    private static ContentArchive archive(String digit, String value) {
        byte[] content = value.getBytes(StandardCharsets.UTF_8);
        String archiveId = "archive-" + digit.repeat(64);
        return new ContentArchive(
                new ContentArchiveMetadata(
                        archiveId,
                        "Archive " + digit,
                        Instant.parse("2026-08-15T00:00:00Z"),
                        sha256(content),
                        content.length,
                        1,
                        Map.of("feats", 1)),
                content);
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
