package ai.elthoria.application.adapter;

import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.agents.AgentTimeouts;
import ai.elthoria.models.AgentProvider;
import ai.elthoria.services.agent.AgentRegistryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Compatibility adapter that maps the persisted agent registry into the
 * provider-neutral integration port.
 */
@Component
@RequiredArgsConstructor
public class AgentRegistryAdapter implements AgentRegistryPort {

    private final AgentRegistryService registryService;

    @Override
    public List<AgentProviderDefinition> all() {
        return registryService.getAllProviders().stream()
                .map(AgentRegistryAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public List<AgentProviderDefinition> available() {
        return registryService.getAvailableProviders().stream()
                .map(AgentRegistryAdapter::toContract)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<AgentProviderDefinition> defaultProvider() {
        return Optional.ofNullable(registryService.getDefaultProvider())
                .map(AgentRegistryAdapter::toContract);
    }

    @Override
    public Optional<AgentProviderDefinition> provider(String name) {
        return registryService.getProvider(name).map(AgentRegistryAdapter::toContract);
    }

    @Override
    public void setDefault(String name) {
        registryService.setDefaultProvider(name);
    }

    @Override
    public List<AgentProviderDefinition> refresh() {
        registryService.refreshAvailability();
        return all();
    }

    @Override
    public Optional<AgentProviderDefinition> update(String name, AgentProviderDefinition update) {
        return registryService.updateProvider(name, toEntity(update))
                .map(AgentRegistryAdapter::toContract);
    }

    @Override
    public Optional<AgentProviderDefinition> updateTimeouts(String name, AgentTimeouts timeouts) {
        return registryService.updateTimeouts(
                        name,
                        timeouts.processTimeoutMs(),
                        timeouts.sseTimeoutMs(),
                        timeouts.responseTimeoutMs())
                .map(AgentRegistryAdapter::toContract);
    }

    @Override
    public Optional<AgentTimeouts> timeouts(String name) {
        return registryService.getProvider(name).map(provider -> new AgentTimeouts(
                provider.safeProcessTimeoutMs(),
                provider.safeSseTimeoutMs(),
                provider.safeResponseTimeoutMs()));
    }

    static AgentProviderDefinition toContract(AgentProvider provider) {
        return new AgentProviderDefinition(
                provider.getId(),
                provider.getName(),
                provider.getDisplayName(),
                provider.getDescription(),
                provider.getCommand(),
                provider.getSkipPermissionsFlag(),
                provider.isSkipPermissions(),
                provider.safeArgs(),
                new LinkedHashMap<>(provider.safeEnvironment()),
                provider.getDocumentationPage(),
                provider.isAvailable(),
                provider.isDefault(),
                provider.safeProcessTimeoutMs(),
                provider.safeSseTimeoutMs(),
                provider.safeResponseTimeoutMs());
    }

    static AgentProvider toEntity(AgentProviderDefinition provider) {
        return AgentProvider.builder()
                .id(provider.id())
                .name(provider.name())
                .displayName(provider.displayName())
                .description(provider.description())
                .command(provider.command())
                .skipPermissionsFlag(provider.skipPermissionsFlag())
                .skipPermissions(provider.skipPermissions())
                .args(provider.args() == null ? null : new LinkedHashSet<>(provider.args()))
                .environment(provider.environment() == null ? null : new LinkedHashMap<>(provider.environment()))
                .documentationPage(provider.documentationPage())
                .available(provider.available())
                .isDefault(provider.isDefault())
                .processTimeoutMs(provider.processTimeoutMs())
                .sseTimeoutMs(provider.sseTimeoutMs())
                .responseTimeoutMs(provider.responseTimeoutMs())
                .build();
    }
}
