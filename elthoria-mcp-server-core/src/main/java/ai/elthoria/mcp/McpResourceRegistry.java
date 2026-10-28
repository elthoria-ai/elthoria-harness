package ai.elthoria.mcp;

import ai.elthoria.mcp.spi.McpResourceProvider;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry that aggregates every {@link McpResourceProvider} bean in the
 * application context and registers their resource specifications with the
 * MCP server.
 */
@Component
public class McpResourceRegistry {

    private final ObjectProvider<McpResourceProvider> resourceProviders;

    @Autowired
    public McpResourceRegistry(ObjectProvider<McpResourceProvider> resourceProviders) {
        this.resourceProviders = resourceProviders;
    }

    /**
     * Register all resources contributed by {@link McpResourceProvider} beans.
     */
    public void registerResources(McpSyncServer server) {
        registerResources(server, resourceProviders.orderedStream().toList());
    }

    public int registerResources(McpSyncServer server, Iterable<McpResourceProvider> providers) {
        List<McpServerFeatures.SyncResourceSpecification> allResources =
                aggregateSpecifications(providers);
        for (McpServerFeatures.SyncResourceSpecification resourceSpec : allResources) {
            server.addResource(resourceSpec);
        }
        return allResources.size();
    }

    public List<McpServerFeatures.SyncResourceSpecification> aggregateSpecifications(
            Iterable<McpResourceProvider> providers) {
        List<McpServerFeatures.SyncResourceSpecification> allResources = new ArrayList<>();
        for (McpResourceProvider provider : providers) {
            List<McpServerFeatures.SyncResourceSpecification> specs =
                    provider.getResourceSpecifications();
            if (specs != null && !specs.isEmpty()) {
                allResources.addAll(specs);
            }
        }
        return allResources;
    }
}
