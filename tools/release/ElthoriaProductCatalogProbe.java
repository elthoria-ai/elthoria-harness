import ai.kompile.cli.common.ProductChatPolicy;
import ai.kompile.cli.main.chat.mcp.McpBundleToolLoader;
import ai.kompile.cli.main.chat.permission.PermissionService;
import ai.kompile.cli.main.chat.roles.RoleLoader;
import ai.kompile.cli.main.chat.tools.ToolContext;
import ai.kompile.cli.main.chat.tools.ToolRegistry;
import ai.kompile.cli.main.chat.tools.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Candidate-only, model-free metadata phase; NEVER a second concurrent GM/server.
 * Compile against the candidate CLI into the existing config-classes directory.
 * Inputs: exact private workspace, pinned installed profile, generated source inventory.
 * Run BEFORE opening the web session, in the parent's isolated qualification environment.
 * Stdout is ONE bounded JSON summary of hashes/counts/flags, never schemas/manuals/settings.
 * This guarded empty registry proves real bundle loading, NOT native factory construction.
 * Positive PDF CREATE/RUN/capture belongs to the later real composer session;
 * this phase must remain model-free and must not seed sources/library/run receipts.
 */
public final class ElthoriaProductCatalogProbe {
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(com.fasterxml.jackson.core.JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final Set<String> GATEWAYS = Set.of("mcp_tool_search", "mcp_tool_call");
    private static final Map<Long, Instant> CHILDREN = new TreeMap<>();
    private static ToolRegistry registry;
    private static ToolContext context;
    // Source-defined structural diagnostics only; never upstream exception messages/payloads.
    private static String phase = "PREFLIGHT", failedCheck;
    private static ObjectNode schemaMismatch = JSON.createObjectNode();

    public static void main(String[] args) throws Exception {
        PrintStream summary = System.out;
        System.setOut(System.err); // Never emit library diagnostics on the summary channel.
        try {
            ObjectNode result = probe(args);
            summary.println(JSON.writeValueAsString(result));
            summary.flush();
        } catch (Throwable failure) {
            // Do not print exception messages: upstream failures can contain source data.
            summary.println(JSON.writeValueAsString(JSON.createObjectNode().put("passed", false)
                    .put("diagnosticSuppressed", true).put("phase", phase)
                    .put("check", failedCheck == null ? "" : failedCheck)
                    .put("failureType", failure.getClass().getSimpleName()).set("schemaMismatch", schemaMismatch)));
            summary.flush();
            System.exit(1);
        }
        // This fixture owns its JVM; all MCP children were already closed and checked.
        System.exit(0);
    }

    private static ObjectNode probe(String[] args) throws Exception {
        require(args.length == 3, "Expected workspace, profile and source inventory");
        Path workspace = Path.of(args[0]).toRealPath();
        Path home = Path.of(System.getProperty("user.home")).toRealPath();
        require(workspace.getParent().equals(home.getParent()) && !workspace.equals(home), "Private sibling workspace required");
        require(workspace.toString().equals(System.getenv("KOMPILE_MCP_TRUSTED_WORKSPACE")), "Exact trusted workspace required");
        require("true".equals(System.getenv("KOMPILE_MCP_AUTH_DISABLED")), "Stored MCP credentials forbidden");
        require(ProcessHandle.current().descendants().findAny().isEmpty(), "Unexpected pre-existing child");
        Path inventoryPath = Path.of(args[2]).toRealPath();
        require(Files.size(inventoryPath) <= 4 * 1024 * 1024, "Bounded inventory required");
        JsonNode expected = JSON.readTree(Files.readAllBytes(inventoryPath));
        require("elthoria.test-mcp-catalog.v1".equals(expected.path("format").asText())
                && "SOURCE_EXPECTATION_NOT_RUNTIME_PARITY".equals(expected.path("evidence").asText())
                && expected.path("localMode").asBoolean(), "Source expectation is not runtime proof");
        require(expected.path("summary").path("rawTools").asInt() == 350
                && expected.path("summary").path("effectiveTools").asInt() == 349
                && expected.path("summary").path("applicationTools").asInt() == 342
                && expected.path("summary").path("gmTools").asInt() == 8
                && expected.path("summary").path("applicationGroups").asInt() == 33, "Unexpected source fixture generation");
        require(expected.path("exclusions").equals(JSON.valueToTree(List.of("elthoria_chat"))), "Only declared nested GM exclusion allowed");
        Map<String, JsonNode> raw = new TreeMap<>(), effective = new TreeMap<>();
        Map<String, Integer> groups = new TreeMap<>();
        for (JsonNode tool : expected.path("tools")) {
            String name = tool.path("name").asText();
            require(name.matches("[A-Za-z0-9_]+") && tool.path("schema").isObject(), "Invalid source tool");
            require(raw.put(name, tool.path("schema")) == null, "Duplicate source name");
            groups.merge(tool.path("group").asText(), 1, Integer::sum);
            boolean excluded = name.equals("elthoria_chat");
            require(tool.path("excluded").isBoolean() && tool.path("excluded").asBoolean() == excluded, "Undeclared exclusion");
            if (!excluded) effective.put(name, tool.path("schema"));
        }
        require(raw.size() == 350 && effective.size() == 349 && groups.size() == 34, "Incomplete source tools/groups");
        Map<String, Integer> declaredGroups = new TreeMap<>();
        for (JsonNode group : expected.path("groups"))
            require(declaredGroups.put(group.path("group").asText(), group.path("toolCount").asInt()) == null, "Duplicate group");
        require(groups.equals(declaredGroups), "Source group count mismatch");
        ProductChatPolicy policy = ProductChatPolicy.load(Path.of(args[1]).toRealPath(), workspace);
        require(policy.mcpServers().equals(Set.of("elthoria")), "Only one pinned product child allowed");
        var role = new RoleLoader(workspace).parseRoleContent(policy.roleFile(), policy.roleSnapshot(), false);
        require(policy.role().equals(role.getName()) && role.getEnabledTools().containsAll(GATEWAYS), "Frozen role mismatch");
        var agent = role.toAgentConfig().toBuilder().enabledTools(Set.copyOf(role.getEnabledTools()))
                .permissionOverrides(Map.copyOf(role.getPermissionOverrides())).canSpawnSubagents(false).build();
        registry = ToolRegistry.createProduct(() -> new ToolRegistry(JSON));
        registry.freezeProductPolicy(policy, role.getEnabledTools());
        PermissionService permissions = new PermissionService();
        for (String permission : List.of("mcp.discover", "mcp.call", "mcp.elthoria"))
            permissions.setUserOverride(permission, PermissionService.PermissionLevel.ALLOW);
        context = new ToolContext(UUID.randomUUID().toString(), agent, permissions, workspace, registry);
        context.setOutputConsumer(ignored -> { });
        ObjectNode result = JSON.createObjectNode();
        McpBundleToolLoader loader = null;
        try {
            phase = "LOAD_CHILD";
            loader = McpBundleToolLoader.loadProduct(policy, registry, context.getSessionId());
            captureChildren();
            require(ProcessHandle.current().children().count() == 1, "Actual loader must own one direct MCP child");
            require(!CHILDREN.isEmpty(), "No real STDIO child was captured");
            registry.openProductTurn();
            phase = "TOOL_CATALOG";
            Map<String, JsonNode> tools = pages("tool");
            phase = "PROMPT_CATALOG";
            Map<String, JsonNode> prompts = pages("prompt");
            phase = "RESOURCE_CATALOG";
            Map<String, JsonNode> resources = pages("resource");
            phase = "SCHEMA_PARITY";
            Map<String, JsonNode> schemas = new TreeMap<>();
            Set<String> expectedIds = new HashSet<>(GATEWAYS);
            for (JsonNode tool : tools.values()) {
                String name = tool.path("name").asText();
                require(tool.path("id").asText().equals("mcp__elthoria__" + name), "Unexpected tool namespace");
                require(schemas.put(name, tool.path("inputSchema")) == null, "Duplicate raw name");
                expectedIds.add(tool.path("id").asText());
            }
            if (!schemas.equals(effective)) {
                schemaMismatch.put("expectedCount", effective.size()).put("actualCount", schemas.size());
                ArrayNode differences = schemaMismatch.putArray("differences");
                Set<String> names = new TreeSet<>(effective.keySet()); names.addAll(schemas.keySet());
                int changed = 0;
                for (String name : names) {
                    if (!Objects.equals(effective.get(name), schemas.get(name))) {
                        changed++;
                        schemaDifferences(name, "", effective.get(name), schemas.get(name), differences);
                    }
                }
                schemaMismatch.put("changedTools", changed);
            }
            require(schemas.equals(effective), "Actual frozen loader schemas differ from source expectation minus exclusion");
            require(schemas.keySet().containsAll(Set.of("elthoria_content_sources", "elthoria_parse_profiles",
                    "elthoria_content_parse_plan", "elthoria_content_capture", "elthoria_content_records")),
                    "Positive content workflow is absent from the actual exhaustive bundle catalog");
            JsonNode captureSchema = schemas.get("elthoria_content_capture");
            require(captureSchema.path("required").equals(JSON.valueToTree(List.of("planId", "digest", "rawOutput")))
                    && "string".equals(captureSchema.path("properties").path("rawOutput").path("type").asText()),
                    "Capture must accept complete raw text pinned to the actual parse plan digest");
            Set<String> actualIds = new HashSet<>();
            registry.all().forEach(tool -> require(actualIds.add(tool.id()), "Duplicate registry id"));
            require(actualIds.equals(expectedIds), "Extra native/non-namespaced registrations in metadata-only registry");
            require(registry.get("elthoria_chat") == null && registry.get("mcp__elthoria__elthoria_chat") == null, "Nested GM exposed");
            JsonNode manual = prompts.get("mcp_prompt__elthoria__elthoria_gm_manual");
            require(manual != null && manual.path("inputSchema").path("required").size() == 0, "Manual prompt missing or changed");
            phase = "PROMPT_READ";
            JsonNode promptData = invoke(manual, JSON.createObjectNode());
            require(promptData.path("dataOnly").asBoolean() && "prompt".equals(promptData.path("kind").asText()), "Manual is not data-only");
            JsonNode messages = promptData.path("result").path("messages");
            require(messages.isArray() && messages.size() > 0, "No actual prompt messages");
            boolean manualText = false;
            for (JsonNode message : messages) {
                String text = message.path("content").path("text").asText();
                if (text.contains("Elthoria owns authoritative game state") && text.length() > 100) manualText = true;
            }
            require(manualText, "Manual domain content missing");
            List<JsonNode> combat = resources.values().stream().filter(row -> "combat://current".equals(row.path("uri").asText())).toList();
            require(combat.size() == 1 && !combat.get(0).has("uriTemplate"), "Concrete combat resource unavailable");
            phase = "RESOURCE_READ";
            JsonNode resourceData = invoke(combat.get(0), JSON.createObjectNode());
            require(resourceData.path("dataOnly").asBoolean() && "resource".equals(resourceData.path("kind").asText()), "Resource is not data-only");
            JsonNode contents = resourceData.path("result").path("contents");
            require(contents.isArray() && contents.size() == 1 && "combat://current".equals(contents.get(0).path("uri").asText()), "Actual resource response URI mismatch");
            JsonNode state = JSON.readTree(contents.get(0).path("text").asText());
            require(state.isObject() && state.path("active").isBoolean() && !state.path("active").asBoolean()
                    && "No active combat".equals(state.path("message").asText()) && !state.has("error"), "Expected actual empty-session combat state");
            // Same guarded gateway rejects undeclared prompt args and resource URI overrides.
            requireCatalogError(manual, JSON.createObjectNode().put("undeclared", "x"), "INVALID_ARGUMENTS");
            requireCatalogError(combat.get(0), JSON.createObjectNode().put("uri", "combat://encounters"), "INVALID_ARGUMENTS");
            long templateCount = resources.values().stream().filter(row -> row.has("uriTemplate")).count();
            require(templateCount > 0, "Actual template catalog is absent");
            result.put("toolCount", tools.size()).put("promptCount", prompts.size()).put("resourceCount", resources.size())
                    .put("resourceTemplateCount", templateCount)
                    .put("promptCatalogSha256", sha(JSON.writeValueAsBytes(canonical(JSON.valueToTree(prompts)))))
                    .put("resourceCatalogSha256", sha(JSON.writeValueAsBytes(canonical(JSON.valueToTree(resources)))))
                    .put("rawSourceCount", raw.size()).put("applicationGroupCount", 33).put("gmRawCount", 8)
                    .put("sourceInventorySha256", sha(Files.readAllBytes(inventoryPath)))
                    .put("catalogSchemasSha256", sha(JSON.writeValueAsBytes(canonical(JSON.valueToTree(schemas)))))
                    .put("policySha256", policy.digest()).put("schemaEquality", true).put("catalogComplete", true)
                    .put("sameChildPromptAndResource", true).put("promptDataOnly", true).put("concreteResourceDomainSuccess", true)
                    .put("templateExecutionProven", false).put("nativeFactorySurfaceProven", false);
        } finally {
            captureChildren();
            registry.stopProductAdmission();
            registry.awaitProductQuiescence();
            if (loader != null) loader.close();
            for (Map.Entry<Long, Instant> child : CHILDREN.entrySet()) {
                var handle = ProcessHandle.of(child.getKey());
                if (handle.isPresent() && handle.get().isAlive()) {
                    require(handle.get().info().startInstant().isPresent(), "Cannot verify live captured child identity");
                    if (sameIdentity(handle.get(), child.getValue())) handle.get().onExit().get(15, TimeUnit.SECONDS);
                }
                require(ProcessHandle.of(child.getKey()).filter(h -> sameIdentity(h, child.getValue()) && h.isAlive()).isEmpty(), "Captured MCP descendant still alive");
            }
            require(loader != null && loader.productCleanupConfirmed(), "MCP loader cleanup not confirmed");
            require(ProcessHandle.current().descendants().noneMatch(ProcessHandle::isAlive), "Uncaptured live child after cleanup");
            result.put("productCleanupConfirmed", true).put("allCapturedChildrenExited", true)
                    .put("capturedChildCount", CHILDREN.size()).put("childIdentitiesSha256", sha(CHILDREN.toString().getBytes(StandardCharsets.UTF_8)));
        }
        return result.put("passed", true);
    }

    private static Map<String, JsonNode> pages(String kind) throws Exception {
        Map<String, JsonNode> entries = new LinkedHashMap<>();
        int offset = 0, total = -1;
        while (true) {
            JsonNode page = call("mcp_tool_search", JSON.createObjectNode().put("kind", kind).put("offset", offset)
                    .put("limit", 100).put("includeSchemas", true));
            require(page.toString().length() <= 24_000, "Catalog page exceeded the actual bounded wire contract");
            require(page.path("catalogVersion").asInt() == 1 && kind.equals(page.path("kind").asText())
                    && page.path("offset").asInt(-1) == offset && page.path("limit").asInt() == 100, "Paging contract changed");
            require(page.path("complete").asBoolean() && page.path("errors").isArray() && page.path("errors").isEmpty()
                    && page.path("errorCount").asInt(-1) == 0 && !page.path("errorsTruncated").asBoolean(), "Incomplete actual catalog is not acceptance");
            int count = page.path("total").asInt(-1);
            require(count >= 0 && count <= 1024 && (total == -1 || total == count), "Unstable or unbounded catalog total");
            total = count;
            require(page.path("entries").isArray() && page.path("returned").asInt(-1) == page.path("entries").size(), "Returned count mismatch");
            for (JsonNode row : page.path("entries")) {
                String id = row.path("id").asText();
                String prefix = "tool".equals(kind) ? "mcp__elthoria__" : "mcp_" + kind + "__elthoria__";
                require(id.startsWith(prefix) && "elthoria".equals(row.path("server").asText())
                        && kind.equals(row.path("kind").asText()) && row.path("inputSchema").isObject(), "Foreign/incomplete entry");
                if ("prompt".equals(kind)) {
                    require(id.equals("mcp_prompt__elthoria__" + row.path("name").asText()), "Prompt id/name mismatch");
                    row.path("inputSchema").path("properties").forEach(property ->
                            require("string".equals(property.path("type").asText()), "Prompt values must be declared strings"));
                } else if ("resource".equals(kind)) {
                    require(id.matches("mcp_resource__elthoria__r_[0-9a-f]{64}") && (row.has("uri") != row.has("uriTemplate")), "Resource identity contract changed");
                    JsonNode properties = row.path("inputSchema").path("properties");
                    if (row.has("uriTemplate")) {
                        require(properties.size() == 1 && properties.has("variables")
                                && "object".equals(properties.path("variables").path("type").asText()), "Template variables schema missing");
                        properties.path("variables").path("properties").forEach(property ->
                                require("string".equals(property.path("type").asText()), "Template values must be strings"));
                    } else require(properties.isObject() && properties.isEmpty(), "Concrete resource must take exactly an empty object");
                }
                require(entries.put(id, row) == null, "Repeated catalog identity");
            }
            captureChildren();
            JsonNode next = page.get("nextOffset");
            require(next != null && page.path("truncated").isBoolean(), "Missing paging boundary");
            if (next.isNull()) {
                require(!page.path("truncated").asBoolean() && entries.size() == total, "Terminal page lost entries");
                return entries;
            }
            require(next.isInt() && next.intValue() == offset + page.path("returned").intValue()
                    && next.intValue() > offset && next.intValue() < total && page.path("truncated").asBoolean(), "Paging failed to progress exactly");
            offset = next.intValue();
        }
    }

    private static JsonNode invoke(JsonNode entry, ObjectNode arguments) throws Exception {
        return call("mcp_tool_call", JSON.createObjectNode().put("tool", entry.path("id").asText()).set("arguments", arguments));
    }
    private static void requireCatalogError(JsonNode entry, ObjectNode args, String code) throws Exception {
        ToolResult denied = registry.get("mcp_tool_call").execute(JSON.createObjectNode().put("tool", entry.path("id").asText()).set("arguments", args), context);
        require(denied != null && denied.isError() && code.equals(JSON.readTree(denied.getOutput()).path("error").path("code").asText()), "Expected typed gateway rejection");
    }
    private static JsonNode call(String tool, JsonNode arguments) throws Exception {
        require(GATEWAYS.contains(tool) && registry.get(tool) != null, "Only actual gateways may be called");
        ToolResult result = registry.get(tool).execute(arguments, context);
        require(result != null && !result.isError() && result.getOutput() != null && result.getOutput().length() <= 256_000, "Gateway returned no bounded success");
        return JSON.readTree(result.getOutput());
    }
    private static void captureChildren() {
        ProcessHandle.current().descendants().forEach(child -> {
            Instant start = child.info().startInstant().orElseThrow(() -> new IllegalStateException("Missing real child start identity"));
            Instant previous = CHILDREN.putIfAbsent(child.pid(), start);
            require(previous == null || previous.equals(start), "PID identity reused inside helper");
        });
    }
    private static boolean sameIdentity(ProcessHandle process, Instant start) { return process.info().startInstant().map(start::equals).orElse(false); }
    private static JsonNode canonical(JsonNode node) {
        if (node.isObject()) {
            ObjectNode sorted = JSON.createObjectNode();
            TreeMap<String, JsonNode> fields = new TreeMap<>(); node.fields().forEachRemaining(e -> fields.put(e.getKey(), e.getValue()));
            fields.forEach((key, value) -> sorted.set(key, canonical(value))); return sorted;
        }
        if (node.isArray()) { var array = JSON.createArrayNode(); node.forEach(value -> array.add(canonical(value))); return array; }
        return node;
    }
    private static String sha(byte[] bytes) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    private static void schemaDifferences(String tool, String path, JsonNode expected, JsonNode actual, ArrayNode out) throws Exception {
        if (out.size() >= 8 || Objects.equals(expected, actual)) return;
        if (expected != null && actual != null && expected.isObject() && actual.isObject()) {
            Set<String> names = new TreeSet<>();
            expected.fieldNames().forEachRemaining(names::add); actual.fieldNames().forEachRemaining(names::add);
            for (String name : names) schemaDifferences(tool, path + "/" + name.replace("~", "~0").replace("/", "~1"), expected.get(name), actual.get(name), out);
            return;
        }
        if (expected != null && actual != null && expected.isArray() && actual.isArray()) {
            for (int i = 0; i < Math.max(expected.size(), actual.size()) && out.size() < 8; i++)
                schemaDifferences(tool, path + "/" + i, expected.get(i), actual.get(i), out);
            return;
        }
        // Public schema field paths/types and hashes only, never default/enum values.
        out.addObject().put("tool", tool).put("path", path.substring(0, Math.min(path.length(), 512)))
                .put("expectedType", expected == null ? "MISSING" : expected.getNodeType().name())
                .put("actualType", actual == null ? "MISSING" : actual.getNodeType().name())
                .put("expectedSha256", sha(JSON.writeValueAsBytes(expected)))
                .put("actualSha256", sha(JSON.writeValueAsBytes(actual)));
    }

    private static void require(boolean value, String message) {
        if (!value) {
            if (failedCheck == null) failedCheck = message;
            throw new IllegalStateException(message);
        }
    }
}
