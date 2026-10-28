package ai.elthoria.contentio.workbench;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

class WorkbenchStoreTest {
    @TempDir Path temporary;
    public record Fixture(int schemaVersion, String name) { }
    @Test void immutableRevisionsSurviveRestartAndRejectConflicts() throws Exception {
        Path workspace = temporary.resolve("workspace");
        WorkbenchStore store = new WorkbenchStore(workspace, new WorkbenchCodec());
        store.locked(() -> { store.append("library", "record-1", 0, new Fixture(1, "first")); return null; });
        assertThrows(IOException.class, () -> store.locked(() -> { store.append("library", "record-1", 0, new Fixture(1, "overwrite")); return null; }));
        store.locked(() -> { store.append("library", "record-1", 1, new Fixture(1, "second")); return null; });
        WorkbenchStore restarted = new WorkbenchStore(workspace, new WorkbenchCodec());
        assertEquals("second", restarted.read("library", "record-1", 0, Fixture.class).name());
        assertEquals("first", restarted.read("library", "record-1", 1, Fixture.class).name());
        assertEquals(List.of(1, 2), restarted.revisions("library", "record-1"));
        assertEquals(List.of("record-1"), restarted.ids("library"));
    }
    @Test void rejectsTraversalSymlinkParentsAndSymlinkFinalFiles() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary.resolve("workspace"), new WorkbenchCodec());
        Path outside = Files.createDirectory(temporary.resolve("outside"));
        assertThrows(IOException.class, () -> store.immutable(Path.of("../outside/secret.json"), Map.of()));
        assertThrows(IllegalArgumentException.class, () -> store.manifest("library", "../escape", 1));
        Files.createSymbolicLink(store.workspace().resolve("data/content/library"), outside);
        assertThrows(IOException.class, () -> store.locked(() -> { store.append("library", "r1", 0, Map.of()); return null; }));
        Path destination = Files.writeString(outside.resolve("keep"), "original");
        Files.createSymbolicLink(store.workspace().resolve("data/target"), destination);
        assertThrows(IOException.class, () -> store.replace(Path.of("data/target"), new byte[]{1}));
        assertEquals("original", Files.readString(destination));
    }
    @Test void publicationWritesReplaceAtomicallyWhileImmutableFilesNeverOverwrite() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        Path target = Path.of("data/input_documents/elthoria/published/r1.md");
        store.locked(() -> { store.replace(target, "first".getBytes()); store.replace(target, "second".getBytes()); return null; });
        assertEquals("second", new String(store.read(target, 100)));
        assertThrows(IOException.class, () -> store.immutable(target, "third".getBytes()));
        assertEquals("second", new String(store.read(target, 100)));
    }
    @Test void simultaneousInstancesCannotBothAppendSameExpectedRevision() throws Exception {
        WorkbenchStore first = new WorkbenchStore(temporary, new WorkbenchCodec());
        WorkbenchStore second = new WorkbenchStore(temporary, new WorkbenchCodec());
        var pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            var a = pool.submit(() -> appendAfter(first, start)); var b = pool.submit(() -> appendAfter(second, start));
            start.countDown();
            assertNotEquals(a.get(), b.get());
            assertEquals(1, first.latest("library", "r1"));
        } finally { pool.shutdownNow(); }
    }
    @Test void snapshotsAreBoundedAnchoredAndDetectBaselineChanges() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        store.immutable(Path.of("sources/nested/a.md"), "alpha".getBytes());
        store.immutable(Path.of("sources/b.md"), "beta".getBytes());
        Map<String, String> snapshot = store.locked(() -> store.snapshot(Path.of("sources"), 2, 9));
        assertEquals(Map.of("nested/a.md", WorkbenchCodec.sha256("alpha".getBytes()),
                "b.md", WorkbenchCodec.sha256("beta".getBytes())), snapshot);
        assertThrows(IOException.class, () -> store.snapshot(Path.of("sources"), 1, 9));
        assertThrows(IOException.class, () -> store.snapshot(Path.of("sources"), 2, 8));
        store.replace(Path.of("sources/b.md"), "changed".getBytes());
        assertNotEquals(snapshot, store.snapshot(Path.of("sources"), 2, 20));
        Files.createSymbolicLink(temporary.resolve("sources/link"), temporary.resolve("sources/b.md"));
        assertThrows(IOException.class, () -> store.snapshot(Path.of("sources"), 3, 100));
    }
    @Test void revisionCatalogValidatesLimitsAndHandlesMissingCollections() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        assertEquals(Map.of(), store.revisionCatalog("library", 1));
        assertEquals(Map.of(), store.revisionCatalog("library", 4096));
        assertThrows(IOException.class, () -> store.revisionCatalog("library", 0));
        assertThrows(IOException.class, () -> store.revisionCatalog("library", 4097));
        assertThrows(IllegalArgumentException.class, () -> store.revisionCatalog("../library", 1));
    }
    @Test void revisionCatalogBoundsIdDirectoriesEvenWhenNoneHaveManifests() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        for (int i = 1; i <= 3; i++) store.directory(Path.of("data/content/library", "r" + i));
        assertEquals(Map.of(), store.revisionCatalog("library", 3));
        IOException failure = assertThrows(IOException.class, () -> store.revisionCatalog("library", 2));
        assertTrue(failure.getMessage().contains("entry limit"));
    }
    @Test void revisionCatalogSharesOneBudgetAcrossIdsAndAllRevisionDirectories() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        for (String id : List.of("r2", "r1")) {
            store.immutable(store.manifest("library", id, 1), new Fixture(1, id));
            store.directory(Path.of("data/content/library", id, "2"));
            store.directory(Path.of("data/content/library", id, "3"));
        }
        // Two ID entries plus six revision entries, including four interrupted revisions.
        assertEquals(Map.of("r1", List.of(1), "r2", List.of(1)), store.revisionCatalog("library", 8));
        IOException failure = assertThrows(IOException.class, () -> store.revisionCatalog("library", 7));
        assertTrue(failure.getMessage().contains("entry limit"));
    }
    @Test void revisionCatalogSortsCommittedIdsAndRevisionsDeterministically() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        for (String id : List.of("zeta", "alpha")) {
            for (int revision : List.of(10, 2, 1))
                store.immutable(store.manifest("library", id, revision), new Fixture(1, id));
            store.directory(Path.of("data/content/library", id, "3"));
            store.directory(Path.of("data/content/library", id, "not-a-revision"));
        }
        Map<String, List<Integer>> catalog = store.locked(() -> store.revisionCatalog("library", 12));
        assertEquals(List.of("alpha", "zeta"), List.copyOf(catalog.keySet()));
        assertEquals(Map.of("alpha", List.of(1, 2, 10), "zeta", List.of(1, 2, 10)), catalog);
        assertEquals(catalog, store.revisionCatalog("library", 12));
        assertThrows(UnsupportedOperationException.class, () -> catalog.put("other", List.of(1)));
        assertThrows(UnsupportedOperationException.class, () -> catalog.get("alpha").add(20));
        // The existing enumeration API keeps its behavior.
        assertEquals(List.of("alpha", "zeta"), store.ids("library"));
        assertEquals(List.of(1, 2, 10), store.revisions("library", "alpha"));
        assertEquals(10, store.latest("library", "alpha"));
    }
    @Test void revisionCatalogCountsNonDirectoriesAndPendingEntriesAtBothLevels() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary, new WorkbenchCodec());
        store.immutable(store.manifest("library", "r1", 1), new Fixture(1, "committed"));
        for (Path directory : List.of(Path.of("data/content/library"), Path.of("data/content/library/r1"))) {
            store.immutable(directory.resolve("2"), new byte[]{1});
            store.immutable(directory.resolve(".pending-file"), new byte[]{1});
            store.directory(directory.resolve(".pending-directory"));
        }
        // Four collection entries plus four revision-level entries; skipped entries still count.
        assertEquals(Map.of("r1", List.of(1)), store.revisionCatalog("library", 8));
        IOException failure = assertThrows(IOException.class, () -> store.revisionCatalog("library", 7));
        assertTrue(failure.getMessage().contains("entry limit"));
    }
    @Test void revisionCatalogRejectsSymlinksIncludingPendingEntriesAndManifests() throws Exception {
        WorkbenchStore store = new WorkbenchStore(temporary.resolve("workspace"), new WorkbenchCodec());
        Path outside = Files.createDirectory(temporary.resolve("outside"));
        Path library = store.workspace().resolve("data/content/library");
        Files.createSymbolicLink(library, outside);
        assertThrows(IOException.class, () -> store.revisionCatalog("library", 4096));
        Files.delete(library);
        store.directory(Path.of("data/content/library"));
        for (String name : List.of("r1", ".pending-id")) {
            Path link = Files.createSymbolicLink(library.resolve(name), outside);
            assertThrows(IOException.class, () -> store.revisionCatalog("library", 4096));
            Files.delete(link);
        }
        store.directory(Path.of("data/content/library/r1"));
        for (String name : List.of("1", ".pending-revision")) {
            Path link = Files.createSymbolicLink(library.resolve("r1").resolve(name), outside);
            assertThrows(IOException.class, () -> store.revisionCatalog("library", 4096));
            Files.delete(link);
        }
        store.directory(Path.of("data/content/library/r1/1"));
        Path outsideManifest = Files.writeString(outside.resolve("manifest.json"), "{}");
        Files.createSymbolicLink(library.resolve("r1/1/manifest.json"), outsideManifest);
        assertThrows(IOException.class, () -> store.revisionCatalog("library", 4096));
    }
    private boolean appendAfter(WorkbenchStore store, CountDownLatch start) throws Exception {
        start.await();
        try { store.locked(() -> { store.append("library", "r1", 0, new Fixture(1, "one winner")); return null; }); return true; }
        catch (IOException conflict) { assertTrue(conflict.getMessage().contains("conflict")); return false; }
    }
}
