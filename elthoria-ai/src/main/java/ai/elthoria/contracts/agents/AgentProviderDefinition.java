package ai.elthoria.contracts.agents;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * Provider-neutral description of an agent integration.
 *
 * <p>The contract is deliberately independent of the persisted provider entity so
 * Play, Studio, and other development-platform clients can discover and configure
 * agent integrations without coupling to JPA.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentProviderDefinition(
        Long id,
        String name,
        String displayName,
        String description,
        String command,
        String skipPermissionsFlag,
        Boolean skipPermissions,
        List<String> args,
        Map<String, String> environment,
        String documentationPage,
        Boolean available,
        Boolean isDefault,
        Long processTimeoutMs,
        Long sseTimeoutMs,
        Long responseTimeoutMs
) {
}
