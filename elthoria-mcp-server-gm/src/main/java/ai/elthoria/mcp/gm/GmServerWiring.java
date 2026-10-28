package ai.elthoria.mcp.gm;

import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.ChatMessageHistoryPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.campaign.turn.CampaignTurnService;
import ai.elthoria.mcp.spi.McpToolProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the AI GM tool library into the standalone server. All ports resolve
 * from the full Campaign Builder context; the GM store is in-memory by default
 * (one binding map per server process).
 */
@Configuration
public class GmServerWiring {

    @Bean
    public GmSessionStore gmSessionStore() {
        return new InMemoryGmSessionStore();
    }

    @Bean
    public GmTurnRunner gmTurnRunner(CampaignTurnService turnService,
                                     ChatMessageHistoryPort historyPort,
                                     ChatSessionPreferencesPort preferencesPort) {
        return new GmTurnRunner(turnService, historyPort, preferencesPort);
    }

    @Bean
    public McpToolProvider gmMcpTools(ObjectMapper objectMapper,
                                      ChatSessionLifecyclePort sessions,
                                      AgentRegistryPort agentRegistry,
                                      GmSessionStore sessionStore,
                                      GmTurnRunner turnRunner) {
        return new GmMcpTools(objectMapper, sessions, agentRegistry, sessionStore, turnRunner);
    }

    /**
     * The fetchable GM playbook: lets an MCP-acting-as-GM harness load the
     * manual and quickstart prompts through the protocol itself.
     */
    @Bean
    public GmManualPromptProvider gmManualPromptProvider() {
        return new GmManualPromptProvider();
    }
}
