package ai.elthoria.contracts.agents;

import java.util.List;

/**
 * Provider-neutral result of selecting an agent, including fallback details.
 */
public record AgentSelectionResult(
        AgentProviderDefinition agent,
        boolean fallbackUsed,
        String requestedAgent,
        List<String> unavailableAgents
) {
}
