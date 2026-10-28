package ai.elthoria.ai.spi;

import java.util.List;

/**
 * Host-supplied MCP launch configuration for CLI agents.
 */
public interface AgentMcpConfiguration {

    boolean isConfigured();

    void ensureMcpServerRegistered(String agentName);

    List<String> getArgsForAgent(String agentName);
}
