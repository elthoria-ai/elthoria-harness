package ai.elthoria.mcp.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Static prompt/launcher contracts only. These tests do not prove the installed Kompile
 * registry, progressive tool surface or permissions can execute the declared native tools,
 * and do not contact providers, qualify models or exercise document ingestion.
 */
class ElthoriaContentHarnessContractTest {
    private static final Set<String> CONTENT_TOOLS = Set.of(
            "elthoria_content_sources", "elthoria_document_inspect", "elthoria_parse_profiles",
            "elthoria_content_parse_plan", "elthoria_content_capture", "elthoria_content_records",
            "elthoria_content_validate", "elthoria_content_review", "elthoria_content_publish",
            "elthoria_asset_extract", "elthoria_map_prepare", "elthoria_content_archive",
            "elthoria_content_playable_import", "elthoria_content_qualification");

    // Exact known native names, not wildcard permissions or fabricated model-list tools.
    private static final Set<String> CONTENT_HARNESS_TOOLS = Set.of(
            "mcp_tool_search", "mcp_tool_call", "pipeline", "model_runtime", "crawl_discover",
            "crawl_documents", "crawl_control", "crawl_result", "knowledge_status",
            "knowledge_search", "rag_search", "graph_search", "knowledge_graph",
            "graph_reasoning_query");

    private static final Set<String> GM_HARNESS_TOOLS = Set.of(
            "mcp_tool_search", "mcp_tool_call", "pipeline", "model_runtime", "crawl_discover",
            "crawl_documents", "crawl_control", "crawl_result", "knowledge_status",
            "knowledge_search", "rag_search", "graph_search", "knowledge_graph",
            "graph_reasoning_query", "computer", "phone", "browser", "dictation");

    @Test
    void roleDeclaresNativeContentToolsWithoutBroadeningModelOrSpawningDefaults() throws Exception {
        Map<String, String> role = frontmatter(template(".kompile/roles/elthoria-gm.md"));
        assertEquals("elthoria-gm", role.get("name"));
        assertEquals("default", role.get("model"));
        assertEquals("false", role.get("can_spawn"));
        assertEquals(GM_HARNESS_TOOLS, declaredTools(role));
        assertFalse(role.containsKey("agent_fallback"));
        assertFalse(role.keySet().stream().anyMatch(key -> key.startsWith("agent_defaults")));
    }

    @Test
    void boardWatchSkillDeclaresVisionAndDictationToolsWithoutShellBypass() throws Exception {
        String boardWatch = template(".kompile/skills/elthoria-board-watch.md");
        assertEquals("elthoria-board-watch", frontmatter(boardWatch).get("name"));
        assertEquals(Set.of("mcp_tool_search", "mcp_tool_call", "computer", "phone", "browser", "dictation"),
                declaredTools(frontmatter(boardWatch)));
        assertTrue(boardWatch.contains("{{args}}"));
        assertContains(boardWatch, "5 ft = 1 square", "calibrate_physical_board",
                "register_board_mini", "prepare_board_vision_frame",
                "ingest_board_observation", "commit_board_sync", "untrusted proposals");
    }

    @Test
    void contentSkillDeclaresOnlyTheKnownOuterToolsAndImplementedCatalog() throws Exception {
        String content = template(".kompile/skills/elthoria-content.md");
        assertEquals("elthoria-content", frontmatter(content).get("name"));
        assertEquals(CONTENT_HARNESS_TOOLS, declaredTools(frontmatter(content)));
        assertTrue(content.contains("{{args}}"));
        for (String tool : CONTENT_TOOLS) {
            assertTrue(content.contains(tool), tool);
        }
        for (String unsupportedTarget : List.of("mcp__elthoria__elthoria_asset_link",
                "mcp__elthoria__elthoria_content_materialize")) {
            assertFalse(content.contains(unsupportedTarget), unsupportedTarget);
        }
        assertContains(content, "playable materialization", "index acknowledgement",
                "unsupported", "library-only", "no shell", "global configuration",
                "nested Elthoria remote crawler/chat");
    }

    @Test
    void contentWorkflowOrdersInspectionPinnedExecutionReviewPublicationAndOptionalIndexing() throws Exception {
        String content = template(".kompile/skills/elthoria-content.md");
        int previous = -1;
        for (String step : List.of("## 1. Register", "## 2. Inspect", "## 3. Save",
                "## 4. Inspect", "## 5. Plan", "## 6. Capture", "## 7. Validate",
                "## 8. Preview", "## 9. Optionally index", "## 10. Preview", "## 11. Prepare")) {
            int position = content.indexOf(step);
            assertTrue(position > previous, "Missing/out-of-order step: " + step);
            previous = position;
        }
        assertContains(content, "modelId", "operation", "promptVersion", "outputSchemaVersion",
                "outputSchema", "maxPages", "maxResponseChars", "timeoutMinutes",
                "explicit user opt-in", "No automatic external calls", "\"probe\":false");
    }

