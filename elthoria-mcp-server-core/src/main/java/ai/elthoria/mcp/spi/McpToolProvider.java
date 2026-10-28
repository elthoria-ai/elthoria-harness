package ai.elthoria.mcp.spi;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;

import java.util.List;

/**
 * SPI for hosts to contribute MCP tools to the core runtime.
 *
 * <p>Implement this and expose it as a Spring bean; the core {@code McpToolRegistry}
 * aggregates every provider bean and registers the tools with the server.</p>
 */
public interface McpToolProvider {

    /**
     * @return the tool specifications contributed by this provider (may be empty)
     */
    List<McpServerFeatures.SyncToolSpecification> getToolSpecifications();

    /**
     * Optional hook allowing a provider to register directly on the server
     * (defaults to no-op; the registry handles {@link #getToolSpecifications()}).
     */
    default void registerTools(McpSyncServer server) {
        // no-op by default
    }
}
