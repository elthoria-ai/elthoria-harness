///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 17+
//DESCRIPTION Portable JBang entrypoint for Elthoria Harness (any-platform JVM distribution)

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Zero-dependency JBang launcher for the Elthoria Harness any-platform distribution.
 *
 * <p>When executed inside an unpacked {@code elthoria-harness-<version>-any} directory,
 * it delegates directly to the local distribution offline. When executed remotely via
 * {@code jbang elthoria@elthoria-ai/elthoria-harness}, it downloads and SHA-256-verifies
 * {@code elthoria-harness-any.zip} from GitHub Releases into {@code ~/.elthoria/components/elthoria/jbang}
 * (never touching {@code ~/.kompile}) and delegates to it.
 */
public final class Elthoria {
    private static final String DEFAULT_REPO = "elthoria-ai/elthoria-harness";
    private static final String DEFAULT_ASSET = "elthoria-harness-any.zip";

    public static void main(String[] args) throws Exception {
        List<String> argv = new ArrayList<>(List.of(args));
        if (!argv.isEmpty() && ("--jbang-info".equals(argv.get(0)) || "jbang-info".equals(argv.get(0)))) {
            printInfo(resolveLocalDistRoot());
            return;
        }
        if (argv.isEmpty() || "-h".equals(argv.get(0)) || "--help".equals(argv.get(0)) || "help".equals(argv.get(0))) {
            Path local = resolveLocalDistRoot();
            if (local != null && Files.isExecutable(local.resolve("bin/elthoria")) && !isWindows()) {
                System.exit(delegate(local, argv));
            }
            printUsage(local);
            return;
        }

        Path distRoot = resolveLocalDistRoot();
        if (distRoot == null) {
            distRoot = ensureDownloadedDistribution();
        }
        if ("--version".equals(argv.get(0)) || "version".equals(argv.get(0))) {
            Path versionFile = distRoot.resolve("share/elthoria/VERSION");
            String version = Files.isRegularFile(versionFile)
                    ? Files.readString(versionFile, StandardCharsets.UTF_8).trim()
                    : "unknown";
            System.out.println("elthoria-harness " + version + " (jbang/any)");
            return;
        }
        System.exit(delegate(distRoot, argv));
    }

    private static Path resolveLocalDistRoot() {
        String explicit = System.getenv("ELTHORIA_DIST_HOME");
        if (explicit != null && !explicit.isBlank()) {
            Path candidate = Path.of(explicit).toAbsolutePath().normalize();
            if (isDistRoot(candidate)) {
                return candidate;
            }
        }
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (isDistRoot(cwd)) {
            return cwd;
        }
        try {
            URI codeSource = Elthoria.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path cursor = Path.of(codeSource).toAbsolutePath().normalize();
            for (int i = 0; i < 6 && cursor != null; i++, cursor = cursor.getParent()) {
                if (isDistRoot(cursor)) {
                    return cursor;
                }
            }
        } catch (Exception ignored) {
            // Fall through to remote/cached resolution.
        }
        Path installedCurrent = elthoriaHome().resolve("components/elthoria/current");
        if (isDistRoot(installedCurrent)) {
            return installedCurrent;
        }
        return null;
    }

    private static boolean isDistRoot(Path dir) {
        return Files.isRegularFile(dir.resolve("share/elthoria/VERSION"))
                && Files.isRegularFile(dir.resolve("lib/elthoria-mcp-server.jar"));
    }

    private static Path elthoriaHome() {
        String env = System.getenv("ELTHORIA_HOME");
        if (env != null && !env.isBlank()) {
            return Path.of(env).toAbsolutePath().normalize();
        }
        return Path.of(System.getProperty("user.home"), ".elthoria").toAbsolutePath().normalize();
    }

