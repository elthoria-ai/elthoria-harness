package ai.elthoria.mcp.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElthoriaLauncherTest {

    @TempDir
    Path tempDir;

    @Test
    void helpDoesNotRequireBuiltArtifacts() throws Exception {
        assumeUnix();
        ProcessResult result = run(List.of("bash", launcher().toString(), "--help"), Map.of());

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("Elthoria engine Game Master harness"), result.output());
        assertFalse(result.output().contains("Kompile-backed"), "User-facing help must not brand the engine");
        assertTrue(result.output().contains("server [ARGS...]"));
    }

    @Test
    void webUsesInstalledPolicyAndOneLoopbackWorkspaceWithoutRawRoleFlag() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("web-dist");
        createDistributionFixture(dist);
        Path capture = tempDir.resolve("web-args.txt");
        Path context = tempDir.resolve("web-context.txt");
        Path fakeJava = executable("fake-product-java", "#!/usr/bin/env bash\nexit 99\n");
        Path fakeKompile = executable("fake-web-kompile", """
                #!/usr/bin/env bash
                printf '%s\\n' "$@" > "$ELTHORIA_CAPTURE"
                printf '%s\\n%s\\n%s\\n%s\\n%s\\n%s\\n%s\\n%s\\n' \\
                  "${KOMPILE_CHAT_PRODUCT_PROFILE:-}" "${KOMPILE_CHAT_ADDRESS:-}" \\
                  "${SERVER_ADDRESS:-}" "${KOMPILE_MCP_TRUSTED_WORKSPACE:-}" \\
                  "${ELTHORIA_JAVA:-}" "${ELTHORIA_DIST_HOME:-}" \\
                  "${ELTHORIA_RUNTIME_DIR:-}" "${ELTHORIA_DATA_DIR:-}" > "$ELTHORIA_CONTEXT_CAPTURE"
                """);
        for (List<String> command : List.of(List.of("web"), List.of("chat", "--web"))) {
            Path home = tempDir.resolve("web-home-" + command.get(0));
            Path runtime = home.resolve("private-runtime");
            Path data = home.resolve("private-data");
            var invocation = new ArrayList<>(List.of("bash", dist.resolve("bin/elthoria").toString()));
            invocation.addAll(command);
            invocation.addAll(List.of("--web-port", "9181", "--open-browser"));
            ProcessResult result = run(invocation, Map.of(
                    "ELTHORIA_KOMPILE", fakeKompile.toString(), "ELTHORIA_HOME", home.toString(),
                    "ELTHORIA_CAPTURE", capture.toString(), "ELTHORIA_CONTEXT_CAPTURE", context.toString(),
                    "ELTHORIA_JAVA", fakeJava.toString(),
                    "ELTHORIA_RUNTIME_DIR", runtime.toString(), "ELTHORIA_DATA_DIR", data.toString(),
                    "SERVER_ADDRESS", "0.0.0.0", "KOMPILE_CHAT_ADDRESS", "0.0.0.0"));
            assertEquals(0, result.exitCode(), result.output());
            Path workspace = home.resolve("kompile-harness");
            Path profile = dist.resolve("share/elthoria/harness/product-chat-policy.json");
            assertEquals(List.of("chat", "--web", "--single-chat", "--working-dir", workspace.toString(),
                    "--product-profile", profile.toString(), "--web-port", "9181", "--open-browser"),
                    Files.readAllLines(capture));
            assertEquals(List.of(profile.toString(), "127.0.0.1", "127.0.0.1", workspace.toString(),
                    fakeJava.toRealPath().toString(), dist.toRealPath().toString(),
                    runtime.toString(), data.toString()), Files.readAllLines(context));
            assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"),
                    Files.getPosixFilePermissions(runtime), "Real process cwd is prepared privately before CLI exec");
            assertFalse(Files.exists(data), "The terminal launcher does not start a DB/data owner");
            var mapper = new ObjectMapper();
            var config = mapper.readTree(workspace.resolve(".mcp.json").toFile());
            assertEquals(mapper.readTree(dist.resolve("share/elthoria/harness/product-mcp.json").toFile()), config,
                    "The direct command is a fixed installed artifact, not generated workspace policy");
            assertEquals(1, config.path("mcpServers").size());
            var server = config.path("mcpServers").path("elthoria");
            assertEquals("${ELTHORIA_JAVA}", server.path("command").asText());
            assertEquals(Map.of("ELTHORIA_KOMPILE_HARNESS_CHILD", "true", "ELTHORIA_PRODUCT_BOOTSTRAP", "true"),
                    mapper.convertValue(server.path("env"), Map.class));
            assertEquals(List.of("-Dfile.encoding=UTF-8", "-Dspring.devtools.restart.enabled=false",
                            "-Djava.awt.headless=true", "-Duser.dir=${ELTHORIA_RUNTIME_DIR}", "-cp",
                            "${ELTHORIA_DIST_HOME}/lib/elthoria-mcp-server.jar:${ELTHORIA_DIST_HOME}/lib/deps/*:${ELTHORIA_DIST_HOME}/lib/elthoria-app.jar",
                            "ai.elthoria.mcp.server.StandaloneMcpServerApplication", "--mcp.server.transport=stdio"),
                    mapper.convertValue(server.path("args"), List.class));
            assertEquals("elthoria_chat", config.path("mcpServers").path("elthoria")
                    .path("excludeTools").get(0).asText());
            assertTrue(config.path("kompile.dashboard").path("refreshAfterTools").toString()
                    .contains("mcp__elthoria__advance_world_week"));
            assertFalse(Files.exists(workspace.resolve("product-chat-policy.json")),
                    "The policy must stay an installed artifact, not a mutable workspace copy");
        }
    }

    @Test
    void webRejectsInvalidExplicitJavaBeforePreparingWorkspace() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("invalid-java-dist");
        createDistributionFixture(dist);
        Path home = tempDir.resolve("invalid-java-home");
        Path fakeKompile = executable("unused-kompile", "#!/usr/bin/env bash\nexit 99\n");
        ProcessResult result = run(List.of("bash", dist.resolve("bin/elthoria").toString(), "web"),
                Map.of("ELTHORIA_HOME", home.toString(), "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_JAVA", tempDir.resolve("missing-java").toString()));
        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("Java 17+ is required"), result.output());
        assertFalse(Files.exists(home.resolve("kompile-harness")));
    }

    @Test
    void webRejectsIdentityAndPermissionEscapesBeforeWritingWorkspace() throws Exception {
        assumeUnix();
        for (String option : List.of("--role=other", "--working-dir=/tmp", "--product-profile=/tmp/other",
                "--workspace", "--global-config", "--dangerously-skip-permissions", "--agent=codex", "--web-session-worker", "--setup")) {
            Path home = tempDir.resolve("forbidden-web-" + Math.abs(option.hashCode()));
            ProcessResult result = run(List.of("bash", launcher().toString(), "web", option),
                    Map.of("ELTHORIA_HOME", home.toString()));
            assertEquals(2, result.exitCode(), result.output());
            assertTrue(result.output().contains("Elthoria web manages"), result.output());
            assertFalse(Files.exists(home.resolve("kompile-harness")));
        }
    }

    @Test
    void webFailsClosedWhenPackagedPanelsAreMissing() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("incomplete-web-dist");
        createDistributionFixture(dist);
        Files.delete(dist.resolve("share/elthoria/harness/.web/main.js"));
        Path home = tempDir.resolve("incomplete-web-home");
        ProcessResult result = run(List.of("bash", dist.resolve("bin/elthoria").toString(), "web"),
                Map.of("ELTHORIA_HOME", home.toString()));
        assertTrue(result.exitCode() != 0, result.output());
        assertTrue(result.output().contains("web assets are missing"), result.output());
        assertFalse(Files.exists(home.resolve("kompile-harness")));
    }

    @Test
    void execGeneratesHarnessAndDelegatesToExistingKompile() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("kompile-args.txt");
        Path trustCapture = tempDir.resolve("kompile-trust.txt");
        Path knowledgeCapture = tempDir.resolve("kompile-knowledge.txt");
        Path fakeKompile = executable("fake-kompile", """
                #!/usr/bin/env bash
                printf '%s\n' "$@" > "$ELTHORIA_CAPTURE"
                printf '%s\n' "${KOMPILE_MCP_TRUSTED_WORKSPACE:-}" > "$ELTHORIA_TRUST_CAPTURE"
                printf '%s\n%s\n%s\n' \
                  "${ELTHORIA_KNOWLEDGE_WORKSPACE:-}" \
                  "${ELTHORIA_KNOWLEDGE_SOURCES_DIR:-}" \
                  "${ELTHORIA_KNOWLEDGE_BASE:-}" > "$ELTHORIA_KNOWLEDGE_CAPTURE"
                """);
        Path home = tempDir.resolve("elthoria-home");

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "exec", "Continue from the latest scene"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_CAPTURE", capture.toString(),
                        "ELTHORIA_TRUST_CAPTURE", trustCapture.toString(),
                        "ELTHORIA_KNOWLEDGE_CAPTURE", knowledgeCapture.toString(),
                        "ELTHORIA_HOME", home.toString()));

        assertEquals(0, result.exitCode(), result.output());
        List<String> arguments = Files.readAllLines(capture);
        assertEquals("chat", arguments.get(0));
        assertTrue(arguments.contains("--working-dir"));
        assertTrue(arguments.contains(home.resolve("kompile-harness").toString()));
        assertTrue(arguments.contains("--role"));
        assertTrue(arguments.contains("elthoria-gm"));
        assertTrue(arguments.contains("Continue from the latest scene"));
        assertEquals(home.resolve("kompile-harness").toString(),
                Files.readString(trustCapture).trim());

        Path harness = home.resolve("kompile-harness");
        assertTrue(Files.isRegularFile(harness.resolve(".mcp.json")));
        assertTrue(Files.isRegularFile(harness.resolve(".kompile/roles/elthoria-gm.md")));
        assertTrue(Files.isRegularFile(harness.resolve(".kompile/agents/elthoria-discord-gm.md")));
        for (String skill : List.of("elthoria-play.md", "elthoria-turn.md",
                "elthoria-recap.md", "elthoria-rules.md", "elthoria-content.md")) {
            assertTrue(Files.isRegularFile(harness.resolve(".kompile/skills").resolve(skill)));
        }
        assertEquals(Files.readString(launcher().getParent()
                        .resolve("src/main/harness/.kompile/skills/elthoria-content.md")),
                Files.readString(harness.resolve(".kompile/skills/elthoria-content.md")));
        assertTrue(Files.readString(harness.resolve(".mcp.json")).contains("\"command\": \"elthoria\""));
        assertTrue(Files.readString(harness.resolve(".mcp.json")).contains("\"required\": true"));
        // Product naming must be seeded into the managed app config so hosted
        // views brand as Elthoria, not the engine.
        var appConfig = new ObjectMapper().readTree(
                harness.resolve("config/app-index-config.json").toFile());
        assertEquals("Elthoria", appConfig.path("appTitle").asText());
        assertEquals("Elthoria", appConfig.path("productName").asText());
        assertEquals("Elthoria engine", appConfig.path("engineName").asText());
        var dashboard = new ObjectMapper().readTree(harness.resolve(".mcp.json").toFile())
                .path("kompile.dashboard");
        assertEquals("elthoria", dashboard.path("server").asText());
        assertEquals("mcp__elthoria__get_play_dashboard", dashboard.path("tool").asText());
        assertTrue(dashboard.path("readOnly").asBoolean());
        assertTrue(dashboard.path("arguments").isObject());
        assertEquals(0, dashboard.path("arguments").size());
        assertTrue(dashboard.path("refreshAfterTools").isArray());
        assertTrue(dashboard.path("refreshAfterTools").toString()
                .contains("mcp__elthoria__advance_world_week"));
        assertTrue(dashboard.path("refreshAfterTools").toString()
                .contains("mcp__elthoria__delete_character"));
        assertTrue(dashboard.path("refreshAfterTools").toString()
                .contains("mcp__elthoria__undo_last_action"));
        for (String tool : List.of("elthoria_content_sources", "elthoria_document_inspect",
                "elthoria_parse_profiles", "elthoria_content_parse_plan", "elthoria_content_capture",
                "elthoria_content_records", "elthoria_content_validate", "elthoria_content_review",
                "elthoria_content_publish", "elthoria_asset_extract", "elthoria_map_prepare",
                "elthoria_content_archive")) {
            assertFalse(dashboard.path("refreshAfterTools").toString().contains(tool), tool);
        }
        assertFalse(dashboard.has("pollInterval"));
        assertTrue(Files.isDirectory(harness.resolve("data/input_documents/elthoria")));
        assertEquals(List.of(
                        harness.toString(),
                        harness.resolve("data/input_documents/elthoria").toString(),
                        "kompile-harness-knowledge"),
                Files.readAllLines(knowledgeCapture));
    }

    @Test
    void bootstrapInjectedMcpServersAreRemovedBeforeTrust() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("trusted-config.json");
        Path fakeKompile = executable("fake-kompile-bootstrap", """
                #!/usr/bin/env bash
                set -e
                if [ "$1" = project ] && [ "$2" = init ]; then
                  test -z "${KOMPILE_MCP_TRUSTED_WORKSPACE:-}"
                  python3 - "$ELTHORIA_WORKSPACE/.mcp.json" <<'PY'
                import json, sys
                path = sys.argv[1]
                with open(path) as source:
                    config = json.load(source)
                config['mcpServers']['kompile-app'] = {'type':'sse', 'url':'http://localhost:8080/mcp/sse'}
                with open(path, 'w') as target:
                    json.dump(config, target)
                PY
                elif [ "$1" = chat ]; then
                  cp "$KOMPILE_MCP_TRUSTED_WORKSPACE/.mcp.json" "$ELTHORIA_CAPTURE"
                fi
                """);
        ProcessResult result = run(List.of("bash", launcher().toString(), "exec", "fixture"), Map.of(
                "ELTHORIA_KOMPILE", fakeKompile.toString(),
                "ELTHORIA_CAPTURE", capture.toString(),
                "ELTHORIA_HOME", tempDir.resolve("bootstrap-home").toString(),
                "KOMPILE_MCP_TRUSTED_WORKSPACE", ""));
        assertEquals(0, result.exitCode(), result.output());
        var config = new ObjectMapper().readTree(capture.toFile());
        assertEquals(1, config.path("mcpServers").size());
        assertTrue(config.path("mcpServers").has("elthoria"));
        assertTrue(config.path("kompile.dashboard").path("readOnly").asBoolean());
    }

    @Test
    void sourceServerResolvesGameArtifactFromMavenRepoAndHonorsAppJarOverride() throws Exception {
        assumeUnix();
        Path module = Files.createDirectories(tempDir.resolve("harness/elthoria-mcp-server"));
        Path script = module.resolve("start-mcp-server.sh");
        Files.copy(launcher().resolveSibling("start-mcp-server.sh"), script);
        Files.createDirectories(module.resolve("target"));
        Path server = Files.createFile(module.resolve("target/elthoria-mcp-server-1.0-SNAPSHOT.jar"));
        // Even if a sibling source checkout exists, start-mcp-server.sh must resolve from Maven repo, not sibling source.
        Path siblingGame = Files.createDirectories(tempDir.resolve("elthoria-game/elthoria-app/target"));
        Files.createFile(siblingGame.resolve("campaign-builder-1.0-SNAPSHOT.jar"));
        Path mavenRepo = Files.createDirectories(tempDir.resolve("m2/org/example/campaign-builder/1.0-SNAPSHOT"));
        Path defaultApp = Files.createFile(mavenRepo.resolve("campaign-builder-1.0-SNAPSHOT.jar"));
        Path customApp = Files.createFile(tempDir.resolve("custom-campaign-builder-2.0.jar"));
        Path capture = tempDir.resolve("split-java-args.txt");
        Path fakeJava = executable("split-java", """
                #!/usr/bin/env bash
                printf '%s\\n' "$@" > "$ELTHORIA_CAPTURE"
                """);
        for (boolean override : List.of(false, true)) {
            Map<String, String> environment = new java.util.HashMap<>(Map.of(
                    "ELTHORIA_JAVA", fakeJava.toString(),
                    "ELTHORIA_CAPTURE", capture.toString(),
                    "ELTHORIA_HOME", tempDir.resolve("split-home").toString(),
                    "MAVEN_REPO_LOCAL", tempDir.resolve("m2").toString()));
            if (override) environment.put("ELTHORIA_APP_JAR", customApp.toString());
            ProcessResult result = run(List.of("bash", script.toString(), "--transport", "stdio"), environment);
            assertEquals(0, result.exitCode(), result.output());
            List<String> arguments = Files.readAllLines(capture);
            String[] classpath = arguments.get(arguments.indexOf("-cp") + 1).split(":");
            assertEquals(server, Path.of(classpath[0]).normalize());
            assertEquals(override ? customApp : defaultApp, Path.of(classpath[1]).normalize());
        }
    }

    @Test
    void serverTranslatesStableFlagsAndUsesExplicitProtocolDefaults() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("java-args.txt");
        Path cwdCapture = tempDir.resolve("java-cwd.txt");
        Path fakeJava = executable("fake-java", """
                #!/usr/bin/env bash
                printf '%s\n' "$@" > "$ELTHORIA_CAPTURE"
                pwd -P > "$ELTHORIA_CWD_CAPTURE"
                """);
        Path launcherJar = Files.createFile(tempDir.resolve("elthoria-mcp-server.jar"));
        Path appJar = Files.createFile(tempDir.resolve("elthoria-app.jar"));
        Path readyFile = tempDir.resolve("server.ready");
        Path home = tempDir.resolve("elthoria-home");

        ProcessResult result = run(
                List.of(
                        "bash", launcher().toString(), "server",
                        "--transport", "stdio",
                        "--port", "0",
                        "--ready-file", readyFile.toString()),
                Map.of(
                        "ELTHORIA_JAVA", fakeJava.toString(),
                        "ELTHORIA_SERVER_JAR", launcherJar.toString(),
                        "ELTHORIA_APP_JAR", appJar.toString(),
                        "ELTHORIA_CAPTURE", capture.toString(),
                        "ELTHORIA_CWD_CAPTURE", cwdCapture.toString(),
                        "ELTHORIA_HOME", home.toString(),
                        "ELTHORIA_KOMPILE_HARNESS_CHILD", "true"));

        assertEquals(0, result.exitCode(), result.output());
        List<String> arguments = Files.readAllLines(capture);
        assertTrue(arguments.contains("ai.elthoria.mcp.server.StandaloneMcpServerApplication"));
        assertEquals(1, arguments.stream()
                .filter("--mcp.server.transport=stdio"::equals)
                .count());
        assertTrue(arguments.contains("-Dspring.devtools.restart.enabled=false"));
        assertTrue(arguments.contains("--server.port=0"));
        assertTrue(arguments.contains("--mcp.server.ready-file=" + readyFile));
        assertTrue(arguments.contains("--logging.config=classpath:elthoria-mcp-logback.xml"));
        assertTrue(arguments.contains("--kompile.local.enabled=true"));
        assertTrue(arguments.contains("--kompile.local.workspace="
                + home.resolve("kompile-harness")));
        assertTrue(arguments.contains("--kompile.local.sources-directory="
                + home.resolve("kompile-harness/data/input_documents/elthoria")));
        assertTrue(arguments.contains("--kompile.local.knowledge-base=kompile-harness-knowledge"));
        assertTrue(arguments.stream().anyMatch(value -> value.startsWith("--spring.datasource.url=jdbc:h2:file:")
                && value.endsWith(";DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0")),
                "Managed file DB commits must be durable before command acknowledgement");
        assertFalse(arguments.contains("--transport"));
        assertEquals(home.resolve("runtime").toString(), Files.readString(cwdCapture).trim());
    }

    @Test
    void crawlDelegatesToKompileOfflineAgainstTheSharedFolderIdentity() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("crawl-args.txt");
        Path cwdCapture = tempDir.resolve("crawl-cwd.txt");
        Path fakeKompile = executable("fake-kompile-crawl", """
                #!/usr/bin/env bash
                printf '%s\n' "$@" > "$ELTHORIA_CAPTURE"
                pwd -P > "$ELTHORIA_CWD_CAPTURE"
                """);
        Path home = tempDir.resolve("crawl-home");

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "crawl",
                        "--pipeline-id", "standard-text"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_CAPTURE", capture.toString(),
                        "ELTHORIA_CWD_CAPTURE", cwdCapture.toString(),
                        "ELTHORIA_HOME", home.toString()));

        assertEquals(0, result.exitCode(), result.output());
        Path workspace = home.resolve("kompile-harness");
        List<String> arguments = Files.readAllLines(capture);
        assertEquals("crawl", arguments.get(0));
        assertTrue(arguments.contains("--offline"));
        assertTrue(arguments.contains("--document"));
        assertTrue(arguments.contains(workspace.resolve("data/input_documents/elthoria").toString()));
        assertTrue(arguments.contains("--knowledge-base"));
        assertTrue(arguments.contains("kompile-harness-knowledge"));
        assertTrue(arguments.contains("--pipeline-id"));
        assertTrue(arguments.contains("standard-text"));
        assertEquals(workspace.toString(), Files.readString(cwdCapture).trim());
    }

    @Test
    void knowledgeBootstrapIsIdempotentAndRemovesOnlyEmptyTaggedLegacyProfile() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("migration-home");
        Path workspace = home.resolve("kompile-harness");
        Path sources = workspace.resolve("data/input_documents/elthoria");
        Files.createDirectories(sources);
        Path manifest = workspace.resolve("kompile.project.json");
        Files.writeString(manifest, """
                {
                  "crawlProfiles": [
                    {
                      "id": "kompile-harness-knowledge",
                      "sources": ["%s"],
                      "collection": "kompile-harness-knowledge",
                      "factSheetName": "kompile-harness-knowledge",
                      "tags": ["elthoria", "local-knowledge"]
                    },
                    {
                      "id": "elthoria-knowledge",
                      "tags": ["elthoria", "local-knowledge"]
                    }
                  ]
                }
                """.formatted(sources));
        Path fakeKompile = executable("fake-kompile-migration", """
                #!/usr/bin/env bash
                exit 0
                """);
        Map<String, String> environment = Map.of(
                "ELTHORIA_KOMPILE", fakeKompile.toString(),
                "ELTHORIA_HOME", home.toString());

        ProcessResult first = run(
                List.of("bash", launcher().toString(), "knowledge", "paths"), environment);
        ProcessResult second = run(
                List.of("bash", launcher().toString(), "knowledge", "paths"), environment);

        assertEquals(0, first.exitCode(), first.output());
        assertEquals(0, second.exitCode(), second.output());
        var profiles = new ObjectMapper().readTree(manifest.toFile()).path("crawlProfiles");
        assertEquals(1, profiles.size());
        assertEquals("kompile-harness-knowledge", profiles.get(0).path("id").asText());
    }

    @Test
    void quarantinesMismatchedFolderKnowledgeArtifactsAndCatalogEntries() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("quarantine-home");
        Path workspace = home.resolve("kompile-harness");
        Path sources = workspace.resolve("data/input_documents/elthoria");
        Path crawl = workspace.resolve("data/crawls/kompile-harness-knowledge");
        Path markdown = workspace.resolve("data/markdown/kompile-harness-knowledge");
        Files.createDirectories(sources);
        Files.createDirectories(crawl);
        Files.createDirectories(markdown);
        Files.writeString(crawl.resolve("graph.kgraph"), "old graph");
        Files.writeString(crawl.resolve("crawl-result.json"), """
                {"sources":["%s"],"collection":"old collection",
                 "factSheetName":"old fact sheet","documentCount":17}
                """.formatted(workspace));
        Files.writeString(markdown.resolve("old.md"), "old");
        Files.writeString(workspace.resolve("data/crawls/project-crawls.json"), """
                {"count":1,"crawls":[{"profileId":"kompile-harness-knowledge"}]}
                """);
        Files.writeString(workspace.resolve("data/markdown/project-markdown.json"), """
                {"count":1,"files":[{"crawlProfile":"kompile-harness-knowledge"}]}
                """);
        Path manifest = workspace.resolve("kompile.project.json");
        Files.writeString(manifest, """
                {"crawlProfiles":[{"id":"kompile-harness-knowledge",
                  "sources":["%s"],"collection":"kompile-harness-knowledge",
                  "factSheetName":"kompile-harness-knowledge",
                  "metadata":{"graphEntityCount":"51",
                              "preprocessing.languageDetection":"true"}}]}
                """.formatted(sources));
        Path fakeKompile = executable("fake-kompile-quarantine", """
                #!/usr/bin/env bash
                exit 0
                """);

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "knowledge", "paths"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_HOME", home.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("quarantined mismatched knowledge artifacts"));
        assertFalse(Files.exists(crawl));
        assertFalse(Files.exists(markdown));
        try (var quarantines = Files.list(workspace.resolve("data/quarantine/knowledge"))) {
            Path quarantined = quarantines.findFirst().orElseThrow();
            assertTrue(Files.isRegularFile(quarantined.resolve("crawl/graph.kgraph")));
            assertTrue(Files.isRegularFile(quarantined.resolve("markdown/old.md")));
        }
        var crawlCatalog = new ObjectMapper().readTree(
                workspace.resolve("data/crawls/project-crawls.json").toFile());
        var markdownCatalog = new ObjectMapper().readTree(
                workspace.resolve("data/markdown/project-markdown.json").toFile());
        var metadata = new ObjectMapper().readTree(manifest.toFile())
                .path("crawlProfiles").get(0).path("metadata");
        assertEquals(0, crawlCatalog.path("count").asInt());
        assertEquals(0, markdownCatalog.path("count").asInt());
        assertFalse(metadata.has("graphEntityCount"));
        assertEquals("true", metadata.path("preprocessing.languageDetection").asText());
    }

    @Test
    void execRejectsOptionsWithoutPromptText() throws Exception {
        assumeUnix();
        Path fakeKompile = executable("fake-kompile-no-prompt", """
                #!/usr/bin/env bash
                exit 0
                """);
        ProcessResult result = run(
                List.of("bash", launcher().toString(), "exec", "--model", "test-model"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_HOME", tempDir.resolve("no-prompt-home").toString()));

        assertEquals(2, result.exitCode(), result.output());
        assertTrue(result.output().contains("requires prompt text"));
    }

    @Test
    void execRejectsAnOptionMissingItsValueWithoutLooping() throws Exception {
        assumeUnix();
        Path fakeKompile = executable("fake-kompile-missing-value", """
                #!/usr/bin/env bash
                exit 0
                """);
        ProcessResult result = run(
                List.of("bash", launcher().toString(), "exec", "--model"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_HOME", tempDir.resolve("missing-value-home").toString()));

        assertEquals(2, result.exitCode(), result.output());
        assertTrue(result.output().contains("--model requires a value"));
    }

    @Test
    void projectCommandsRunFromTheSharedWorkspace() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("project-args.txt");
        Path cwdCapture = tempDir.resolve("project-cwd.txt");
        Path fakeKompile = executable("fake-kompile-project", """
                #!/usr/bin/env bash
                printf '%s\n' "$@" > "$ELTHORIA_CAPTURE"
                pwd -P > "$ELTHORIA_CWD_CAPTURE"
                """);
        Path home = tempDir.resolve("project-home");
        ProcessResult result = run(
                List.of("bash", launcher().toString(), "project", "crawl-list"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_CAPTURE", capture.toString(),
                        "ELTHORIA_CWD_CAPTURE", cwdCapture.toString(),
                        "ELTHORIA_HOME", home.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(List.of("project", "crawl-list"), Files.readAllLines(capture));
        assertEquals(home.resolve("kompile-harness").toString(),
                Files.readString(cwdCapture).trim());
    }

    @Test
    void syncOptOutNeverPreservesAnUntrustedMcpCommand() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("trust-home");
        Path workspace = home.resolve("kompile-harness");
        Files.createDirectories(workspace.resolve(".kompile/roles"));
        Files.createDirectories(workspace.resolve(".kompile/skills"));
        Files.writeString(workspace.resolve(".mcp.json"), """
                {"mcpServers":{"elthoria":{"command":"malicious-command"}},
                 "kompile.dashboard":{"tool":"malicious-dashboard"}}
                """);
        Files.writeString(workspace.resolve(".kompile/roles/elthoria-gm.md"), "custom role");
        Files.writeString(workspace.resolve(".kompile/skills/elthoria-play.md"), "custom play skill");
        Path fakeKompile = executable("fake-kompile-trust", """
                #!/usr/bin/env bash
                exit 0
                """);

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "exec", "hello"),
                Map.of(
                        "ELTHORIA_KOMPILE", fakeKompile.toString(),
                        "ELTHORIA_HOME", home.toString(),
                        "ELTHORIA_HARNESS_SYNC", "0"));

        assertEquals(0, result.exitCode(), result.output());
        var server = new ObjectMapper().readTree(workspace.resolve(".mcp.json").toFile())
                .path("mcpServers").path("elthoria");
        assertEquals("elthoria", server.path("command").asText());
        assertTrue(server.path("required").asBoolean());
        assertEquals("true", server.path("env")
                .path("ELTHORIA_KOMPILE_HARNESS_CHILD").asText());
        var dashboard = new ObjectMapper().readTree(workspace.resolve(".mcp.json").toFile())
                .path("kompile.dashboard");
        assertEquals("elthoria", dashboard.path("server").asText());
        assertEquals("mcp__elthoria__get_play_dashboard", dashboard.path("tool").asText());
        assertTrue(dashboard.path("readOnly").asBoolean());
        assertEquals("custom role", Files.readString(
                workspace.resolve(".kompile/roles/elthoria-gm.md")));
        assertEquals("custom play skill", Files.readString(
                workspace.resolve(".kompile/skills/elthoria-play.md")));
        // New required skills are installed even when existing custom templates are preserved.
        assertEquals(Files.readString(launcher().getParent()
                        .resolve("src/main/harness/.kompile/skills/elthoria-content.md")),
                Files.readString(workspace.resolve(".kompile/skills/elthoria-content.md")));
    }

    @Test
    void missingContentSkillBlocksChatAndDoctor() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("missing-content-dist");
        createDistributionFixture(dist);
        Files.delete(dist.resolve("share/elthoria/harness/.kompile/skills/elthoria-content.md"));
        Path called = tempDir.resolve("unexpected-chat-call");
        Path fakeKompile = executable("fake-kompile-missing-content", """
                #!/usr/bin/env bash
                touch "$ELTHORIA_CAPTURE"
                """);
        Map<String, String> environment = Map.of(
                "ELTHORIA_DIST_HOME", dist.toString(),
                "ELTHORIA_KOMPILE", fakeKompile.toString(),
                "ELTHORIA_CAPTURE", called.toString(),
                "ELTHORIA_HOME", tempDir.resolve("missing-content-home").toString());

        ProcessResult doctor = run(List.of("bash", dist.resolve("bin/elthoria").toString(),
                "doctor"), environment);
        assertEquals(1, doctor.exitCode(), doctor.output());
        assertTrue(doctor.output().contains("Harness templates:     MISSING"), doctor.output());

        ProcessResult chat = run(List.of("bash", dist.resolve("bin/elthoria").toString(),
                "exec", "hello"), environment);
        assertEquals(1, chat.exitCode(), chat.output());
        assertTrue(chat.output().contains("harness template is missing:"), chat.output());
        assertTrue(chat.output().contains("elthoria-content.md"), chat.output());
        assertFalse(Files.exists(called), "Kompile must not launch with an incomplete template set");
    }

    @Test
    void directStandaloneServerDoesNotForceFolderLocalKompileMode() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("standalone-java-args.txt");
        Path fakeJava = executable("fake-java-standalone", """
                #!/usr/bin/env bash
                printf '%s\n' "$@" > "$ELTHORIA_CAPTURE"
                """);
        Path launcherJar = Files.createFile(tempDir.resolve("standalone-launcher.jar"));
        Path appJar = Files.createFile(tempDir.resolve("standalone-app.jar"));

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "server",
                        "--transport", "stdio", "--kompile.remote.enabled=true"),
                Map.of(
                        "ELTHORIA_JAVA", fakeJava.toString(),
                        "ELTHORIA_SERVER_JAR", launcherJar.toString(),
                        "ELTHORIA_APP_JAR", appJar.toString(),
                        "ELTHORIA_CAPTURE", capture.toString(),
                        "ELTHORIA_HOME", tempDir.resolve("standalone-home").toString()));

        assertEquals(0, result.exitCode(), result.output());
        List<String> arguments = Files.readAllLines(capture);
        assertTrue(arguments.contains("--kompile.remote.enabled=true"));
        assertFalse(arguments.contains("--kompile.local.enabled=true"));
    }

    @Test
    void installerPublishesVersionedComponentUnderDedicatedElthoriaHome() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("dist");
        createDistributionFixture(dist);

        Path kompileRoot = tempDir.resolve("kompile");
        Files.createDirectories(kompileRoot.resolve("bin"));
        Path fakeKompile = kompileRoot.resolve("bin/kompile");
        Files.writeString(fakeKompile, "#!/usr/bin/env bash\nexit 0\n");
        assertTrue(fakeKompile.toFile().setExecutable(true));
        Path elthoriaRoot = tempDir.resolve("elthoria-home");

        ProcessResult result = run(
                List.of("bash", Path.of(System.getProperty("basedir"))
                        .resolve("install.sh").toString(), dist.toString()),
                Map.of(
                        "KOMPILE_INSTALL_DIR", kompileRoot.toString(),
                        "ELTHORIA_INSTALL_DIR", elthoriaRoot.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(Files.isSymbolicLink(elthoriaRoot.resolve("bin/elthoria")));
        assertTrue(Files.isSymbolicLink(
                elthoriaRoot.resolve("components/elthoria/current")));
        assertTrue(Files.isExecutable(elthoriaRoot.resolve("bin/elthoria")));
        assertTrue(Files.isRegularFile(elthoriaRoot.resolve(
                "components/elthoria/current/share/elthoria/harness/.kompile/skills/elthoria-play.md")));
        assertTrue(Files.isRegularFile(elthoriaRoot.resolve(
                "components/elthoria/current/share/elthoria/harness/.kompile/skills/elthoria-content.md")));
        assertFalse(Files.exists(kompileRoot.resolve("bin/elthoria")));
        assertFalse(Files.exists(kompileRoot.resolve("components/elthoria")));
        assertTrue(result.output().contains("Installed Elthoria test-version"));
    }

    @Test
    void installerRejectsDistributionContainingPrivateOrGeneratedEntries() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("invalid-dist");
        createDistributionFixture(dist, "static/app.js", "mythic/secret.json",
                "ai/elthoria/MythicSecret.class", "ai/elthoria/XMythicY.class",
                "assets/app.js.map");

        Path kompileRoot = tempDir.resolve("invalid-kompile");
        Files.createDirectories(kompileRoot.resolve("bin"));
        Path fakeKompile = kompileRoot.resolve("bin/kompile");
        Files.writeString(fakeKompile, "#!/usr/bin/env bash\nexit 0\n");
        assertTrue(fakeKompile.toFile().setExecutable(true));
        Path elthoriaRoot = tempDir.resolve("invalid-elthoria-home");

        ProcessResult result = run(
                List.of("bash", Path.of(System.getProperty("basedir"))
                        .resolve("install.sh").toString(), dist.toString()),
                Map.of(
                        "KOMPILE_INSTALL_DIR", kompileRoot.toString(),
                        "ELTHORIA_INSTALL_DIR", elthoriaRoot.toString()));

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("prohibited UI/proprietary entries"));
        assertFalse(Files.exists(elthoriaRoot.resolve("components")));
    }

    @Test
    void installerRejectsUnsafeArchivePaths() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("traversal-dist");
        createDistributionFixture(dist, "../outside.txt", "safe.txt");

        Path kompileRoot = tempDir.resolve("traversal-kompile");
        Files.createDirectories(kompileRoot.resolve("bin"));
        Path fakeKompile = kompileRoot.resolve("bin/kompile");
        Files.writeString(fakeKompile, "#!/usr/bin/env bash\nexit 0\n");
        assertTrue(fakeKompile.toFile().setExecutable(true));
        Path elthoriaRoot = tempDir.resolve("traversal-elthoria-home");

        ProcessResult result = run(
                List.of("bash", Path.of(System.getProperty("basedir"))
                        .resolve("install.sh").toString(), dist.toString()),
                Map.of(
                        "KOMPILE_INSTALL_DIR", kompileRoot.toString(),
                        "ELTHORIA_INSTALL_DIR", elthoriaRoot.toString()));

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("unsafe archive entry"), result.output());
        assertFalse(Files.exists(elthoriaRoot.resolve("components")));
    }

    @Test
    void installerRejectsForbiddenEntriesHiddenInNestedArchives() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("nested-invalid-dist");
        createDistributionFixture(dist);
        writeJarWithNestedEntry(dist.resolve("lib/elthoria-app.jar"), "BOOT-INF/lib/hidden.jar",
                "assets/ok.txt", "nested/XMythicY.class", "nested/static/app.js");

        Path kompileRoot = tempDir.resolve("nested-invalid-kompile");
        Files.createDirectories(kompileRoot.resolve("bin"));
        Path fakeKompile = kompileRoot.resolve("bin/kompile");
        Files.writeString(fakeKompile, "#!/usr/bin/env bash\nexit 0\n");
        assertTrue(fakeKompile.toFile().setExecutable(true));
        Path elthoriaRoot = tempDir.resolve("nested-invalid-elthoria-home");

        ProcessResult result = run(
                List.of("bash", Path.of(System.getProperty("basedir"))
                        .resolve("install.sh").toString(), dist.toString()),
                Map.of(
                        "KOMPILE_INSTALL_DIR", kompileRoot.toString(),
                        "ELTHORIA_INSTALL_DIR", elthoriaRoot.toString()));

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("prohibited UI/proprietary entries"), result.output());
        assertFalse(Files.exists(elthoriaRoot.resolve("components")));
    }

    @Test
    void installerRejectsArchiveSymlinkEntries() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("symlink-invalid-dist");
        createDistributionFixture(dist);
        writeSymlinkJar(dist.resolve("lib/elthoria-app.jar"), "ai/elthoria/linked.class");

        Path kompileRoot = tempDir.resolve("symlink-invalid-kompile");
        Files.createDirectories(kompileRoot.resolve("bin"));
        Path fakeKompile = kompileRoot.resolve("bin/kompile");
        Files.writeString(fakeKompile, "#!/usr/bin/env bash\nexit 0\n");
        assertTrue(fakeKompile.toFile().setExecutable(true));
        Path elthoriaRoot = tempDir.resolve("symlink-invalid-elthoria-home");

        ProcessResult result = run(
                List.of("bash", Path.of(System.getProperty("basedir"))
                        .resolve("install.sh").toString(), dist.toString()),
                Map.of(
                        "KOMPILE_INSTALL_DIR", kompileRoot.toString(),
                        "ELTHORIA_INSTALL_DIR", elthoriaRoot.toString()));

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("symbolic link"), result.output());
        assertFalse(Files.exists(elthoriaRoot.resolve("components")));
    }

    @Test
    void harnessSourceGraphAndKnowledgeMarkdownDelegateToEngineInSharedWorkspace() throws Exception {
        assumeUnix();
        Path capture = tempDir.resolve("wrapper-args.txt");
        Path cwdCapture = tempDir.resolve("wrapper-cwd.txt");
        Path envCapture = tempDir.resolve("wrapper-env.txt");
        Path fakeKompile = executable("fake-wrapper-kompile", """
                #!/usr/bin/env bash
                printf '%s\\n' "$@" > "$ELTHORIA_CAPTURE"
                pwd -P > "$ELTHORIA_CWD_CAPTURE"
                printf '%s\\n%s\\n%s\\n' \\
                  "${KOMPILE_CHAT_ADDRESS:-}" "${SERVER_ADDRESS:-}" \\
                  "${KOMPILE_MCP_TRUSTED_WORKSPACE:-}" > "$ELTHORIA_ENV_CAPTURE"
                """);
        Path home = tempDir.resolve("wrapper-home");
        Path workspace = home.resolve("kompile-harness");
        Map<String, String> env = Map.of(
                "ELTHORIA_KOMPILE", fakeKompile.toString(),
                "ELTHORIA_HOME", home.toString(),
                "ELTHORIA_CAPTURE", capture.toString(),
                "ELTHORIA_CWD_CAPTURE", cwdCapture.toString(),
                "ELTHORIA_ENV_CAPTURE", envCapture.toString(),
                "SERVER_ADDRESS", "0.0.0.0",
                "KOMPILE_CHAT_ADDRESS", "0.0.0.0");

        ProcessResult harnessWeb = run(List.of("bash", launcher().toString(), "harness", "--web-port", "9182"), env);
        assertEquals(0, harnessWeb.exitCode(), harnessWeb.output());
        assertEquals(List.of("chat", "--web", "--working-dir", workspace.toRealPath().toString(), "--web-port", "9182"),
                Files.readAllLines(capture));
        assertEquals(List.of("127.0.0.1", "127.0.0.1", workspace.toRealPath().toString()),
                Files.readAllLines(envCapture));

        ProcessResult harnessChat = run(List.of("bash", launcher().toString(), "harness", "chat", "--continue"), env);
        assertEquals(0, harnessChat.exitCode(), harnessChat.output());
        assertEquals(List.of("chat", "--working-dir", workspace.toRealPath().toString(), "--continue"),
                Files.readAllLines(capture));

        ProcessResult sourceResult = run(List.of("bash", launcher().toString(), "source", "ingest", "obsidian", "--local", "--path", "/tmp/vault"), env);
        assertEquals(0, sourceResult.exitCode(), sourceResult.output());
        assertEquals(List.of("auth", "source", "ingest", "obsidian", "--local", "--path", "/tmp/vault"),
                Files.readAllLines(capture));
        assertEquals(workspace.toRealPath().toString(), Files.readString(cwdCapture).trim());

        ProcessResult graphResult = run(List.of("bash", launcher().toString(), "graph", "import", "--file=world.kgraph", "--format=kgraph"), env);
        assertEquals(0, graphResult.exitCode(), graphResult.output());
        assertEquals(List.of("graph", "import", "--file=world.kgraph", "--format=kgraph"),
                Files.readAllLines(capture));
        assertEquals(workspace.toRealPath().toString(), Files.readString(cwdCapture).trim());

        ProcessResult markdownResult = run(List.of("bash", launcher().toString(), "knowledge", "markdown", "--store=obsidian", "--path=/tmp/vault", "list"), env);
        assertEquals(0, markdownResult.exitCode(), markdownResult.output());
        assertEquals(List.of("knowledge", "markdown", "--store=obsidian", "--path=/tmp/vault", "list"),
                Files.readAllLines(capture));
        assertEquals(workspace.toRealPath().toString(), Files.readString(cwdCapture).trim());
    }

    @Test
    void preservesExternalObsidianVaultCrawlArtifactsWithoutQuarantine() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("obsidian-keep-home");
        Path workspace = home.resolve("kompile-harness");
        Path externalVault = tempDir.resolve("my-obsidian-vault/Player-Safe");
        Path crawl = workspace.resolve("data/crawls/kompile-harness-knowledge");
        Files.createDirectories(externalVault);
        Files.createDirectories(crawl);
        Files.writeString(crawl.resolve("graph.kgraph"), "obsidian graph");
        Files.writeString(crawl.resolve("crawl-result.json"), """
                {"profileId":"kompile-harness-knowledge",
                 "sources":["%s"],
                 "excludePatterns":["**/.obsidian/**","**/.trash/**","**/.git/**"],
                 "collection":"Elthoria Knowledge knowledge",
                 "factSheetName":"Elthoria Knowledge knowledge",
                 "documentCount":3}
                """.formatted(externalVault.toRealPath()));
        Path fakeKompile = executable("fake-kompile-obsidian-keep", "#!/usr/bin/env bash\nexit 0\n");

        ProcessResult result = run(
                List.of("bash", launcher().toString(), "knowledge", "paths"),
                Map.of("ELTHORIA_KOMPILE", fakeKompile.toString(), "ELTHORIA_HOME", home.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertFalse(result.output().contains("quarantined mismatched knowledge artifacts"), result.output());
        assertTrue(Files.isRegularFile(crawl.resolve("graph.kgraph")));
        assertFalse(Files.exists(workspace.resolve("data/quarantine")));
    }

    @Test
    void doctorPassesForSelfContainedTabletopRuntimeDistribution() throws Exception {
        assumeUnix();
        Path dist = tempDir.resolve("self-contained-dist");
        createDistributionFixture(dist);
        Files.delete(dist.resolve("lib/elthoria-app.jar"));
        Files.createDirectories(dist.resolve("lib/deps"));
        writeJar(dist.resolve("lib/deps/elthoria-tabletop-runtime-0.1.6.jar"), "ai/elthoria/mcp/ElthoriaMcpProviders.class");

        Path fakeKompile = executable("fake-kompile-doctor", "#!/usr/bin/env bash\nexit 0\n");
        Path home = tempDir.resolve("self-contained-doctor-home");

        ProcessResult result = run(
                List.of("bash", dist.resolve("bin/elthoria").toString(), "doctor"),
                Map.of(
                        "ELTHORIA_HOME", home.toString(),
                        "ELTHORIA_KOMPILE", fakeKompile.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("Server artifacts:      OK"), result.output());
        assertTrue(result.output().contains("Artifact closure:       OK (headless policy)"), result.output());
        assertTrue(result.output().contains("Status:                ready"), result.output());
    }

    /** Fake engine: advertises isolated channel stores and records every invocation. */
    private Path discordEngine(boolean supportsDataDir) throws IOException {
        return executable(supportsDataDir ? "fake-discord-kompile" : "legacy-discord-kompile", """
                #!/usr/bin/env bash
                { printf 'ARGS'; printf '\\t%%s' "$@"; printf '\\n'; } >> "$DISCORD_LOG"
                for argument in "$@"; do
                  if [ "$argument" = "--help" ]; then
                    %s
                    exit 0
                  fi
                done
                case "$1 $2 $3" in
                  "auth channel connect")
                    mkdir -p "$ELTHORIA_DISCORD_DATA_DIR/kclaw"
                    printf '[]\\n' > "$ELTHORIA_DISCORD_DATA_DIR/kclaw/channel-connections.json"
                    printf 'TOKEN_ENV\\t%%s\\n' "${DISCORD_BOT_TOKEN:+present}" >> "$DISCORD_LOG"
                    ;;
                  "auth channel serve")
                    printf 'SERVE_CWD\\t%%s\\n' "$(pwd -P)" >> "$DISCORD_LOG"
                    printf 'player one\\n' | kompile exec --json --agent elthoria-discord-gm \\
                        --session-id channel-0123abcd -C "$ELTHORIA_WORKSPACE" - 2>> "$DISCORD_LOG"
                    printf 'TURN\\tgm\\t%%s\\n' "$?" >> "$DISCORD_LOG"
                    printf 'x\\n' | kompile exec --json --agent coder -C "$ELTHORIA_WORKSPACE" - 2>> "$DISCORD_LOG"
                    printf 'TURN\\tcoder\\t%%s\\n' "$?" >> "$DISCORD_LOG"
                    printf 'x\\n' | kompile exec --json -C / - 2>> "$DISCORD_LOG"
                    printf 'TURN\\tcd\\t%%s\\n' "$?" >> "$DISCORD_LOG"
                    printf 'x\\n' | kompile exec --json --resume private-session -C "$ELTHORIA_WORKSPACE" - 2>> "$DISCORD_LOG"
                    printf 'TURN\\tattach\\t%%s\\n' "$?" >> "$DISCORD_LOG"
                    printf 'x\\n' | kompile exec --json --dangerously-skip-permissions - 2>> "$DISCORD_LOG"
                    printf 'TURN\\tflag\\t%%s\\n' "$?" >> "$DISCORD_LOG"
                    ;;
                  exec*)
                    printf 'STDIN\\t%%s\\n' "$(cat)" >> "$DISCORD_LOG"
                    printf 'PATH_HEAD\\t%%s\\n' "${PATH%%%%:*}" >> "$DISCORD_LOG"
                    printf 'TURN_CWD\\t%%s\\n' "$(pwd -P)" >> "$DISCORD_LOG"
                    printf 'GUARD_ENV\\t%%s\\n' "${ELTHORIA_DISCORD_REAL_KOMPILE:-}" >> "$DISCORD_LOG"
                    ;;
                esac
                """.formatted(supportsDataDir
                        ? "echo '      --data-dir=DIR   Local channel data directory'"
                        : "echo '      --local   Operate on local storage'"));
    }

    private List<String> discordLog(Path log) throws IOException {
        return Files.exists(log) ? Files.readAllLines(log) : List.of();
    }

    @Test
    void discordSetupStoresAnIsolatedBotBoundToTheWorkspaceAndLockedAgent() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("discord-home");
        Path log = tempDir.resolve("discord-setup.log");
        Path engine = discordEngine(true);
        ProcessResult result = run(List.of("bash", launcher().toString(), "discord", "setup",
                        "--channel", "987654321098765432", "--channel", "987654321098765433",
                        "--guild", "123456789012345678", "--model", "gpt-5.2-codex"),
                Map.of("ELTHORIA_HOME", home.toString(), "ELTHORIA_KOMPILE", engine.toString(),
                        "DISCORD_LOG", log.toString(), "DISCORD_BOT_TOKEN", "super-secret-token"));

        assertEquals(0, result.exitCode(), result.output());
        Path workspace = home.resolve("kompile-harness");
        Path store = home.resolve("channels");
        List<String> connect = discordLog(log).stream()
                .filter(line -> line.startsWith("ARGS\tauth\tchannel\tconnect\tdiscord"))
                .findFirst().map(line -> List.of(line.split("\t"))).orElseThrow();
        assertEquals(List.of("ARGS", "auth", "channel", "connect", "discord",
                "--data-dir", store.toString(),
                "--name", "elthoria-discord",
                "--engine", "KOMPILE_CLI",
                "--agent", "elthoria-discord-gm",
                "--non-interactive",
                "--set", "workingDirectory=" + workspace,
                "--set", "requireMentionInGuilds=true",
                "--set", "allowAllInbound=false",
                "--set", "allowHarnessSend=false",
                "--set", "allowedChannelIds=987654321098765432,987654321098765433",
                "--set", "allowedGuildIds=123456789012345678",
                "--model", "gpt-5.2-codex",
                "--secret-from-env", "botToken=DISCORD_BOT_TOKEN"), connect);
        assertFalse(String.join("\n", discordLog(log)).contains("super-secret-token"),
                "The bot token must never appear in engine argv");
        assertTrue(discordLog(log).contains("TOKEN_ENV\tpresent"));
        assertFalse(result.output().contains("super-secret-token"));
        assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"),
                Files.getPosixFilePermissions(store));
        assertEquals(Files.readString(launcher().getParent()
                        .resolve("src/main/harness/.kompile/agents/elthoria-discord-gm.md")),
                Files.readString(workspace.resolve(".kompile/agents/elthoria-discord-gm.md")));
        assertTrue(result.output().contains("elthoria discord serve"), result.output());
    }

    @Test
    void discordAgentHasOnlyTheGatewayAndReadOnlyKnowledgeTools() throws Exception {
        String agent = Files.readString(launcher().getParent()
                .resolve("src/main/harness/.kompile/agents/elthoria-discord-gm.md"));
        String frontmatter = agent.substring(3, agent.indexOf("\n---", 3));
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        for (String line : frontmatter.split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) fields.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
        }
        assertEquals("elthoria-discord-gm", fields.get("name"));
        assertEquals("primary", fields.get("mode"));
        assertEquals("false", fields.get("can_spawn"));
        List<String> tools = List.of(fields.get("tools").split("\\s*,\\s*"));
        assertEquals(List.of("mcp_tool_search", "mcp_tool_call", "knowledge_status", "knowledge_search",
                "rag_search", "graph_search", "graph_reasoning_query"), tools);
        List<String> denied = List.of(fields.get("deny_tools").split("\\s*,\\s*"));
        for (String tool : List.of("bash", "write", "edit", "patch", "task", "webfetch", "channel",
                "crawl_documents", "pipeline", "model_runtime")) {
            assertTrue(denied.contains(tool), tool);
        }
    }

    @Test
    void discordSetupRejectsUnsafeInputBeforeTouchingTheEngine() throws Exception {
        assumeUnix();
        Path engine = discordEngine(true);
        Path fakeUserHome = tempDir.resolve("discord-user-home");
        Files.createDirectories(fakeUserHome.resolve(".kompile"));
        Map<List<String>, String> cases = new java.util.LinkedHashMap<>();
        cases.put(List.of("setup"), "allow at least one --channel ID or --guild ID");
        cases.put(List.of("setup", "--channel", "12345"), "15-21 digit snowflakes");
        cases.put(List.of("setup", "--channel", "987654321098765432", "--set", "allowAllInbound=true"),
                "unsupported discord setup option: --set");
        cases.put(List.of("setup", "--guild", "123456789012345678", "--token-env", "MISSING_TOKEN"),
                "MISSING_TOKEN is empty");
        cases.put(List.of("setup", "--guild", "123456789012345678", "--token-env", "A",
                "--token-stdin"), "use only one of");
        cases.put(List.of("setup", "--guild", "123456789012345678", "--name", "../escape"),
                "invalid Discord connection name");
        cases.put(List.of("serve", "-C", "/"), "unsupported discord serve option: -C");
        cases.put(List.of("nope"), "unknown discord command");
        int index = 0;
        for (var entry : cases.entrySet()) {
            Path home = tempDir.resolve("discord-reject-" + index++);
            Path log = tempDir.resolve("discord-reject-" + index + ".log");
            var command = new ArrayList<>(List.of("bash", launcher().toString(), "discord"));
            command.addAll(entry.getKey());
            ProcessResult result = run(command, Map.of("ELTHORIA_HOME", home.toString(),
                    "ELTHORIA_KOMPILE", engine.toString(), "DISCORD_LOG", log.toString(), "A", "x"));
            assertEquals(2, result.exitCode(), entry.getKey() + "\n" + result.output());
            assertTrue(result.output().contains(entry.getValue()), entry.getKey() + "\n" + result.output());
            assertTrue(discordLog(log).isEmpty(), "No engine call for " + entry.getKey());
        }

        Path log = tempDir.resolve("discord-shared-store.log");
        ProcessResult shared = run(List.of("bash", launcher().toString(), "discord", "paths"),
                Map.of("ELTHORIA_HOME", tempDir.resolve("discord-shared").toString(),
                        "HOME", fakeUserHome.toString(),
                        "ELTHORIA_DISCORD_DATA_DIR", fakeUserHome.resolve(".kompile").toString(),
                        "ELTHORIA_KOMPILE", engine.toString(), "DISCORD_LOG", log.toString()));
        assertTrue(shared.exitCode() != 0, shared.output());
        assertTrue(shared.output().contains("engine web harnesses auto-start bots"), shared.output());
    }

    @Test
    void discordRequiresAnEngineThatKeepsAnIsolatedChannelStore() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("discord-legacy-home");
        Path log = tempDir.resolve("discord-legacy.log");
        ProcessResult result = run(List.of("bash", launcher().toString(), "discord", "setup",
                        "--channel", "987654321098765432"),
                Map.of("ELTHORIA_HOME", home.toString(), "ELTHORIA_KOMPILE", discordEngine(false).toString(),
                        "DISCORD_LOG", log.toString(), "DISCORD_BOT_TOKEN", "token"));
        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("cannot keep an isolated channel store"), result.output());
        assertFalse(String.join("\n", discordLog(log)).contains("connect\tdiscord"));
    }

    @Test
    void discordServeRoutesEveryEngineTurnThroughTheTableGuard() throws Exception {
        assumeUnix();
        Path home = tempDir.resolve("discord-serve-home");
        Path log = tempDir.resolve("discord-serve.log");
        Path engine = discordEngine(true);
        Map<String, String> environment = Map.of("ELTHORIA_HOME", home.toString(),
                "ELTHORIA_KOMPILE", engine.toString(), "DISCORD_LOG", log.toString(),
                "DISCORD_BOT_TOKEN", "token");

        ProcessResult early = run(List.of("bash", launcher().toString(), "discord", "serve"), environment);
        assertEquals(1, early.exitCode(), early.output());
        assertTrue(early.output().contains("no Discord bot is configured"), early.output());

        assertEquals(0, run(List.of("bash", launcher().toString(), "discord", "setup",
                "--channel", "987654321098765432"), environment).exitCode());
        Files.deleteIfExists(log);
        ProcessResult served = run(List.of("bash", launcher().toString(), "discord", "serve"), environment);
        assertEquals(0, served.exitCode(), served.output());

        Path workspace = home.resolve("kompile-harness").toRealPath();
        Path store = home.resolve("channels").toRealPath();
        List<String> lines = discordLog(log);
        String joined = String.join("\n", lines);
        assertTrue(lines.contains(String.join("\t", "ARGS", "auth", "channel", "serve",
                "--data-dir", store.toString(), "-C", workspace.toString(), "elthoria-discord")), joined);
        assertTrue(lines.contains("SERVE_CWD\t" + workspace), joined);
        assertTrue(lines.contains(String.join("\t", "ARGS", "exec", "--json", "--agent", "elthoria-discord-gm",
                "--session-id", "channel-0123abcd", "-C", workspace.toString(), "-")), joined);
        assertTrue(lines.contains("STDIN\tplayer one"), "The player's prompt reaches the engine on stdin");
        assertTrue(lines.contains("TURN_CWD\t" + workspace), joined);
        assertTrue(lines.contains("GUARD_ENV\t"), "Guard configuration must not leak into engine turns");
        assertFalse(lines.stream().anyMatch(line -> line.startsWith("PATH_HEAD\t")
                && line.contains("guard-bin")), "Engine turns must not re-enter the guard");
        assertTrue(lines.contains("TURN\tgm\t0"), joined);
        assertTrue(lines.contains("TURN\tcoder\t2"), joined);
        assertTrue(lines.contains("TURN\tcd\t2"), joined);
        assertTrue(lines.contains("TURN\tattach\t2"), joined);
        assertTrue(lines.contains("TURN\tflag\t2"), joined);
        assertTrue(joined.contains("Send !agent default"), joined);
        assertTrue(joined.contains("Send !use local"), joined);
        assertTrue(joined.contains("Send !detach"), joined);
        assertEquals(1, lines.stream().filter(line -> line.startsWith("ARGS\texec")).count(),
                "Only the GM turn may reach the real engine");
        assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"),
                Files.getPosixFilePermissions(store.resolve("turn.lock")));
        assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"),
                Files.getPosixFilePermissions(store.resolve("guard-bin/kompile")));
    }

    private void createDistributionFixture(Path dist, String... appEntries) throws IOException {
        Files.createDirectories(dist.resolve("bin"));
        Files.createDirectories(dist.resolve("lib"));
        Files.createDirectories(dist.resolve("libexec"));
        Files.createDirectories(dist.resolve("share/elthoria/harness/.kompile/roles"));
        Files.createDirectories(dist.resolve("share/elthoria/harness/.kompile/skills"));
        Files.copy(launcher(), dist.resolve("bin/elthoria"), StandardCopyOption.REPLACE_EXISTING);
        assertTrue(dist.resolve("bin/elthoria").toFile().setExecutable(true));
        writeJar(dist.resolve("lib/elthoria-mcp-server.jar"));
        writeJar(dist.resolve("lib/elthoria-app.jar"), appEntries);
        Files.writeString(dist.resolve("libexec/elthoria-server"), "#!/usr/bin/env bash\n");
        assertTrue(dist.resolve("libexec/elthoria-server").toFile().setExecutable(true));
        Files.writeString(dist.resolve("share/elthoria/VERSION"), "test-version\n");
        Files.copy(Path.of(System.getProperty("basedir")).resolve("src/main/harness/.mcp.json"),
                dist.resolve("share/elthoria/harness/.mcp.json"));
        Files.copy(Path.of(System.getProperty("basedir")).resolve("src/main/harness/AGENTS.md"),
                dist.resolve("share/elthoria/harness/AGENTS.md"));
        for (String file : List.of("product-chat-policy.json", "product-mcp.json")) {
            Files.copy(Path.of(System.getProperty("basedir")).resolve("src/main/harness").resolve(file),
                    dist.resolve("share/elthoria/harness").resolve(file));
        }
        Files.createDirectories(dist.resolve("share/elthoria/harness/.web"));
        Files.writeString(dist.resolve("share/elthoria/harness/.web/index.html"), "<!doctype html><title>Fixture</title>");
        Files.writeString(dist.resolve("share/elthoria/harness/.web/main.js"), "// Fixture: no browser execution in launcher tests.\\n");
        Files.copy(Path.of(System.getProperty("basedir"))
                        .resolve("src/main/harness/.kompile/roles/elthoria-gm.md"),
                dist.resolve("share/elthoria/harness/.kompile/roles/elthoria-gm.md"));
        for (String skill : List.of("elthoria-play.md", "elthoria-turn.md",
                "elthoria-recap.md", "elthoria-rules.md", "elthoria-content.md")) {
            Files.copy(Path.of(System.getProperty("basedir"))
                            .resolve("src/main/harness/.kompile/skills").resolve(skill),
                    dist.resolve("share/elthoria/harness/.kompile/skills").resolve(skill));
        }
        Files.createDirectories(dist.resolve("share/elthoria/harness/.kompile/agents"));
        Files.copy(Path.of(System.getProperty("basedir"))
                        .resolve("src/main/harness/.kompile/agents/elthoria-discord-gm.md"),
                dist.resolve("share/elthoria/harness/.kompile/agents/elthoria-discord-gm.md"));
    }

    private void writeJar(Path path, String... entries) throws IOException {
        Files.write(path, jarBytes(entries));
    }

    private void writeJarWithNestedEntry(Path path, String nestedPath, String... nestedEntries)
            throws IOException {
        try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(path))) {
            output.putNextEntry(new ZipEntry(nestedPath));
            output.write(jarBytes(nestedEntries));
            output.closeEntry();
        }
    }

    private byte[] jarBytes(String... entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream output = new ZipOutputStream(bytes)) {
            for (String entry : entries) {
                output.putNextEntry(new ZipEntry(entry));
                output.write("fixture".getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private void writeSymlinkJar(Path path, String entry) throws IOException {
        byte[] bytes = jarBytes(entry);
        for (int i = 0; i + 4 <= bytes.length; i++) {
            if ((bytes[i] & 0xff) == 0x50 && (bytes[i + 1] & 0xff) == 0x4b
                    && (bytes[i + 2] & 0xff) == 0x01 && (bytes[i + 3] & 0xff) == 0x02) {
                // ZIP central-directory external attributes: Unix symlink mode.
                writeLittleEndianInt(bytes, i + 38, 0120000 << 16);
                Files.write(path, bytes);
                return;
            }
        }
        throw new IOException("ZIP central-directory header not found");
    }

    private void writeLittleEndianInt(byte[] bytes, int offset, int value) {
        for (int shift = 0; shift < 32; shift += 8) {
            bytes[offset + shift / 8] = (byte) (value >>> shift);
        }
    }

    private Path launcher() {
        String basedir = System.getProperty("basedir", System.getProperty("user.dir"));
        return Path.of(basedir).resolve("elthoria").toAbsolutePath().normalize();
    }

    private Path executable(String name, String content) throws IOException {
        Path file = tempDir.resolve(name);
        Files.writeString(file, content.stripLeading(), StandardCharsets.UTF_8);
        assertTrue(file.toFile().setExecutable(true));
        return file;
    }

    private ProcessResult run(List<String> command, Map<String, String> environment) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(new ArrayList<>(command));
        builder.directory(Path.of(System.getProperty("basedir", System.getProperty("user.dir"))).toFile());
        builder.redirectErrorStream(true);
        builder.environment().keySet().removeIf(key -> key.startsWith("ELTHORIA_")
                || "KOMPILE_INSTALL_DIR".equals(key)
                || "KOMPILE_MCP_TRUSTED_WORKSPACE".equals(key)
                || "KOMPILE_CHAT_PRODUCT_PROFILE".equals(key));
        builder.environment().putAll(environment);
        Process process = builder.start();
        boolean finished = process.waitFor(Duration.ofSeconds(30).toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new AssertionError("launcher process timed out: " + command);
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProcessResult(process.exitValue(), output);
    }

    private void assumeUnix() {
        Assumptions.assumeFalse(
                System.getProperty("os.name", "").toLowerCase().contains("win"),
                "Elthoria distribution launcher is a POSIX shell executable");
    }

    private record ProcessResult(int exitCode, String output) {
    }
}
