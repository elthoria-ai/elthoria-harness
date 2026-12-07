package ai.elthoria.application.port;

import ai.elthoria.mcp.ExternalMcpServerConfig;
import ai.elthoria.mcp.ExternalMcpServerConfig.ServerStatus;
import ai.elthoria.mcp.UnifiedMcpConfig;

import java.util.List;
import java.util.Optional;

/**
 * Provider-neutral application boundary for external MCP server configuration
 * and lifecycle management.
 *
 * <p>The legacy MCP configuration models remain on this compatibility port while
 * they are extracted into versioned integration contracts.</p>
 */
public interface ExternalMcpServerPort {

    void loadConfig();

    void saveConfig();

    List<ExternalMcpServerConfig> listServers();

    Optional<ExternalMcpServerConfig> getServer(String id);

    ExternalMcpServerConfig addServer(String id, ExternalMcpServerConfig serverConfig);

    ExternalMcpServerConfig updateServer(String id, ExternalMcpServerConfig serverConfig);

    void deleteServer(String id);

    ExternalMcpServerConfig startServer(String id);

    ExternalMcpServerConfig stopServer(String id);

    ExternalMcpServerConfig restartServer(String id);

    ServerStatus getServerStatus(String id);

    UnifiedMcpConfig importConfig(String json);

    String exportConfig();

    UnifiedMcpConfig replaceConfig(String json);

    List<String> validateConfig(String json);

    UnifiedMcpConfig getConfig();

    String getConfigDirectory();
}
