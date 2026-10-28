package ai.elthoria.application.port;

import ai.elthoria.contracts.mcp.McpToolDefinition;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Application boundary for discovering MCP tools and composing agent injections.
 */
public interface McpToolCatalogPort {

    int totalToolCount();

    String documentation(String mode);

    String documentationForCategories(List<String> categories);

    String injectionPrefix(String mode);

    Set<String> availableCategories();

    Map<String, Integer> toolCountByCategory();

    List<McpToolDefinition> search(String query);

    Optional<McpToolDefinition> tool(String name);
}
