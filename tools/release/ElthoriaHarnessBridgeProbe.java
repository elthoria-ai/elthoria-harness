import ai.kompile.cli.main.chat.agent.AgentConfig;
import ai.kompile.cli.main.chat.mcp.McpBundleToolLoader;
import ai.kompile.cli.main.chat.mcp.McpDashboardController;
import ai.kompile.cli.main.chat.permission.PermissionService;
import ai.kompile.cli.main.chat.tools.CliTool;
import ai.kompile.cli.main.chat.tools.ToolContext;
import ai.kompile.cli.main.chat.tools.ToolRegistry;
import ai.kompile.cli.main.chat.tools.ToolResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Test-only protocol driver around the INSTALLED interactive bridge; never constructs an LLM. */
public final class ElthoriaHarnessBridgeProbe {
    private static final Set<String> TARGETS = Set.of(
            "get_play_connection", "get_play_dashboard", "get_session_context", "set_session_context",
            "list_games", "create_game", "create_world_sim", "inject_world_sim_table", "get_world_story_candidates", "get_world_decisions", "generate_grid", "list_grid_entities", "remove_entity_from_grid",
            "update_grid_cells_batch", "add_entity_to_grid", "save_grid", "list_saved_grids",
            "get_tactical_board", "apply_tactical_board_command", "get_hex_board", "apply_hex_board_command");
    private static final Set<String> CONTROLS = Set.of("mcp_tool_search", "mcp_tool_call",
            "probe_status", "probe_refresh", "probe_permission");

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected the generated workspace");
        Path workspace = Path.of(args[0]).toRealPath();
        if (!workspace.toString().equals(System.getenv("KOMPILE_MCP_TRUSTED_WORKSPACE")))
            throw new IllegalStateException("Only the exact generated workspace may be trusted");
        if (!"true".equals(System.getenv("KOMPILE_MCP_AUTH_DISABLED")))
            throw new IllegalStateException("Qualification must not resolve stored credentials");
        var config = new ObjectMapper().readTree(Files.readString(workspace.resolve(".mcp.json")));
        if (config.path("mcpServers").size() != 1 || !config.path("mcpServers").has("elthoria"))
            throw new IllegalStateException("Only the generated Elthoria child is allowed");
        PrintWriter wire = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
        System.setOut(System.err); // All library diagnostics stay off the JSON protocol stream.
        ObjectMapper json = new ObjectMapper();
        ToolRegistry registry = new ToolRegistry(json);
        PermissionService permissions = new PermissionService();
        permissions.setUserOverride("mcp.discover", PermissionService.PermissionLevel.ALLOW);
        permissions.setUserOverride("mcp.call", PermissionService.PermissionLevel.ALLOW);
        permissions.setUserOverride("mcp.elthoria", PermissionService.PermissionLevel.ALLOW);
        AgentConfig agent = AgentConfig.builder("elthoria-gm-offline-qualification")
                .enabledTools(Set.of("mcp_tool_search", "mcp_tool_call")).build();
        ToolContext context = new ToolContext(UUID.randomUUID().toString(), agent, permissions, workspace, registry);
        context.setOutputConsumer(System.err::println);
        McpBundleToolLoader loader = McpBundleToolLoader.loadInteractive(workspace, registry, context.getSessionId());
        McpDashboardController dashboard = new McpDashboardController(loader, null, () -> context);
        AtomicBoolean closed = new AtomicBoolean();
        Runnable close = () -> {
            if (closed.compareAndSet(false, true)) {
                System.err.println("Qualification bridge closing dashboard");
                try { dashboard.close(); }
                finally {
                    System.err.println("Qualification bridge closing MCP loader");
                    loader.close();
                }
                System.err.println("Qualification bridge resources closed");
            }
        };
        Runtime.getRuntime().addShutdownHook(new Thread(close, "qualification-mcp-cleanup"));
        try (BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            if (registry.get("mcp_tool_search") == null || registry.get("mcp_tool_call") == null || !dashboard.isConfigured())
                throw new IllegalStateException("Installed interactive discovery/dashboard bridge unavailable");
            String line;
            while ((line = input.readLine()) != null) {
                if (line.length() > 1_000_000) throw new IllegalArgumentException("Oversized probe frame");
                JsonNode request = json.readTree(line);
                if (!request.has("id")) continue;
                ObjectNode response = json.createObjectNode().put("jsonrpc", "2.0");
                response.set("id", request.get("id"));
                try {
                    String method = request.path("method").asText();
                    ObjectNode value;
                    if ("initialize".equals(method)) {
                        value = json.createObjectNode().put("protocolVersion", "2024-11-05");
                        value.putObject("serverInfo").put("name", "installed-interactive-bridge-probe").put("version", "1");
                        value.putObject("capabilities").putObject("tools");
                    } else if ("tools/list".equals(method)) {
                        value = json.createObjectNode();
                        var tools = value.putArray("tools");
                        for (String name : CONTROLS) {
                            var entry = tools.addObject().put("name", name).put("description", "Offline qualification driver");
                            entry.putObject("inputSchema").put("type", "object");
                        }
                    } else if ("tools/call".equals(method)) {
                        String name = request.path("params").path("name").asText();
                        JsonNode arguments = request.path("params").path("arguments");
                        ToolResult result;
                        if ("mcp_tool_search".equals(name) || "mcp_tool_call".equals(name)) {
                            if ("mcp_tool_call".equals(name)) requireFixtureTarget(arguments.path("tool").asText());
                            CliTool tool = registry.get(name);
                            result = tool.execute(arguments, context);
                            dashboard.onToolComplete(name, arguments.toString(), result);
                        } else if ("probe_refresh".equals(name)) {
                            var refreshed = dashboard.refresh();
                            result = ToolResult.success("Actual dashboard refresh", json.writeValueAsString(refreshed));
                            if (!refreshed.refreshed()) throw new IllegalStateException(refreshed.message());
                        } else if ("probe_status".equals(name)) {
                            ObjectNode status = json.createObjectNode().put("bridge", "loadInteractive")
                                    .put("llmInvoked", false).put("tuiRenderingTested", false)
                                    .put("headlessDashboardController", true)
                                    .put("dashboardConfigured", dashboard.isConfigured())
                                    .put("dashboardStatus", dashboard.command("status").message())
                                    .put("toolCount", registry.ids().size())
                                    .put("bridgeCodeSource", McpBundleToolLoader.class.getProtectionDomain().getCodeSource().getLocation().toString());
                            var hooks = status.putArray("refreshAfterTools");
                            loader.dashboardConfig().orElseThrow().refreshAfterTools().stream().sorted().forEach(hooks::add);
                            result = ToolResult.success("Installed interactive bridge", status.toString());
                        } else if ("probe_permission".equals(name)) {
                            String target = arguments.path("tool").asText(); requireFixtureTarget(target);
                            if (!target.endsWith("__get_play_connection")) throw new IllegalArgumentException("Only harmless permission probe is allowed");
                            ObjectNode call = json.createObjectNode().put("tool", target); call.putObject("arguments");
                            boolean denied = false;
                            permissions.setUserOverride("mcp.elthoria", PermissionService.PermissionLevel.DENY);
                            try { registry.get("mcp_tool_call").execute(call, context); }
                            catch (Exception expected) {
                                String message = String.valueOf(expected.getMessage());
                                denied = message.toLowerCase(java.util.Locale.ROOT).contains("denied") && message.contains("mcp.elthoria");
                                if (!denied) throw expected;
                            } finally { permissions.setUserOverride("mcp.elthoria", PermissionService.PermissionLevel.ALLOW); }
                            if (!denied) throw new IllegalStateException("Resolved-target permission was bypassed");
                            result = ToolResult.success("Resolved target permission", "{\"permissionDenied\":true}");
                        } else throw new IllegalArgumentException("Unknown probe control");
                        value = encoded(json, result);
                    } else throw new IllegalArgumentException("Unsupported probe RPC method");
                    response.set("result", value);
                } catch (Exception failure) {
                    response.set("result", encoded(json, ToolResult.error(String.valueOf(failure.getMessage()))));
                }
                wire.println(json.writeValueAsString(response));
            }
        } finally { close.run(); }
        // The test executable owns its JVM. Do not leave it alive on unrelated
        // library housekeeping threads after all owned MCP resources have closed.
        // Normal JVM shutdown hooks still run; no halt/timeout bypass is used.
        System.exit(0);
    }

    private static void requireFixtureTarget(String target) {
        String prefix = "mcp__elthoria__";
        if (!target.startsWith(prefix) || !TARGETS.contains(target.substring(prefix.length())))
            throw new IllegalArgumentException("Target outside the model-free fixture allowlist");
    }
    private static ObjectNode encoded(ObjectMapper json, ToolResult result) {
        if (result == null) throw new IllegalStateException("No native tool result");
        ObjectNode value = json.createObjectNode().put("isError", result.isError());
        value.putArray("content").addObject().put("type", "text").put("text", result.getOutput() == null ? "" : result.getOutput());
        return value;
    }
}
