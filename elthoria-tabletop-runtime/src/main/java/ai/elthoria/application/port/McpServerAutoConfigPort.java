package ai.elthoria.application.port;

import java.util.List;
import java.util.Map;

/**
 * Application boundary for agent-facing MCP configuration previews and
 * registration capabilities.
 */
public interface McpServerAutoConfigPort {

    String getFullConfigPreview(String agentType);

    CampaignMcpServerInfo getCampaignServerInfo();

    String getMcpServerUrl();

    int getActualServerPort();

    List<String> getClaudeArgs();

    List<String> getCodexArgs();

    List<String> getGeminiArgs();

    List<String> getArgsForAgent(String agentName);

    boolean isConfigured();

    Map<String, String> getMcpEnvironment();

    boolean registerMcpServerWithAgent(String agentName);

    boolean isMcpServerRegistered(String agentName);

    void ensureMcpServerRegistered(String agentName);

    record CampaignMcpServerInfo(
            String name,
            String url,
            String sseEndpoint,
            int port,
            boolean enabled,
            boolean initialized
    ) {}
}
