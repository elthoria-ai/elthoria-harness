package ai.elthoria.mcp.server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** The installed CPU/JAR product's in-process bootstrap, not a general server launcher. */
final class ProductMcpBootstrap implements AutoCloseable {
    private final ServerDataOwnership ownership;
    private final Path runtime;
    private final Map<String, Object> properties;

    private ProductMcpBootstrap(ServerDataOwnership ownership, Path runtime,
                                Map<String, Object> properties) {
        this.ownership = ownership;
        this.runtime = runtime;
        this.properties = Map.copyOf(properties);
    }

    static boolean enabled(Map<String, String> env) {
        String value = env.getOrDefault("ELTHORIA_PRODUCT_BOOTSTRAP", "false");
        if (!value.equals("true") && !value.equals("false")) {
            throw new IllegalArgumentException("ELTHORIA_PRODUCT_BOOTSTRAP must be true or false");
        }
        return value.equals("true");
    }

    static ProductMcpBootstrap prepare(Map<String, String> env, String[] args) throws IOException {
        if (!enabled(env) || !"true".equals(env.get("ELTHORIA_KOMPILE_HARNESS_CHILD"))) {
            throw new IllegalArgumentException("Product bootstrap requires both product and harness-child flags");
        }
        if (args == null || args.length != 1 || !"--mcp.server.transport=stdio".equals(args[0])) {
            throw new IllegalArgumentException("Product bootstrap accepts only the fixed stdio argument");
        }
        requireValue(env, "ELTHORIA_ALLOW_CONCURRENT", "0");
        requireValue(env, "ELTHORIA_AUTO_ADVANCE", "false");

        Path home = path(env, "ELTHORIA_HOME", Path.of(System.getProperty("user.home"), ".elthoria"));
        Path runtime = path(env, "ELTHORIA_RUNTIME_DIR", home.resolve("runtime"));
        Path data = path(env, "ELTHORIA_DATA_DIR", home.resolve("data"));
        // A semicolon would turn a directory override into additional H2 URL options.
        if (data.toString().contains(";")) {
            throw new IllegalArgumentException("ELTHORIA_DATA_DIR cannot contain H2 option delimiters");
        }
        Path workspace = path(env, "ELTHORIA_WORKSPACE", home.resolve("kompile-harness"));
        requireSamePath(env, "ELTHORIA_HARNESS_DIR", workspace);
        requireSamePath(env, "ELTHORIA_KNOWLEDGE_WORKSPACE", workspace);
        Path root = workspace.resolve("data/input_documents");
        rejectSymlinks(root);
        Path sources = path(env, "ELTHORIA_KNOWLEDGE_SOURCES_DIR", root.resolve("elthoria"));
        if (sources.equals(root) || !sources.startsWith(root)) {
            throw new IllegalArgumentException("Elthoria sources must be a strict descendant of workspace/data/input_documents");
        }
        String leaf = workspace.getFileName() == null ? "project" : workspace.getFileName().toString();
        String slug = leaf.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "-")
                .replaceAll("^-+|-+$", "");
        String base = env.getOrDefault("ELTHORIA_KNOWLEDGE_BASE", (slug.isEmpty() ? "project" : slug) + "-knowledge");
        if (!base.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")) {
            throw new IllegalArgumentException("Invalid ELTHORIA_KNOWLEDGE_BASE");
        }
        Path crawl = workspace.resolve("data/crawls").resolve(base);
        rejectSymlinks(crawl);
        rejectSymlinks(crawl.resolve("graph.kgraph"));
        requireSamePath(env, "ELTHORIA_KNOWLEDGE_CRAWL_DIR", crawl);
        requireSamePath(env, "ELTHORIA_KNOWLEDGE_GRAPH", crawl.resolve("graph.kgraph"));
        Path config = runtime.resolve("application.properties");
        Path lockPath = data.resolve(ServerDataOwnership.LOCK_FILE);
        rejectSymlinks(config);
        rejectSymlinks(lockPath);
        for (String suffix : new String[]{".mv.db", ".h2.db", ".lock.db", ".trace.db", ".temp.db"}) {
            rejectSymlinks(data.resolve("elthoria" + suffix));
        }
        rejectSymlinks(runtime.resolve("data/wal"));
        if (Files.exists(config, LinkOption.NOFOLLOW_LINKS) && !Files.isRegularFile(config, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Product runtime application.properties must be a regular file");
        }

        ServerDataOwnership ownership = ServerDataOwnership.acquire(data);
        try {
            // Do not touch runtime/configuration/shared sources before owning the database.
            privateDirectory(runtime);
            createDirectory(workspace);
            createDirectory(sources);
            if (Files.exists(config, LinkOption.NOFOLLOW_LINKS)) {
                Files.setPosixFilePermissions(config, PosixFilePermissions.fromString("rw-------"));
            }
            Map<String, Object> policy = new LinkedHashMap<>();
            policy.put("mcp.server.enabled", "true");
            policy.put("mcp.server.name", "elthoria");
            policy.put("mcp.server.transport", "stdio");
            policy.put("mcp.autoconfig.enabled", "false");
            policy.put("spring.main.web-application-type", "servlet");
            policy.put("spring.main.banner-mode", "off");
            policy.put("spring.h2.console.enabled", "false");
            policy.put("spring.devtools.restart.enabled", "false");
            policy.put("server.address", "127.0.0.1");
            policy.put("server.port", "0");
            policy.put("spring.datasource.url", "jdbc:h2:file:" + data + "/elthoria;DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0");
            policy.put("logging.config", "classpath:elthoria-mcp-logback.xml");
            policy.put("elthoria.worldsim.auto-advance.enabled", "false");
            policy.put("campaignbuilder.wal.archive.scheduled", "false");
            policy.put("kompile.remote.enabled", "false");
            policy.put("kompile.remote.managed-chat-enabled", "false");
            policy.put("kompile.local.enabled", "true");
            policy.put("kompile.local.workspace", workspace.toString());
            policy.put("kompile.local.sources-directory", sources.toString());
            policy.put("kompile.local.knowledge-base", base);
            return new ProductMcpBootstrap(ownership, runtime, policy);
        } catch (IOException | RuntimeException failure) {
            try {
                ownership.close();
            } catch (IOException closingFailure) {
                failure.addSuppressed(closingFailure);
            }
            throw failure;
        }
    }

