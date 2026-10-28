package ai.elthoria.mcp;

import ai.elthoria.mcp.spi.McpPromptProvider;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry that aggregates every {@link McpPromptProvider} bean in the
 * application context and registers their prompt specifications with the
 * MCP server.
 */
@Component
public class McpPromptRegistry {

    private final ObjectProvider<McpPromptProvider> promptProviders;

    @Autowired
    public McpPromptRegistry(ObjectProvider<McpPromptProvider> promptProviders) {
        this.promptProviders = promptProviders;
    }

    /**
     * Register all prompts contributed by {@link McpPromptProvider} beans.
     */
    public void registerPrompts(McpSyncServer server) {
        registerPrompts(server, promptProviders.orderedStream().toList());
    }

    public int registerPrompts(McpSyncServer server, Iterable<McpPromptProvider> providers) {
        List<McpServerFeatures.SyncPromptSpecification> allPrompts =
                aggregateSpecifications(providers);
        for (McpServerFeatures.SyncPromptSpecification promptSpec : allPrompts) {
            server.addPrompt(promptSpec);
        }
        return allPrompts.size();
    }

    public List<McpServerFeatures.SyncPromptSpecification> aggregateSpecifications(
            Iterable<McpPromptProvider> providers) {
        List<McpServerFeatures.SyncPromptSpecification> allPrompts = new ArrayList<>();
        for (McpPromptProvider provider : providers) {
            List<McpServerFeatures.SyncPromptSpecification> specs =
                    provider.getPromptSpecifications();
            if (specs != null && !specs.isEmpty()) {
                allPrompts.addAll(specs);
            }
        }
        return allPrompts;
    }
}
