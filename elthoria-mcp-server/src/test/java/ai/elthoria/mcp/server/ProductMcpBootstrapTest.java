package ai.elthoria.mcp.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProductMcpBootstrapTest {
    private static final String[] STDIO = {"--mcp.server.transport=stdio"};

    @TempDir
    Path temp;

    @Test
    void privateRuntimeImportsExistingCredentialsButPinsProductPolicyAndIdentity() throws Exception {
        Map<String, String> env = environment();
        Path home = Path.of(env.get("ELTHORIA_HOME"));
        Path runtime = Files.createDirectories(home.resolve("runtime"));
        Path config = runtime.resolve("application.properties");
        String contents = "spring.datasource.username=fixture-user\nspring.datasource.password=fixture-credential\n";
        Files.writeString(config, contents);
        try (ProductMcpBootstrap bootstrap = ProductMcpBootstrap.prepare(env, STDIO)) {
            Map<String, Object> policy = bootstrap.properties();
            assertEquals("jdbc:h2:file:" + home.resolve("data") + "/elthoria;DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0",
                    policy.get("spring.datasource.url"));
            assertEquals("127.0.0.1", policy.get("server.address"));
            assertEquals("0", policy.get("server.port"));
            assertEquals("stdio", policy.get("mcp.server.transport"));
            assertEquals("false", policy.get("mcp.autoconfig.enabled"));
            assertEquals("false", policy.get("spring.h2.console.enabled"));
            assertEquals("false", policy.get("elthoria.worldsim.auto-advance.enabled"));
            assertEquals("false", policy.get("campaignbuilder.wal.archive.scheduled"));
            assertEquals("false", policy.get("kompile.remote.enabled"));
            assertEquals("false", policy.get("kompile.remote.managed-chat-enabled"));
            assertEquals("true", policy.get("kompile.local.enabled"));
            Path workspace = home.resolve("Mixed Workspace");
            assertEquals(workspace.toString(), policy.get("kompile.local.workspace"));
            assertEquals(workspace.resolve("data/input_documents/elthoria").toString(),
                    policy.get("kompile.local.sources-directory"));
            assertEquals("mixed-workspace-knowledge", policy.get("kompile.local.knowledge-base"));
            assertTrue(Files.isDirectory(workspace.resolve("data/input_documents/elthoria")));
            assertFalse(Files.exists(workspace.resolve("data/crawls")), "No second KB is bootstrapped");
            assertEquals(contents, Files.readString(config), "Bootstrap must not rewrite or log credentials");
            String arguments = String.join("\n", bootstrap.springArguments());
            assertTrue(arguments.contains("--spring.config.additional-location=optional:" + config.toUri()));
            assertFalse(arguments.contains("fixture-credential"));
            assertFalse(arguments.contains("fixture-user"));
            assertFalse(policy.containsKey("spring.datasource.password"));
            assertEquals(PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(runtime));
            assertEquals(PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(home.resolve("data")));
            assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(config));
        }
    }

    @Test
    void exclusiveOwnershipDoesNotDeleteLockInodeOrAllowConcurrentOverride() throws Exception {
        Map<String, String> env = environment();
        Path lock = Path.of(env.get("ELTHORIA_HOME")).resolve("data/.elthoria-server.lock");
        try (ProductMcpBootstrap first = ProductMcpBootstrap.prepare(env, STDIO)) {
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO));
            Map<String, String> concurrent = new HashMap<>(env);
            concurrent.put("ELTHORIA_ALLOW_CONCURRENT", "1");
            assertThrows(IllegalArgumentException.class, () -> ProductMcpBootstrap.prepare(concurrent, STDIO));
        }
        assertTrue(Files.isRegularFile(lock), "A released lock is never deleted/replaced");
        ProductMcpBootstrap previous = ProductMcpBootstrap.prepare(env, STDIO);
        previous.close();
        try (ProductMcpBootstrap reopened = ProductMcpBootstrap.prepare(env, STDIO)) {
            previous.close();
            assertNotNull(reopened);
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO),
                    "A stale close cannot clear a newer owner's in-process guard");
        }
    }

    @Test
    void ordinaryOwnershipRefusesProductBeforeChangingExistingRuntimeConfigOrCreatingSources() throws Exception {
        Map<String, String> env = environment();
        Path home = Path.of(env.get("ELTHORIA_HOME"));
        Path runtime = Files.createDirectories(home.resolve("runtime"));
        Path config = Files.writeString(runtime.resolve("application.properties"), "fixture.existing=true\n");
        Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-r--r--"));
        Files.setPosixFilePermissions(runtime, PosixFilePermissions.fromString("rwxr-xr-x"));
        try (ServerDataOwnership ordinary = ServerDataOwnership.prepareOrdinary(Map.of(ServerDataOwnership.LOCK_ENV,
                home.resolve("data").resolve(ServerDataOwnership.LOCK_FILE).toString()))) {
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO));
            assertEquals("fixture.existing=true\n", Files.readString(config));
            assertEquals(PosixFilePermissions.fromString("rw-r--r--"), Files.getPosixFilePermissions(config));
            assertEquals(PosixFilePermissions.fromString("rwxr-xr-x"), Files.getPosixFilePermissions(runtime));
            assertFalse(Files.exists(Path.of(env.get("ELTHORIA_WORKSPACE"))));
        }
        try (ProductMcpBootstrap successor = ProductMcpBootstrap.prepare(env, STDIO)) {
            assertNotNull(successor);
        }
    }

    @Test
    void rejectsOutsideSourcesIdentityEscapesAndH2OptionsBeforeCreatingState() throws Exception {
        Map<String, String> env = environment();
        Path home = Path.of(env.get("ELTHORIA_HOME"));
        for (Map.Entry<String, String> override : Map.of(
                "ELTHORIA_KNOWLEDGE_SOURCES_DIR", temp.resolve("outside").toString(),
                "ELTHORIA_KNOWLEDGE_WORKSPACE", temp.resolve("other").toString(),
                "ELTHORIA_HARNESS_DIR", temp.resolve("other").toString(),
                "ELTHORIA_KNOWLEDGE_BASE", "../other",
                "ELTHORIA_KNOWLEDGE_CRAWL_DIR", temp.resolve("other").toString(),
                "ELTHORIA_KNOWLEDGE_GRAPH", temp.resolve("other.kgraph").toString(),
                "ELTHORIA_DATA_DIR", home.resolve("data;AUTO_SERVER=TRUE").toString(),
                "ELTHORIA_AUTO_ADVANCE", "true",
                "ELTHORIA_RUNTIME_DIR", "relative-runtime").entrySet()) {
            Map<String, String> invalid = new HashMap<>(env);
            invalid.put(override.getKey(), override.getValue());
            assertThrows(IllegalArgumentException.class, () -> ProductMcpBootstrap.prepare(invalid, STDIO), override.getKey());
            assertFalse(Files.exists(home), "Invalid environment must not create runtime/data/workspace");
        }
        Map<String, String> root = new HashMap<>(env);
        root.put("ELTHORIA_KNOWLEDGE_SOURCES_DIR", home.resolve("Mixed Workspace/data/input_documents").toString());
        assertThrows(IllegalArgumentException.class, () -> ProductMcpBootstrap.prepare(root, STDIO));
    }

    @Test
    void rejectsSymlinkedParentsSourcesConfigAndLockWithoutFollowingThem() throws Exception {
        Path outside = Files.createDirectory(temp.resolve("outside"));
        Path link = Files.createSymbolicLink(temp.resolve("link"), outside);
        for (String key : List.of("ELTHORIA_RUNTIME_DIR", "ELTHORIA_DATA_DIR", "ELTHORIA_WORKSPACE")) {
            Map<String, String> env = environment();
            env.put(key, link.resolve("child").toString());
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO), key);
            assertFalse(Files.exists(outside.resolve("child")));
        }
        Map<String, String> env = environment();
        Path home = Path.of(env.get("ELTHORIA_HOME"));
        Path root = Files.createDirectories(home.resolve("Mixed Workspace/data/input_documents"));
        Files.createSymbolicLink(root.resolve("elthoria"), outside);
        assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO));
        Files.delete(root.resolve("elthoria"));
        for (Path target : List.of(home.resolve("runtime/application.properties"),
                home.resolve("data/.elthoria-server.lock"), home.resolve("data/elthoria.mv.db"),
                home.resolve("runtime/data/wal"))) {
            Files.createDirectories(target.getParent());
            Files.createSymbolicLink(target, outside.resolve("untouched"));
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, STDIO));
            assertFalse(Files.exists(outside.resolve("untouched")));
            Files.delete(target);
        }
    }

    @Test
    void productRequiresExplicitOptInAndFixedApplicationArguments() throws Exception {
        assertFalse(ProductMcpBootstrap.enabled(Map.of()));
        assertFalse(ProductMcpBootstrap.enabled(Map.of("ELTHORIA_KOMPILE_HARNESS_CHILD", "true")));
        assertFalse(ProductMcpBootstrap.enabled(Map.of("ELTHORIA_PRODUCT_BOOTSTRAP", "false")));
        assertThrows(IllegalArgumentException.class,
                () -> ProductMcpBootstrap.enabled(Map.of("ELTHORIA_PRODUCT_BOOTSTRAP", "yes")));
        Map<String, String> missingChild = environment();
        missingChild.remove("ELTHORIA_KOMPILE_HARNESS_CHILD");
        assertThrows(IllegalArgumentException.class, () -> ProductMcpBootstrap.prepare(missingChild, STDIO));
        for (String[] arguments : List.of(new String[0], new String[]{"--mcp.server.transport=sse"},
                new String[]{STDIO[0], "--server.port=8080"}, new String[]{STDIO[0], "--spring.datasource.url=other"})) {
            assertThrows(IllegalArgumentException.class, () -> ProductMcpBootstrap.prepare(environment(), arguments));
        }
    }

    private Map<String, String> environment() {
        Map<String, String> env = new HashMap<>();
        Path home = temp.resolve("home");
        env.put("ELTHORIA_PRODUCT_BOOTSTRAP", "true");
        env.put("ELTHORIA_KOMPILE_HARNESS_CHILD", "true");
        env.put("ELTHORIA_HOME", home.toString());
        env.put("ELTHORIA_WORKSPACE", home.resolve("Mixed Workspace").toString());
        return env;
    }
}
