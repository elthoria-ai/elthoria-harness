package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ExternalMcpServerPort;
import ai.elthoria.mcp.ExternalMcpServerConfig;
import ai.elthoria.mcp.ExternalMcpServerConfig.ServerStatus;
import ai.elthoria.mcp.UnifiedMcpConfig;
import ai.elthoria.mcp.ExternalMcpServerManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps the legacy external MCP server manager
 * behind the reusable application boundary.
 */
@Service
@RequiredArgsConstructor
public class ExternalMcpServerAdapter implements ExternalMcpServerPort {

    private final ExternalMcpServerManager serverManager;

    @Override
    public void loadConfig() {
        serverManager.loadConfig();
    }

    @Override
    public void saveConfig() {
        serverManager.saveConfig();
    }

    @Override
    public List<ExternalMcpServerConfig> listServers() {
        return serverManager.listServers();
    }

    @Override
    public Optional<ExternalMcpServerConfig> getServer(String id) {
        return serverManager.getServer(id);
    }

    @Override
    public ExternalMcpServerConfig addServer(String id, ExternalMcpServerConfig serverConfig) {
        return serverManager.addServer(id, serverConfig);
    }

    @Override
    public ExternalMcpServerConfig updateServer(String id, ExternalMcpServerConfig serverConfig) {
        return serverManager.updateServer(id, serverConfig);
    }

    @Override
    public void deleteServer(String id) {
        serverManager.deleteServer(id);
    }

    @Override
    public ExternalMcpServerConfig startServer(String id) {
        return serverManager.startServer(id);
    }

    @Override
    public ExternalMcpServerConfig stopServer(String id) {
        return serverManager.stopServer(id);
    }

    @Override
    public ExternalMcpServerConfig restartServer(String id) {
        return serverManager.restartServer(id);
    }

    @Override
    public ServerStatus getServerStatus(String id) {
        return serverManager.getServerStatus(id);
    }

    @Override
    public UnifiedMcpConfig importConfig(String json) {
        return serverManager.importConfig(json);
    }

    @Override
    public String exportConfig() {
        return serverManager.exportConfig();
    }

    @Override
    public UnifiedMcpConfig replaceConfig(String json) {
        return serverManager.replaceConfig(json);
    }

    @Override
    public List<String> validateConfig(String json) {
        return serverManager.validateConfig(json);
    }

    @Override
    public UnifiedMcpConfig getConfig() {
        return serverManager.getConfig();
    }

    @Override
    public String getConfigDirectory() {
        return serverManager.getConfigDirectory();
    }
}
