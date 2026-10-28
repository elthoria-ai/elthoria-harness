package ai.elthoria.application.port;

import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.agents.AgentTimeouts;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for discovering and configuring external agent integrations.
 */
public interface AgentRegistryPort {

    List<AgentProviderDefinition> all();

    List<AgentProviderDefinition> available();

    Optional<AgentProviderDefinition> defaultProvider();

    Optional<AgentProviderDefinition> provider(String name);

    void setDefault(String name);

    List<AgentProviderDefinition> refresh();

    Optional<AgentProviderDefinition> update(String name, AgentProviderDefinition update);

    Optional<AgentProviderDefinition> updateTimeouts(String name, AgentTimeouts timeouts);

    Optional<AgentTimeouts> timeouts(String name);
}
