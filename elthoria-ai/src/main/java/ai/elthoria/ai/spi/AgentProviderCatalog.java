package ai.elthoria.ai.spi;

import ai.elthoria.models.AgentProvider;

import java.util.List;
import java.util.Optional;

/**
 * Host-supplied catalog used by reusable agent selection and limit policies.
 */
public interface AgentProviderCatalog {

    List<AgentProvider> getAllProviders();

    Optional<AgentProvider> getProvider(String name);
}
