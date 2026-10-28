package ai.elthoria.contracts.mcp;

/**
 * Provider-neutral description of an MCP tool exposed to Play, Studio, or an agent.
 *
 * @param name tool identifier
 * @param description human-readable tool description
 * @param schema transport-neutral schema payload supplied by the MCP adapter
 */
public record McpToolDefinition(
        String name,
        String description,
        Object schema
) {
}
