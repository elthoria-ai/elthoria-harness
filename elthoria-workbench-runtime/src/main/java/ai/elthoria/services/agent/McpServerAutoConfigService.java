package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentMcpConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.mcp.ExternalMcpServerConfig;
import ai.elthoria.mcp.ExternalMcpServerManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Service for automatically configuring MCP server access for CLI agents.
 *
 * This service:
 * 1. Generates MCP configuration files for each agent type
 * 2. Provides CLI arguments to configure MCP server access
 * 3. Ensures agents can discover and use Campaign Builder's MCP tools
 *
 * The service listens for WebServerInitializedEvent to get the actual running
 * server port dynamically, avoiding hardcoded port values.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpServerAutoConfigService implements ApplicationListener<WebServerInitializedEvent>, AgentMcpConfiguration {

    private final ObjectMapper objectMapper;
    private final ExternalMcpServerManager externalMcpServerManager;

    @Value("${mcp.server.enabled:true}")
    private boolean mcpEnabled;

    @Value("${mcp.server.name:campaign-builder}")
    private String mcpServerName;

    @Value("${mcp.server.sse.endpoint:/mcp/sse}")
    private String mcpSseEndpoint;

    @Value("${mcp.autoconfig.enabled:true}")
    private boolean autoConfigEnabled;

    private Path claudeMcpConfigPath;
    private Path codexMcpConfigPath;
    private Path geminiMcpConfigPath;
    private Path configDir;
    private boolean configInitialized = false;

    // Dynamically determined server port - set when WebServerInitializedEvent fires
    private volatile int actualServerPort = -1;

    @PostConstruct
    public void initialize() {
        if (!mcpEnabled || !autoConfigEnabled) {
            log.info("MCP auto-configuration disabled");
            return;
        }

        try {
            // Create temp directory for MCP configs (we'll generate the actual config when server starts)
            configDir = Files.createTempDirectory("campaign-builder-mcp-");
            claudeMcpConfigPath = configDir.resolve("claude-mcp-config.json");
            codexMcpConfigPath = configDir.resolve("codex-mcp-config.json");
            geminiMcpConfigPath = configDir.resolve("gemini-mcp-config.json");
            log.info("MCP config directory created: {}", configDir);
        } catch (IOException e) {
            log.error("Failed to create MCP config directory", e);
        }
    }

    /**
     * Called when the web server has fully initialized.
     * This gives us access to the actual running port.
     */
    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        if (!mcpEnabled || !autoConfigEnabled) {
            return;
        }

        // Get the actual port the server is running on
        actualServerPort = event.getWebServer().getPort();
        log.info("Web server started on port {}. Generating MCP configuration...", actualServerPort);

        try {
            // Now generate the config files with the actual port
            generateClaudeMcpConfig();
            generateCodexMcpConfig();
            generateGeminiMcpConfig();
            configInitialized = true;
            log.info("MCP auto-configuration initialized with actual port {}. Config dir: {}",
                    actualServerPort, configDir);
        } catch (IOException e) {
            log.error("Failed to generate MCP configuration", e);
        }
    }

    /**
     * Generate Claude MCP configuration file in the format expected by --mcp-config
     *
     * Note: Claude Code now recommends HTTP transport over SSE (SSE is deprecated).
     * HTTP transport uses a single endpoint for all requests instead of SSE + POST pattern.
     * However, our server still uses SSE transport, so we configure it with "sse" type.
     *
     * This method also includes all enabled external MCP servers from ExternalMcpServerManager.
     */
    private void generateClaudeMcpConfig() throws IOException {
        ObjectNode config = objectMapper.createObjectNode();
        ObjectNode mcpServers = objectMapper.createObjectNode();

        // Campaign Builder MCP server configuration
        // Claude Code schema: { "type": "sse"|"http"|"stdio", "url": "..." }
        ObjectNode campaignBuilder = objectMapper.createObjectNode();
        campaignBuilder.put("type", "sse");
        campaignBuilder.put("url", getMcpServerUrl());

        mcpServers.set(mcpServerName, campaignBuilder);

        // Add all enabled external MCP servers
        addExternalServersToClaudeConfig(mcpServers);

        config.set("mcpServers", mcpServers);

        String configJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        Files.writeString(claudeMcpConfigPath, configJson);

        log.info("Generated Claude MCP config at {}: {}", claudeMcpConfigPath, configJson);
    }

    /**
     * Add external MCP servers to the Claude config format.
     * Claude Code uses: { "command": "...", "args": [...], "env": {...} } for STDIO servers
     */
    private void addExternalServersToClaudeConfig(ObjectNode mcpServers) {
        long listStartTime = System.currentTimeMillis();
        List<ExternalMcpServerConfig> externalServers = externalMcpServerManager.listServers();
        log.debug("listServers() took {} ms, returned {} servers", System.currentTimeMillis() - listStartTime, externalServers.size());

        for (ExternalMcpServerConfig server : externalServers) {
            if (!server.isEnabled()) {
                log.debug("Skipping disabled external MCP server: {}", server.getId());
                continue;
            }

            ObjectNode serverNode = objectMapper.createObjectNode();
            serverNode.put("command", server.getCommand());

            // Add args array
            if (server.getArgs() != null && !server.getArgs().isEmpty()) {
                ArrayNode argsArray = objectMapper.createArrayNode();
                for (String arg : server.getArgs()) {
                    argsArray.add(arg);
                }
                serverNode.set("args", argsArray);
            }

            // Add env object
            if (server.getEnv() != null && !server.getEnv().isEmpty()) {
                ObjectNode envNode = objectMapper.createObjectNode();
                for (Map.Entry<String, String> entry : server.getEnv().entrySet()) {
                    envNode.put(entry.getKey(), entry.getValue());
                }
                serverNode.set("env", envNode);
            }

            mcpServers.set(server.getId(), serverNode);
            log.debug("Added external MCP server to Claude config: {}", server.getId());
        }
    }

    /**
     * Generate Codex MCP configuration file.
     * Note: Codex does NOT support SSE natively - it only supports STDIO transport.
     * For SSE servers, users need to use mcp-proxy as a bridge.
     * We generate the config anyway for documentation purposes.
     *
     * External STDIO servers are included directly since Codex supports STDIO.
     */
    private void generateCodexMcpConfig() throws IOException {
        // Codex uses JSON config similar to Claude but with different structure
        // Note: This won't work directly for SSE - Codex requires STDIO
        ObjectNode config = objectMapper.createObjectNode();
        ObjectNode mcpServers = objectMapper.createObjectNode();

        ObjectNode campaignBuilder = objectMapper.createObjectNode();
        campaignBuilder.put("url", getMcpServerUrl());

        mcpServers.set(mcpServerName, campaignBuilder);

        // Add all enabled external MCP servers (Codex supports STDIO natively)
        addExternalServersToCodexConfig(mcpServers);

        config.set("mcpServers", mcpServers);

        String configJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        Files.writeString(codexMcpConfigPath, configJson);

        log.debug("Generated Codex MCP config: {}", configJson);
        log.warn("Note: Codex does not support SSE transport natively. Use mcp-proxy for SSE servers.");
    }

    /**
     * Add external MCP servers to the Codex config format.
     * Codex uses: { "command": "...", "args": [...], "env": {...} } for STDIO servers
     * (Same format as Claude)
     */
    private void addExternalServersToCodexConfig(ObjectNode mcpServers) {
        List<ExternalMcpServerConfig> externalServers = externalMcpServerManager.listServers();

        for (ExternalMcpServerConfig server : externalServers) {
            if (!server.isEnabled()) {
                log.debug("Skipping disabled external MCP server for Codex: {}", server.getId());
                continue;
            }

            ObjectNode serverNode = objectMapper.createObjectNode();
            serverNode.put("command", server.getCommand());

            // Add args array
            if (server.getArgs() != null && !server.getArgs().isEmpty()) {
                ArrayNode argsArray = objectMapper.createArrayNode();
                for (String arg : server.getArgs()) {
                    argsArray.add(arg);
                }
                serverNode.set("args", argsArray);
            }

            // Add env object
            if (server.getEnv() != null && !server.getEnv().isEmpty()) {
                ObjectNode envNode = objectMapper.createObjectNode();
                for (Map.Entry<String, String> entry : server.getEnv().entrySet()) {
                    envNode.put(entry.getKey(), entry.getValue());
                }
                serverNode.set("env", envNode);
            }

            mcpServers.set(server.getId(), serverNode);
            log.debug("Added external MCP server to Codex config: {}", server.getId());
        }
    }

    /**
     * Generate Gemini MCP configuration file for documentation/reference purposes.
     * NOTE: Gemini CLI does NOT support --mcp-config flag - MCP servers must be
     * registered via `gemini mcp add` command instead.
     *
     * Config format: { "mcpServers": { "name": { "transport": { "type": "sse", "url": "..." } } } }
     *
     * This method also includes all enabled external MCP servers from ExternalMcpServerManager.
     */
    private void generateGeminiMcpConfig() throws IOException {
        ObjectNode config = objectMapper.createObjectNode();
        ObjectNode mcpServers = objectMapper.createObjectNode();

        // Gemini uses nested transport object
        ObjectNode campaignBuilder = objectMapper.createObjectNode();
        ObjectNode transport = objectMapper.createObjectNode();
        transport.put("type", "sse");
        transport.put("url", getMcpServerUrl());
        campaignBuilder.set("transport", transport);

        mcpServers.set(mcpServerName, campaignBuilder);

        // Add all enabled external MCP servers
        addExternalServersToGeminiConfig(mcpServers);

        config.set("mcpServers", mcpServers);

        String configJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        Files.writeString(geminiMcpConfigPath, configJson);

        log.debug("Generated Gemini MCP config: {}", configJson);
    }

    /**
     * Add external MCP servers to the Gemini config format.
     * Gemini uses: { "transport": { "type": "stdio", "command": "...", "args": [...], "env": {...} } }
     */
    private void addExternalServersToGeminiConfig(ObjectNode mcpServers) {
        List<ExternalMcpServerConfig> externalServers = externalMcpServerManager.listServers();

        for (ExternalMcpServerConfig server : externalServers) {
            if (!server.isEnabled()) {
                log.debug("Skipping disabled external MCP server for Gemini: {}", server.getId());
                continue;
            }

            ObjectNode serverNode = objectMapper.createObjectNode();
            ObjectNode transport = objectMapper.createObjectNode();

            transport.put("type", "stdio");
            transport.put("command", server.getCommand());

            // Add args array
            if (server.getArgs() != null && !server.getArgs().isEmpty()) {
                ArrayNode argsArray = objectMapper.createArrayNode();
                for (String arg : server.getArgs()) {
                    argsArray.add(arg);
                }
                transport.set("args", argsArray);
            }

            // Add env object
            if (server.getEnv() != null && !server.getEnv().isEmpty()) {
                ObjectNode envNode = objectMapper.createObjectNode();
                for (Map.Entry<String, String> entry : server.getEnv().entrySet()) {
                    envNode.put(entry.getKey(), entry.getValue());
                }
                transport.set("env", envNode);
            }

            serverNode.set("transport", transport);
            mcpServers.set(server.getId(), serverNode);
            log.debug("Added external MCP server to Gemini config: {}", server.getId());
        }
    }

    /**
     * Get a preview of the full MCP configuration that would be injected for a specific agent.
     * This includes both the Campaign Builder SSE server and all enabled external servers.
     *
     * @param agentType The agent type: "claude", "codex", or "gemini"
     * @return JSON string representing the full MCP config
     */
    public String getFullConfigPreview(String agentType) {
        long startTime = System.currentTimeMillis();
        log.debug("Starting getFullConfigPreview for agent: {}", agentType);

        if (agentType == null) {
            agentType = "claude";
        }

        String lowerType = agentType.toLowerCase();

        String result = switch (lowerType) {
            case "claude" -> generateClaudeConfigPreview();
            case "codex" -> generateCodexConfigPreview();
            case "gemini" -> generateGeminiConfigPreview();
            default -> generateClaudeConfigPreview();
        };

        long endTime = System.currentTimeMillis();
        log.debug("Completed getFullConfigPreview for {} in {} ms", agentType, (endTime - startTime));
        return result;
    }

    /**
     * Generate Claude config preview as JSON string.
     */
    private String generateClaudeConfigPreview() {
        long startTime = System.currentTimeMillis();
        try {
            ObjectNode config = objectMapper.createObjectNode();
            ObjectNode mcpServers = objectMapper.createObjectNode();

            // Campaign Builder MCP server
            ObjectNode campaignBuilder = objectMapper.createObjectNode();
            campaignBuilder.put("type", "sse");
            String url = getMcpServerUrl();
            campaignBuilder.put("url", url != null ? url : "http://localhost:<port>/mcp/sse");

            mcpServers.set(mcpServerName, campaignBuilder);

            // Add external servers
            long extStartTime = System.currentTimeMillis();
            addExternalServersToClaudeConfig(mcpServers);
            log.debug("addExternalServersToClaudeConfig took {} ms", System.currentTimeMillis() - extStartTime);

            config.set("mcpServers", mcpServers);

            String result = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
            log.debug("generateClaudeConfigPreview total time: {} ms", System.currentTimeMillis() - startTime);
            return result;
        } catch (Exception e) {
            log.error("Failed to generate Claude config preview", e);
            return "{ \"error\": \"Failed to generate preview\" }";
        }
    }

    /**
     * Generate Codex config preview as JSON string.
     */
    private String generateCodexConfigPreview() {
        try {
            ObjectNode config = objectMapper.createObjectNode();
            ObjectNode mcpServers = objectMapper.createObjectNode();

            // Campaign Builder MCP server
            ObjectNode campaignBuilder = objectMapper.createObjectNode();
            String url = getMcpServerUrl();
            campaignBuilder.put("url", url != null ? url : "http://localhost:<port>/mcp/sse");

            mcpServers.set(mcpServerName, campaignBuilder);

            // Add external servers
            addExternalServersToCodexConfig(mcpServers);

            config.set("mcpServers", mcpServers);

            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        } catch (Exception e) {
            log.error("Failed to generate Codex config preview", e);
            return "{ \"error\": \"Failed to generate preview\" }";
        }
    }

    /**
     * Generate Gemini config preview as JSON string.
     */
    private String generateGeminiConfigPreview() {
        try {
            ObjectNode config = objectMapper.createObjectNode();
            ObjectNode mcpServers = objectMapper.createObjectNode();

            // Campaign Builder MCP server (Gemini uses nested transport)
            ObjectNode campaignBuilder = objectMapper.createObjectNode();
            ObjectNode transport = objectMapper.createObjectNode();
            transport.put("type", "sse");
            String url = getMcpServerUrl();
            transport.put("url", url != null ? url : "http://localhost:<port>/mcp/sse");
            campaignBuilder.set("transport", transport);

            mcpServers.set(mcpServerName, campaignBuilder);

            // Add external servers
            addExternalServersToGeminiConfig(mcpServers);

            config.set("mcpServers", mcpServers);

            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        } catch (Exception e) {
            log.error("Failed to generate Gemini config preview", e);
            return "{ \"error\": \"Failed to generate preview\" }";
        }
    }

    /**
     * Get info about the Campaign Builder MCP server configuration.
     */
    public CampaignMcpServerInfo getCampaignServerInfo() {
        return new CampaignMcpServerInfo(
                mcpServerName,
                getMcpServerUrl(),
                mcpSseEndpoint,
                actualServerPort,
                mcpEnabled,
                configInitialized
        );
    }

    /**
     * Info record for the Campaign Builder MCP server.
     */
    public record CampaignMcpServerInfo(
            String name,
            String url,
            String sseEndpoint,
            int port,
            boolean enabled,
            boolean initialized
    ) {}

    /**
     * Get the full MCP server URL using the actual running port.
     * Returns null if the server hasn't started yet.
     */
    public String getMcpServerUrl() {
        if (actualServerPort <= 0) {
            log.warn("Server port not yet determined - server may not have started");
            return null;
        }
        return String.format("http://localhost:%d%s", actualServerPort, mcpSseEndpoint);
    }

    /**
     * Get the actual running server port.
     * Returns -1 if not yet determined.
     */
    public int getActualServerPort() {
        return actualServerPort;
    }

    /**
     * Get additional CLI arguments for Claude to enable MCP server access
     */
    public List<String> getClaudeArgs() {
        List<String> args = new ArrayList<>();

        if (!configInitialized || !mcpEnabled || !autoConfigEnabled) {
            return args;
        }

        // Use --mcp-config to point to our generated config file
        args.add("--mcp-config");
        args.add(claudeMcpConfigPath.toString());

        return args;
    }

    /**
     * Get additional CLI arguments for Codex to enable MCP server access.
     * Note: Codex does NOT support SSE transport natively - only STDIO.
     * For SSE servers like Campaign Builder, users need to use mcp-proxy as a bridge.
     * We return empty args since direct SSE config won't work.
     */
    public List<String> getCodexArgs() {
        List<String> args = new ArrayList<>();

        if (!configInitialized || !mcpEnabled || !autoConfigEnabled) {
            return args;
        }

        // Codex does NOT support SSE transport natively
        // It only supports STDIO-based MCP servers
        // Users would need to use mcp-proxy to bridge SSE to STDIO
        // For now, we log a warning and return empty args
        log.debug("Codex does not support SSE MCP servers natively. Config file at: {}", codexMcpConfigPath);

        return args;
    }

    /**
     * Get additional CLI arguments for Gemini to enable MCP server access.
     *
     * NOTE: Gemini CLI does NOT support --mcp-config as a command line flag.
     * MCP servers must be pre-registered using `gemini mcp add` command.
     * This method returns empty args. Use ensureMcpServerRegistered("gemini")
     * before executing Gemini agents to ensure the MCP server is registered.
     */
    public List<String> getGeminiArgs() {
        // Gemini CLI does NOT support --mcp-config flag
        // MCP servers must be registered via `gemini mcp add` command
        // See registerMcpServerWithAgent("gemini") and ensureMcpServerRegistered("gemini")
        log.debug("Gemini does not support --mcp-config flag. Use ensureMcpServerRegistered('gemini') to register MCP server.");
        return new ArrayList<>();
    }

    /**
     * Get MCP-related arguments for any supported agent
     */
    public List<String> getArgsForAgent(String agentName) {
        if (agentName == null) {
            return new ArrayList<>();
        }

        String lowerName = agentName.toLowerCase();

        return switch (lowerName) {
            case "claude" -> getClaudeArgs();
            case "codex" -> getCodexArgs();
            case "gemini" -> getGeminiArgs();
            default -> new ArrayList<>();
        };
    }

    /**
     * Check if MCP auto-configuration is available.
     * Returns true only when the server has started and the config has been generated
     * with the actual running port.
     */
    public boolean isConfigured() {
        return configInitialized && mcpEnabled && autoConfigEnabled && actualServerPort > 0;
    }

    /**
     * Get environment variables needed for MCP server access
     */
    public Map<String, String> getMcpEnvironment() {
        // Currently no additional env vars needed
        // Could add authentication tokens here if needed
        return Map.of();
    }

    /**
     * Register the MCP server with a CLI agent.
     * This runs the appropriate 'mcp add' command for the agent.
     *
     * @param agentName The agent to register with (claude, codex, gemini)
     * @return true if registration succeeded
     */
    public boolean registerMcpServerWithAgent(String agentName) {
        if (!mcpEnabled || !autoConfigEnabled) {
            return false;
        }

        String mcpUrl = getMcpServerUrl();
        if (mcpUrl == null) {
            log.warn("Cannot register MCP server - server port not yet determined");
            return false;
        }

        String lowerName = agentName.toLowerCase();
        List<String> command = new ArrayList<>();

        switch (lowerName) {
            case "claude" -> {
                command.add("claude");
                command.add("mcp");
                command.add("add");
                command.add("--transport");
                command.add("sse");
                command.add("--scope");
                command.add("local");
                command.add(mcpServerName);
                command.add(mcpUrl);
            }
            case "codex" -> {
                command.add("codex");
                command.add("mcp");
                command.add("add");
                command.add("--url");
                command.add(mcpUrl);
                command.add(mcpServerName);
            }
            case "gemini" -> {
                command.add("gemini");
                command.add("mcp");
                command.add("add");
                command.add("--transport");
                command.add("sse");
                command.add("--scope");
                command.add("project");
                command.add(mcpServerName);
                command.add(mcpUrl);
            }
            default -> {
                log.warn("Unknown agent type for MCP registration: {}", agentName);
                return false;
            }
        }

        try {
            log.info("Registering MCP server with {}: {}", agentName, String.join(" ", command));
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            int exitCode = process.waitFor();
            if (exitCode == 0) {
                log.info("Successfully registered MCP server with {}", agentName);
                return true;
            } else {
                log.warn("Failed to register MCP server with {} (exit code: {})", agentName, exitCode);
                return false;
            }
        } catch (Exception e) {
            log.error("Error registering MCP server with {}", agentName, e);
            return false;
        }
    }

    /**
     * Check if the MCP server is already registered with an agent
     */
    public boolean isMcpServerRegistered(String agentName) {
        String lowerName = agentName.toLowerCase();
        List<String> command = new ArrayList<>();

        switch (lowerName) {
            case "claude" -> {
                command.add("claude");
                command.add("mcp");
                command.add("get");
                command.add(mcpServerName);
            }
            case "codex" -> {
                command.add("codex");
                command.add("mcp");
                command.add("get");
                command.add(mcpServerName);
            }
            case "gemini" -> {
                command.add("gemini");
                command.add("mcp");
                command.add("list");
            }
            default -> {
                return false;
            }
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            int exitCode = process.waitFor();

            if ("gemini".equals(lowerName)) {
                // For Gemini, we need to check if our server name is in the output
                String output = new String(process.getInputStream().readAllBytes());
                return output.contains(mcpServerName);
            }

            return exitCode == 0;
        } catch (Exception e) {
            log.debug("Error checking MCP registration with {}: {}", agentName, e.getMessage());
            return false;
        }
    }

    /**
     * Ensure MCP server is registered with the agent, registering if needed
     */
    public void ensureMcpServerRegistered(String agentName) {
        if (!mcpEnabled || !autoConfigEnabled) {
            return;
        }

        if (!isMcpServerRegistered(agentName)) {
            log.info("MCP server not registered with {}, registering now...", agentName);
            registerMcpServerWithAgent(agentName);
        } else {
            log.debug("MCP server already registered with {}", agentName);
        }
    }
}