    private static Path ensureDownloadedDistribution() throws Exception {
        String repo = envOrDefault("ELTHORIA_RELEASE_REPO", DEFAULT_REPO);
        String version = System.getenv("ELTHORIA_VERSION");
        boolean forceRefresh = "1".equals(System.getenv("ELTHORIA_JBANG_REFRESH"));

        String baseUrl;
        String assetName;
        String cacheKey;
        if (version != null && !version.isBlank()) {
            String tag = version.startsWith("v") ? version : "v" + version;
            String cleanVer = version.startsWith("v") ? version.substring(1) : version;
            baseUrl = "https://github.com/" + repo + "/releases/download/" + tag;
            assetName = "elthoria-harness-" + cleanVer + "-any.zip";
            cacheKey = cleanVer;
        } else {
            baseUrl = envOrDefault("ELTHORIA_RELEASE_BASE_URL",
                    "https://github.com/" + repo + "/releases/latest/download");
            assetName = DEFAULT_ASSET;
            cacheKey = "latest";
        }

        Path cacheRoot = elthoriaHome().resolve("components/elthoria/jbang").resolve(cacheKey);
        Path cachedDist = findExtractedDistRoot(cacheRoot);
        if (!forceRefresh && cachedDist != null) {
            return cachedDist;
        }

        Files.createDirectories(cacheRoot);
        Path zipPath = cacheRoot.resolve(assetName);
        Path shaPath = cacheRoot.resolve(assetName + ".sha256");

        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15))
                .build();

        String zipUrl = baseUrl.replaceAll("/+$", "") + "/" + assetName;
        String shaUrl = zipUrl + ".sha256";
        System.err.println("Fetching Elthoria harness (" + assetName + ") from " + zipUrl + "...");
        download(client, zipUrl, zipPath);
        download(client, shaUrl, shaPath);
        verifySha256(zipPath, shaPath);

        Path staging = cacheRoot.resolve("unpacked");
        deleteRecursively(staging);
        Files.createDirectories(staging);
        unzipSafe(zipPath, staging);
        Path extracted = findExtractedDistRoot(staging);
        if (extracted == null) {
            throw new IOException("Downloaded archive did not contain an Elthoria harness distribution root");
        }
        makeExecutable(extracted.resolve("bin/elthoria"));
        makeExecutable(extracted.resolve("libexec/elthoria-server"));
        makeExecutable(extracted.resolve("install.sh"));
        makeBinDirExecutable(extracted.resolve("runtime/kompile/bin"));
        return extracted;
    }

    private static Path findExtractedDistRoot(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return null;
        }
        if (isDistRoot(root)) {
            return root;
        }
        Path unpacked = root.resolve("unpacked");
        if (Files.isDirectory(unpacked)) {
            Path found = findExtractedDistRoot(unpacked);
            if (found != null) {
                return found;
            }
        }
        try (var stream = Files.list(root)) {
            for (Path child : stream.toList()) {
                if (Files.isDirectory(child) && isDistRoot(child)) {
                    return child;
                }
            }
        }
        return null;
    }

    private static void download(HttpClient client, String url, Path dest) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(3))
                .header("User-Agent", "elthoria-jbang-launcher/1.0")
                .GET()
                .build();
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Download failed (HTTP " + response.statusCode() + ") for " + url);
        }
        try (InputStream body = response.body()) {
            Files.copy(body, dest, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void verifySha256(Path file, Path shaFile) throws Exception {
        String content = Files.readString(shaFile, StandardCharsets.UTF_8).trim();
        String expected = content.split("\\s+")[0].toLowerCase(Locale.ROOT);
        if (!expected.matches("[0-9a-f]{64}")) {
            throw new IOException("Invalid SHA-256 checksum file: " + shaFile);
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                digest.update(buf, 0, n);
            }
        }
        String actual = HexFormat.of().formatHex(digest.digest()).toLowerCase(Locale.ROOT);
        if (!expected.equals(actual)) {
            throw new IOException("SHA-256 mismatch for " + file.getFileName()
                    + ": expected " + expected + ", got " + actual);
        }
    }

    private static void unzipSafe(Path zipFile, Path destDir) throws IOException {
        Path normalizedRoot = destDir.toAbsolutePath().normalize();
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path target = normalizedRoot.resolve(entry.getName()).normalize();
                if (!target.startsWith(normalizedRoot)) {
                    throw new IOException("Refusing zip-slip entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zis, target, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private static int delegate(Path distRoot, List<String> argv) throws Exception {
        List<String> command = new ArrayList<>();
        if (isWindows()) {
            if (!argv.isEmpty() && "server".equals(argv.get(0))) {
                command.add("cmd.exe");
                command.add("/c");
                command.add(distRoot.resolve("bin/elthoria-server.cmd").toString());
                command.addAll(argv.subList(1, argv.size()));
            } else {
                command.add("bash");
                command.add(distRoot.resolve("bin/elthoria").toString());
                command.addAll(argv);
            }
        } else {
            command.add(distRoot.resolve("bin/elthoria").toString());
            command.addAll(argv);
        }
        ProcessBuilder pb = new ProcessBuilder(command).inheritIO();
        pb.environment().put("ELTHORIA_DIST_HOME", distRoot.toString());
        Path bundledKompile = distRoot.resolve("runtime/kompile");
        if (Files.isRegularFile(bundledKompile.resolve("bin/kompile"))) {
            pb.environment().putIfAbsent("KOMPILE_INSTALL_DIR", bundledKompile.toString());
        }
        pb.environment().putIfAbsent("ELTHORIA_JAVA",
                Path.of(System.getProperty("java.home"), isWindows() ? "bin/java.exe" : "bin/java").toString());
        return pb.start().waitFor();
    }

    private static void makeBinDirExecutable(Path binDir) throws IOException {
        if (isWindows() || !Files.isDirectory(binDir)) {
            return;
        }
        try (var stream = Files.list(binDir)) {
            for (Path entry : stream.toList()) {
                makeExecutable(entry);
            }
        }
    }

    private static void printInfo(Path distRoot) throws IOException {
        System.out.println("Elthoria Harness JBang Launcher");
        System.out.println("  java:      " + System.getProperty("java.version") + " (" + System.getProperty("java.home") + ")");
        System.out.println("  home:      " + elthoriaHome());
        System.out.println("  distRoot:  " + (distRoot == null ? "(remote GitHub Release on demand)" : distRoot));
        if (distRoot != null && Files.isRegularFile(distRoot.resolve("share/elthoria/VERSION"))) {
            System.out.println("  version:   " + Files.readString(distRoot.resolve("share/elthoria/VERSION"), StandardCharsets.UTF_8).trim());
            System.out.println("  webPanels: " + Files.isRegularFile(distRoot.resolve("share/elthoria/harness/.web/main.js")));
        }
    }

    private static void printUsage(Path distRoot) {
        System.out.println("Elthoria Harness (JBang / any-platform JVM distribution)");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  jbang elthoria@elthoria-ai/elthoria-harness <command> [args...]");
        System.out.println("  jbang --catalog ./jbang-catalog.json elthoria <command> [args...]");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("  web [options]        Launch Elthoria roleplay web chat (Tactical + Hex + World panels)");
        System.out.println("  chat [options]       Launch interactive Elthoria GM terminal chat");
        System.out.println("  server [options]     Run standalone Elthoria MCP server (stdio or sse)");
        System.out.println("  exec <prompt>        Run one non-interactive GM turn");
        System.out.println("  doctor               Verify Elthoria + Kompile harness health");
        System.out.println("  knowledge paths      Print managed local knowledge base and graph paths");
        System.out.println("  version              Print distribution version");
        System.out.println("  jbang-info           Print JBang runtime and resolved distribution paths");
        System.out.println();
        System.out.println("Resolved dist root: " + (distRoot == null ? "(downloads latest release on first run)" : distRoot));
    }

    private static void makeExecutable(Path file) {
        if (!isWindows() && Files.isRegularFile(file)) {
            file.toFile().setExecutable(true, false);
        }
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
