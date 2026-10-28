package ai.elthoria.mcp.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ServerDataOwnershipTest {
    @TempDir
    Path temp;

    @Test
    void ordinaryOwnerRefusesProductBeforeMutationAndProductSucceedsAfterCooperativeClose() throws Exception {
        crossProcessHandoff("ordinary");
    }

    @Test
    void productOwnerRefusesOrdinaryBeforeMutationAndOrdinarySucceedsAfterCooperativeClose() throws Exception {
        crossProcessHandoff("product");
    }

    private void crossProcessHandoff(String firstMode) throws Exception {
        Path data = Files.createDirectory(temp.resolve("data"));
        Path lock = data.resolve(ServerDataOwnership.LOCK_FILE);
        Files.writeString(lock, "persistent inode; never truncate or unlink\n");
        Object inode = inode(lock);
        String secondMode = ServerDataOwnershipFixture.opposite(firstMode);
        Path secondState = temp.resolve("second-state");
        try (FixtureProcess first = new FixtureProcess(firstMode, data, temp.resolve("first-state"))) {
            first.expect("OWNED");
            assertEquals(inode, inode(lock));
            Map<String, String> before = snapshot();
            assertRefused(secondMode, data, secondState);
            assertEquals(before, snapshot(), "Refusal must precede runtime/workspace/application state changes");
            assertFalse(Files.exists(secondState));

            // A duplicate opposite-mode acquisition in the owner JVM must not open/close
            // the inode and accidentally release its POSIX lock for a third process.
            first.send("DUPLICATE");
            first.expect("GUARDED");
            assertEquals(before, snapshot(), "Same-JVM rejection must also precede mutation");
            assertRefused(secondMode, data, secondState);
            assertEquals(before, snapshot(), "The original owner must remain exclusive after both failed attempts");
            first.finishCooperatively();
            assertEquals(before, snapshot(), "Cooperative close preserves the lock file/inode and application state");
        }
        try (FixtureProcess next = new FixtureProcess(secondMode, data, secondState)) {
            next.expect("OWNED");
            assertEquals(inode, inode(lock), "Successor must lock the very same inode");
            assertEquals(secondMode, Files.readString(secondState.resolve("started")));
            next.finishCooperatively();
        }
        assertEquals(inode, inode(lock));
        assertEquals("persistent inode; never truncate or unlink\n", Files.readString(lock));
        assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(lock));
        assertEquals(PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(data));
    }

    @Test
    void bothEntryPathsShareSameJvmGuardAndStaleCloseCannotClearSuccessor() throws Exception {
        for (String firstMode : List.of("ordinary", "product")) {
            Path data = temp.resolve(firstMode).resolve("data");
            Path firstState = temp.resolve(firstMode).resolve("first");
            Path secondState = temp.resolve(firstMode).resolve("second");
            String secondMode = ServerDataOwnershipFixture.opposite(firstMode);
            AutoCloseable first = ServerDataOwnershipFixture.acquire(firstMode, data, firstState);
            try {
                assertThrows(IOException.class, () -> ServerDataOwnershipFixture.acquire(secondMode, data, secondState));
                assertFalse(Files.exists(secondState));
                assertRefused(secondMode, data, secondState);
            } finally {
                first.close();
            }
            try (AutoCloseable next = ServerDataOwnershipFixture.acquire(secondMode, data, secondState)) {
                first.close();
                assertThrows(IOException.class, () -> ServerDataOwnershipFixture.acquire(firstMode, data, firstState));
                assertRefused(firstMode, data, firstState);
            }
        }
    }

    @Test
    void hardLinkedAliasIsRejectedBeforeOpeningAnotherDescriptorForOwnedInode() throws Exception {
        Path data = temp.resolve("data");
        try (ServerDataOwnership first = ServerDataOwnership.acquire(data)) {
            Path alias = Files.createDirectory(temp.resolve("alias"));
            Files.createLink(alias.resolve(ServerDataOwnership.LOCK_FILE), data.resolve(ServerDataOwnership.LOCK_FILE));
            assertThrows(IOException.class, () -> ServerDataOwnership.acquire(alias));
            assertRefused("product", data, temp.resolve("attempt"));
        }
    }

    @Test
    void ordinaryEnvironmentContractValidatesPathsAndDoesNotImplicitlyOptIn() throws Exception {
        assertNull(ServerDataOwnership.prepareOrdinary(Map.of()));
        assertNull(ServerDataOwnership.prepareOrdinary(Map.of("ELTHORIA_ALLOW_CONCURRENT", "1")));
        for (String invalid : List.of("", "relative/.elthoria-server.lock", "/", temp.resolve("wrong.lock").toString(),
                temp.resolve("bad\npath/.elthoria-server.lock").toString())) {
            assertThrows(IllegalArgumentException.class, () -> ServerDataOwnership.prepareOrdinary(
                    Map.of(ServerDataOwnership.LOCK_ENV, invalid)));
        }
        assertFalse(Files.exists(temp.resolve("relative")));
        Path real = Files.createDirectory(temp.resolve("real"));
        Path link = Files.createSymbolicLink(temp.resolve("link"), real);
        assertThrows(IOException.class, () -> ServerDataOwnership.prepareOrdinary(Map.of(
                ServerDataOwnership.LOCK_ENV, link.resolve(ServerDataOwnership.LOCK_FILE).toString())));
        assertFalse(Files.exists(real.resolve(ServerDataOwnership.LOCK_FILE)));
        Path outside = Files.writeString(temp.resolve("outside"), "untouched");
        Files.createSymbolicLink(real.resolve(ServerDataOwnership.LOCK_FILE), outside);
        assertThrows(IOException.class, () -> ServerDataOwnership.acquire(real));
        assertEquals("untouched", Files.readString(outside));
    }

    private void assertRefused(String mode, Path data, Path state) throws Exception {
        try (FixtureProcess refused = new FixtureProcess(mode, data, state)) {
            refused.expect("REFUSED");
            refused.awaitExit();
        }
    }

    private static Object inode(Path path) throws IOException {
        Object inode = Files.readAttributes(path, BasicFileAttributes.class).fileKey();
        assertNotNull(inode, "This POSIX lock regression requires observable inode identity");
        return inode;
    }

    private Map<String, String> snapshot() throws IOException {
        Map<String, String> state = new LinkedHashMap<>();
        try (var paths = Files.walk(temp)) {
            for (Path path : paths.sorted().toList()) {
                String contents = Files.isDirectory(path) ? "directory" : Base64.getEncoder().encodeToString(Files.readAllBytes(path));
                state.put(temp.relativize(path).toString(), inode(path) + ":" + PosixFilePermissions.toString(Files.getPosixFilePermissions(path)) + ":" + contents);
            }
        }
        return state;
    }

    /** Runs only the two plain-Java bootstrap classes, without the Spring/test dependency classpath. */
    private static final class FixtureProcess implements AutoCloseable {
        private final Process process;
        private final BlockingQueue<String> output = new LinkedBlockingQueue<>();
        private boolean finished;

        FixtureProcess(String mode, Path data, Path state) throws Exception {
            String classpath = Path.of(ServerDataOwnershipFixture.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                    + File.pathSeparator + Path.of(ServerDataOwnership.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-cp", classpath, ServerDataOwnershipFixture.class.getName(), mode, data.toString(), state.toString())
                    .redirectErrorStream(true).start();
            Thread reader = new Thread(() -> {
                try (BufferedReader lines = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = lines.readLine()) != null) {
                        output.add(line);
                    }
                } catch (IOException failure) {
                    output.add(failure.toString());
                }
            }, "ownership-fixture-output");
            reader.setDaemon(true);
            reader.start();
        }

        void expect(String expected) throws InterruptedException {
            assertEquals(expected, output.poll(8, TimeUnit.SECONDS), "Unexpected ownership fixture response");
        }

        void send(String command) throws IOException {
            process.getOutputStream().write((command + "\n").getBytes(StandardCharsets.UTF_8));
            process.getOutputStream().flush();
        }

        void awaitExit() throws InterruptedException {
            assertTrue(process.waitFor(8, TimeUnit.SECONDS), "Fixture must exit cooperatively, not by forced process cleanup");
            assertEquals(0, process.exitValue(), output.toString());
            finished = true;
        }

        void finishCooperatively() throws Exception {
            send("CLOSE");
            expect("CLOSED");
            awaitExit();
        }

        @Override
        public void close() throws Exception {
            if (finished) {
                return;
            }
            // Closing the command pipe is also cooperative EOF, including assertion failures.
            try {
                process.getOutputStream().close();
                awaitExit();
            } finally {
                if (process.isAlive()) {
                    // Failure containment only; this is never accepted as a successful handoff.
                    process.destroy();
                }
            }
        }
    }
}
