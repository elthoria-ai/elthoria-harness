package ai.elthoria.mcp.spi;

import io.modelcontextprotocol.server.McpServerFeatures;

import java.util.List;

/**
 * SPI for hosts to contribute MCP resources to the core runtime.
 */
public interface McpResourceProvider {

    /**
     * @return the resource specifications contributed by this provider (may be empty)
     */
    List<McpServerFeatures.SyncResourceSpecification> getResourceSpecifications();
}
