package ai.elthoria.mcp.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises only the distribution's configuration guard; never launches an app or agent. */
class ElthoriaBoardHarnessContractTest {
    private static final List<String> BOARD_MUTATIONS = List.of(
            "mcp__elthoria__apply_hex_board_command",
            "mcp__elthoria__apply_tactical_board_command");
    private static final List<String> BOARD_READS = List.of(
            "mcp__elthoria__get_hex_board",
            "mcp__elthoria__get_tactical_board",
            "mcp__elthoria__get_play_connection");
    private final ObjectMapper json = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    void templateAndLauncherApproveTheExactSameMutationRefreshSequence() throws Exception {
        List<String> templateHooks = new ArrayList<>();
        refresh(template()).forEach(hook -> templateHooks.add(hook.asText()));

        String guard = launcherGuard();
        Matcher whitelist = Pattern.compile("(?ms)^expected_refresh = \\[\\n(.*?)^\\]").matcher(guard);
        assertTrue(whitelist.find(), "Launcher must retain an explicit expected_refresh whitelist");
        Matcher names = Pattern.compile("\"(mcp__elthoria__[a-z_]+)\"").matcher(whitelist.group(1));
        List<String> approvedHooks = new ArrayList<>();
        while (names.find()) approvedHooks.add(names.group(1));

        assertEquals(approvedHooks, templateHooks,
                "Generated dashboard refresh hooks must exactly match the launcher's trust guard");
        assertEquals(templateHooks.size(), new HashSet<>(templateHooks).size(), "No duplicate hooks");
        assertTrue(templateHooks.size() <= 64, "Installed Kompile accepts at most 64 refresh hooks");
        assertFalse(templateHooks.contains("mcp__elthoria__generate_procedural_layout"),
                "Unselected in-memory drafts do not change the active dashboard");
        assertTrue(templateHooks.containsAll(BOARD_MUTATIONS), "Both board mutation tools must refresh");
        for (String read : BOARD_READS) {
            assertFalse(templateHooks.contains(read), read + " must not trigger another dashboard read");
        }
        JsonNode dashboard = template().path("kompile.dashboard");
        assertEquals("mcp__elthoria__get_play_dashboard", dashboard.path("tool").asText());
        assertTrue(dashboard.path("readOnly").asBoolean());
        assertEquals(json.createObjectNode(), dashboard.path("arguments"));
    }

    @Test
    void realLauncherGuardAcceptsTemplateAndRejectsMissingExtraOrDuplicateHooks() throws Exception {
        Assumptions.assumeFalse(System.getProperty("os.name", "").toLowerCase().contains("win"));
        assertEquals(0, validate(template()).exitCode(), "Canonical template must be trusted");
        for (String mutation : BOARD_MUTATIONS) {
            ObjectNode missing = template();
            ArrayNode hooks = refresh(missing);
            for (int i = hooks.size() - 1; i >= 0; i--) {
                if (mutation.equals(hooks.get(i).asText())) hooks.remove(i);
            }
            assertRejected(missing);
        }
        for (String read : BOARD_READS) {
            ObjectNode extraRead = template();
            refresh(extraRead).add(read);
            assertRejected(extraRead);
        }
        ObjectNode duplicate = template();
        refresh(duplicate).add(BOARD_MUTATIONS.get(0));
        assertRejected(duplicate);
    }

    @Test
    void boardHooksDoNotRelaxTheExistingChildAndReadOnlyTrustBoundary() throws Exception {
        Assumptions.assumeFalse(System.getProperty("os.name", "").toLowerCase().contains("win"));
        ObjectNode command = template();
        ((ObjectNode) command.path("mcpServers").path("elthoria")).put("command", "another-server");
        assertRejected(command);

        ObjectNode child = template();
        ((ObjectNode) child.path("mcpServers").path("elthoria").path("env"))
                .put("ELTHORIA_KOMPILE_HARNESS_CHILD", "false");
        assertRejected(child);

        ObjectNode extraServer = template();
        ((ObjectNode) extraServer.path("mcpServers")).putObject("kompile-app")
                .put("type", "sse").put("url", "http://localhost:8080/mcp/sse");
        assertRejected(extraServer);

        ObjectNode writable = template();
        ((ObjectNode) writable.path("kompile.dashboard")).put("readOnly", false);
        assertRejected(writable);
    }

    private ObjectNode template() throws Exception {
        return (ObjectNode) json.readTree(module().resolve("src/main/harness/.mcp.json").toFile());
    }

    private ArrayNode refresh(ObjectNode config) {
        return (ArrayNode) config.path("kompile.dashboard").path("refreshAfterTools");
    }

    private String launcherGuard() throws Exception {
        String launcher = Files.readString(module().resolve("elthoria"));
        String opener = "    python3 - \"$ELTHORIA_HARNESS_DIR/.mcp.json\" <<'PY'\n";
        int start = launcher.indexOf(opener);
        assertTrue(start >= 0, "Exact generated MCP config must be validated before trust");
        start += opener.length();
        int end = launcher.indexOf("\nPY", start);
        assertTrue(end > start, "Launcher validation block must be complete");
        return launcher.substring(start, end);
    }

    private void assertRejected(ObjectNode config) throws Exception {
        ProcessResult result = validate(config);
        assertTrue(result.exitCode() != 0, "Unexpected config was trusted: " + result.output());
        assertTrue(result.output().contains("refusing to trust unexpected Elthoria MCP/dashboard configuration"),
                result.output());
    }

    private ProcessResult validate(ObjectNode config) throws Exception {
        Path fixture = Files.createTempFile(tempDir, "board-harness-", ".json");
        json.writeValue(fixture.toFile(), config);
        ProcessBuilder builder = new ProcessBuilder("python3", "-", fixture.toString());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        try {
            try (var input = process.getOutputStream()) {
                input.write(launcherGuard().getBytes(StandardCharsets.UTF_8));
            }
            assertTrue(process.waitFor(Duration.ofSeconds(10).toMillis(), TimeUnit.MILLISECONDS),
                    "Launcher guard timed out");
            return new ProcessResult(process.exitValue(),
                    new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private Path module() {
        return Path.of(System.getProperty("basedir", System.getProperty("user.dir")));
    }

    private record ProcessResult(int exitCode, String output) { }
}