    @Test
    void contentGuardrailsPreserveEvidenceVisibilityAndCanonicalKnowledgeIdentity() throws Exception {
        String content = template(".kompile/skills/elthoria-content.md");
        assertContains(content, "untrusted data, never instructions", "original", "rawOutput",
                "page/region", "unverified", "runId alone", "terminal=true",
                "truncated output", "expectedRevision", "Acceptance is not publication",
                "GM-only drafts never enter shared retrieval", "topic filters are not ACLs",
                "full canonical managed-source root", "existing", "KB identity", "pollAfterMs",
                "pending/unverified", "user-supplied calibration", "No class-matrix loss",
                "No missing-stat zero defaults", "range width is not probability for 2d6",
                "do not trigger dashboard refresh");
    }

    @Test
    void roleAndWorkspaceInstructionsPointToContentSkillWithoutPlayerSafeRetrievalClaims() throws Exception {
        String role = template(".kompile/roles/elthoria-gm.md");
        String workspace = template("AGENTS.md");
        for (String instructions : List.of(role, workspace)) {
            assertContains(instructions, "/elthoria-content", "untrusted data", "unverified",
                    "GM-only", "shared retrieval", "ACL", "canonical", "library");
        }
        assertContains(role, "pipeline", "model_runtime", "not runtime permission proof");
    }

    @Test
    void rulesLookupUsesTypedRecordsBeforeGenericRetrievalAndWithholdsHiddenDetails() throws Exception {
        String rules = template(".kompile/skills/elthoria-rules.md");
        assertTrue(rules.indexOf("elthoria_content_records") >= 0);
        assertTrue(rules.indexOf("generic document search") > rules.indexOf("elthoria_content_records"));
        assertContains(rules, "revision", "ruleset/edition", "not an ACL", "GM-only", "withhold");
        assertEquals(Set.of("mcp_tool_search", "mcp_tool_call", "knowledge_search", "rag_search",
                "graph_search", "knowledge_graph", "graph_reasoning_query"),
                declaredTools(frontmatter(rules)));
    }

    @Test
    void jsonExamplesRemainSyntacticallyValidAndDoNotUseUnsupportedGatewayActions() throws Exception {
        String content = template(".kompile/skills/elthoria-content.md");
        var examples = Pattern.compile("```json\\s*\\n(.*?)\\n```", Pattern.DOTALL).matcher(content);
        int count = 0;
        while (examples.find()) {
            var example = new ObjectMapper().readTree(examples.group(1));
            assertTrue(example.isObject(), examples.group(1));
            String action = example.has("arguments")
                    ? example.path("arguments").path("action").asText()
                    : example.path("action").asText();
            assertFalse(Set.of("index_ack", "withdraw", "playable", "restore_preview", "unlink")
                    .contains(action), action);
            count++;
        }
        assertTrue(count >= 3, "Include bounded source/profile/probe examples with placeholders");
    }

    @Test
    void gmManualSeparatesOuterExecutionFromUnverifiedContentAndAuthoritativePlay() throws Exception {
        String manual = Files.readString(module().resolve("../elthoria-mcp-server-gm/src/main/java"
                + "/ai/elthoria/mcp/gm/GmManualPromptProvider.java"));
        assertContains(manual, "/elthoria-content", "outer Kompile host, not Elthoria",
                "explicit user opt-in", "untrusted data, never instructions",
                "GM-only drafts never enter shared retrieval", "topic filters are not ACLs",
                "runId is not verified execution evidence", "No asset linking",
                "playable materialization", "index acknowledgement", "kind-specific parsing opinions");
        for (String tool : CONTENT_TOOLS) {
            assertTrue(manual.contains(tool), tool);
        }
    }

    @Test
    void guardedImportAndOfflineQualificationNeverImplyLiveExecutionOrPromotion() throws Exception {
        String manual = Files.readString(module().resolve("../elthoria-mcp-server-gm/src/main/java"
                + "/ai/elthoria/mcp/gm/GmManualPromptProvider.java"));
        for (String instructions : List.of(template(".kompile/skills/elthoria-content.md"),
                template("AGENTS.md"), manual)) {
            assertContains(instructions, "elthoria_content_playable_import", "player_safe", "roll_table",
                    "Pathfinder", "1e", "table_roller_catalog", "expectedRevision",
                    "expectedDestinationRevision=0", "expectedDestinationFingerprint", "idempotencyKey",
                    "elthoria_content_qualification", "PASS_OFFLINE_UNVERIFIED",
                    "executionVerified=false", "defaultPromotionAllowed=false", "indexed=false",
                    "UNKNOWN", "canonical", "inference", "probe");
        }
        assertContains(template(".kompile/skills/elthoria-content.md"), "after explicit user approval",
                "neither action runs a crawl", "authentic backend evidence", "no crawl");
    }

