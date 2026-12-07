package ai.elthoria.application.adapter;

import ai.elthoria.application.port.McpToolCatalogPort;
import ai.elthoria.contracts.mcp.McpToolDefinition;
import ai.elthoria.services.agent.McpToolInjectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Compatibility adapter that maps the existing MCP injection service into the
 * provider-neutral tool catalog port.
 */
@Service
@RequiredArgsConstructor
public class McpToolCatalogAdapter implements McpToolCatalogPort {

    private final McpToolInjectionService injectionService;

    @Override
    public int totalToolCount() {
        return injectionService.getTotalToolCount();
    }

    @Override
    public String documentation(String mode) {
        return injectionService.getToolDocumentation(mode);
    }

    @Override
    public String documentationForCategories(List<String> categories) {
        return injectionService.getToolDocumentationForCategories(categories);
    }

    @Override
    public String injectionPrefix(String mode) {
        return injectionService.generateInjectionPrefix(mode);
    }

    @Override
    public Set<String> availableCategories() {
        return injectionService.getAvailableCategories();
    }

    @Override
    public Map<String, Integer> toolCountByCategory() {
        return injectionService.getToolCountByCategory();
    }

    @Override
    public List<McpToolDefinition> search(String query) {
        return injectionService.searchTools(query).stream()
                .map(McpToolCatalogAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<McpToolDefinition> tool(String name) {
        return injectionService.getToolByName(name).map(McpToolCatalogAdapter::toContract);
    }

    static McpToolDefinition toContract(McpToolInjectionService.ToolInfo tool) {
        return new McpToolDefinition(tool.name(), tool.description(), tool.schema());
    }
}
