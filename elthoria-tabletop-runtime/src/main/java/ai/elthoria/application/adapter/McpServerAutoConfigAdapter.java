package ai.elthoria.application.adapter;

import ai.elthoria.application.port.McpServerAutoConfigPort;
import ai.elthoria.services.agent.McpServerAutoConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Compatibility adapter that maps the legacy MCP auto-configuration service
 * into provider-neutral agent integration capabilities.
 */
@Service
@RequiredArgsConstructor
public class McpServerAutoConfigAdapter implements McpServerAutoConfigPort {

    private final McpServerAutoConfigService autoConfigService;

    @Override
    public String getFullConfigPreview(String agentType) {
        return autoConfigService.getFullConfigPreview(agentType);
    }

    @Override
    public CampaignMcpServerInfo getCampaignServerInfo() {
        McpServerAutoConfigService.CampaignMcpServerInfo info =
                autoConfigService.getCampaignServerInfo();
        return new CampaignMcpServerInfo(
                info.name(),
                info.url(),
                info.sseEndpoint(),
                info.port(),
                info.enabled(),
                info.initialized()
        );
    }

    @Override
    public String getMcpServerUrl() {
        return autoConfigService.getMcpServerUrl();
    }

    @Override
    public int getActualServerPort() {
        return autoConfigService.getActualServerPort();
    }

    @Override
    public List<String> getClaudeArgs() {
        return autoConfigService.getClaudeArgs();
    }

    @Override
    public List<String> getCodexArgs() {
        return autoConfigService.getCodexArgs();
    }

    @Override
    public List<String> getGeminiArgs() {
        return autoConfigService.getGeminiArgs();
    }

    @Override
    public List<String> getArgsForAgent(String agentName) {
        return autoConfigService.getArgsForAgent(agentName);
    }

    @Override
    public boolean isConfigured() {
        return autoConfigService.isConfigured();
    }

    @Override
    public Map<String, String> getMcpEnvironment() {
        return autoConfigService.getMcpEnvironment();
    }

    @Override
    public boolean registerMcpServerWithAgent(String agentName) {
        return autoConfigService.registerMcpServerWithAgent(agentName);
    }

    @Override
    public boolean isMcpServerRegistered(String agentName) {
        return autoConfigService.isMcpServerRegistered(agentName);
    }

    @Override
    public void ensureMcpServerRegistered(String agentName) {
        autoConfigService.ensureMcpServerRegistered(agentName);
    }
}