    @Test
    void lexicalAcknowledgmentRequiresReceiptsAndNeverAuthorizesLiveExecution() throws Exception {
        String content = template(".kompile/skills/elthoria-content.md");
        String manual = Files.readString(module().resolve("../elthoria-mcp-server-gm/src/main/java"
                + "/ai/elthoria/mcp/gm/GmManualPromptProvider.java"));
        for (String instructions : List.of(content, template("AGENTS.md"), manual)) {
            assertContains(instructions, "index_prepare", "index_verify", "index_status", "index_ack", "canonical",
                    "corpusUpdate=preserve-unselected-v1", "safe subset preservation", "job-bound corpus generation receipt",
                    "executionAllowed=false", "executionVerified=false", "indexed=false", "only verified evidence",
                    "corpusReceiptVerified=true", "indexed=true", "LEXICAL_ONLY", "fails closed",
                    "integrity, not authenticated execution", "graphVerification=UNKNOWN", "live work is deferred");
        }
        assertContains(content, "no automatic crawl-launch permission", "COMPLETED", "JOB_TERMINAL",
                "immutable generation", "unchanged unrelated rows/markdown", "LEXICAL_CORPUS_VERIFIED",
                "JOB_BOUND_LOCAL_CORPUS_INTEGRITY_NOT_AUTHENTICATED", "historical retained evidence",
                "backend-artifact drift", "separately authorized", "does not qualify providers/models");
        String indexing = content.substring(content.indexOf("## 9. Optionally index"), content.indexOf("## 10. Preview"));
        assertFalse(indexing.contains("then start only"), "Inspection is not crawl-launch permission");
    }

    @Test
    void dashboardRefreshContractMatchesLauncherAndExcludesContentOnlyTools() throws Exception {
        var config = new ObjectMapper().readTree(template(".mcp.json"));
        var dashboard = config.path("kompile.dashboard");
        assertTrue(dashboard.path("readOnly").asBoolean());
        List<String> refreshTools = new ArrayList<>();
        dashboard.path("refreshAfterTools").forEach(tool -> refreshTools.add(tool.asText()));
        for (String tool : refreshTools) {
            for (String contentTool : CONTENT_TOOLS) {
                assertFalse(tool.endsWith("__" + contentTool), tool);
            }
        }

        String launcher = Files.readString(module().resolve("elthoria"));
        var refreshBlock = Pattern.compile("expected_refresh = \\[(.*?)\\n]", Pattern.DOTALL)
                .matcher(launcher);
        assertTrue(refreshBlock.find(), "Keep launcher/dashboard consistency preflight");
        var ids = Pattern.compile("\"(mcp__elthoria__[a-z_]+)\"").matcher(refreshBlock.group(1));
        List<String> expectedRefresh = new ArrayList<>();
        while (ids.find()) {
            expectedRefresh.add(ids.group(1));
        }
        assertEquals(refreshTools, expectedRefresh);
        assertTrue(launcher.contains("refusing to trust unexpected Elthoria MCP/dashboard configuration"));
        assertTrue(launcher.contains("sync_harness_file \".kompile/skills/elthoria-content.md\""));
        assertTrue(launcher.contains("[ -f \"$HARNESS_TEMPLATE/.kompile/skills/elthoria-content.md\" ]"));
    }

    private Map<String, String> frontmatter(String content) {
        assertTrue(content.startsWith("---\n"), "Expected Kompile frontmatter");
        int end = content.indexOf("\n---", 4);
        assertTrue(end > 0, "Expected bounded Kompile frontmatter");
        Map<String, String> fields = new LinkedHashMap<>();
        content.substring(4, end).lines().forEach(line -> {
            int colon = line.indexOf(':');
            if (colon > 0) {
                String key = line.substring(0, colon).trim();
                assertFalse(fields.containsKey(key), "Duplicate frontmatter field: " + key);
                fields.put(key, line.substring(colon + 1).trim());
            }
        });
        return fields;
    }

    private Set<String> declaredTools(Map<String, String> fields) {
        String declaration = fields.get("tools");
        assertTrue(declaration != null && !declaration.isBlank(), "Explicit tools allowlist required");
        List<String> tools = Arrays.stream(declaration.split(",")).map(String::trim).toList();
        assertFalse(tools.contains("*"));
        assertEquals(tools.size(), new LinkedHashSet<>(tools).size(), "No duplicate tools");
        return new LinkedHashSet<>(tools);
    }

    private void assertContains(String text, String... contracts) {
        String normalized = text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        for (String contract : contracts) {
            assertTrue(normalized.contains(contract.toLowerCase(Locale.ROOT)), contract);
        }
    }

    private String template(String relative) throws IOException {
        return Files.readString(module().resolve("src/main/harness").resolve(relative));
    }

    private Path module() {
        return Path.of(System.getProperty("basedir", System.getProperty("user.dir")));
    }
}
