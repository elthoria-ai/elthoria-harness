package ai.elthoria.mcp.spi;

import io.modelcontextprotocol.server.McpServerFeatures;

import java.util.List;

/**
 * SPI for hosts to contribute MCP prompts to the core runtime.
 */
public interface McpPromptProvider {

    /**
     * @return the prompt specifications contributed by this provider (may be empty)
     */
    List<McpServerFeatures.SyncPromptSpecification> getPromptSpecifications();
}