    Map<String, Object> properties() {
        return properties;
    }

    String[] springArguments() {
        // Credentials stay in the existing private file, never reconstructed as CLI arguments.
        var arguments = new java.util.ArrayList<String>();
        properties.forEach((key, value) -> arguments.add("--" + key + "=" + value));
        arguments.add("--spring.config.additional-location=optional:" + runtime.resolve("application.properties").toUri());
        return arguments.toArray(String[]::new);
    }

    void validateRuntimeDirectory() {
        // The fixed product command sets this at JVM startup, before JDK relative-path caches.
        if (!Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize().equals(runtime)) {
            throw new IllegalArgumentException("Product JVM requires -Duser.dir matching ELTHORIA_RUNTIME_DIR");
        }
    }

    private static void requireValue(Map<String, String> env, String key, String allowed) {
        if (env.containsKey(key) && !allowed.equals(env.get(key))) {
            throw new IllegalArgumentException(key + " cannot override product ownership/lifecycle policy");
        }
    }

    private static Path path(Map<String, String> env, String key, Path fallback) throws IOException {
        String value = env.getOrDefault(key, fallback.toString());
        if (value.isBlank() || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Invalid " + key);
        }
        Path supplied = Path.of(value);
        if (!supplied.isAbsolute()) {
            throw new IllegalArgumentException(key + " must be absolute");
        }
        rejectSymlinks(supplied);
        Path normalized = supplied.normalize();
        rejectSymlinks(normalized);
        return normalized;
    }

    private static void requireSamePath(Map<String, String> env, String key, Path expected) throws IOException {
        if (!path(env, key, expected).equals(expected)) {
            throw new IllegalArgumentException(key + " must match the single product workspace identity");
        }
    }

    private static void rejectSymlinks(Path path) throws IOException {
        for (Path current = path; current != null; current = current.getParent()) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Refusing symbolic-link product path");
            }
        }
    }

    private static void createDirectory(Path directory) throws IOException {
        rejectSymlinks(directory);
        Files.createDirectories(directory, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        rejectSymlinks(directory);
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Product path is not a directory");
        }
    }

    private static void privateDirectory(Path directory) throws IOException {
        createDirectory(directory);
        Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("rwx------"));
    }

    @Override
    public void close() throws IOException {
        ownership.close();
    }
}
