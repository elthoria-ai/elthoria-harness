package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentProviderCatalog;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.AgentProvider;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Handles agent selection with automatic fallback when an agent is unavailable
 * due to rate limits or other issues. Follows the build-orchestrator pattern.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AgentFallbackService {

    private final AgentProviderCatalog agentRegistry;
    private final AgentLimitService agentLimitService;

    /**
     * Select an agent, with fallback to other available agents if the requested
     * one is unavailable.
     *
     * @param requestedAgent The preferred agent name (can be null for default)
     * @param allowFallback  If true, try other agents when requested is unavailable
     * @return Selected agent result with fallback information
     * @throws NoAgentAvailableException if no agent is available
     */
    public AgentSelectionResult selectAgent(String requestedAgent, boolean allowFallback) {
        List<AgentProvider> orderedAgents = buildPreferredAgentList(requestedAgent);
        List<String> failureMessages = new ArrayList<>();
        boolean fallbackTriggered = false;

        for (AgentProvider candidate : orderedAgents) {
            AgentAvailability availability = evaluateAvailability(candidate);

            if (availability.isAvailable()) {
                if (fallbackTriggered) {
                    log.warn("Fallback activated - using agent '{}' ({})",
                            candidate.getDisplayName(), candidate.getName());
                }

                return new AgentSelectionResult(
                        candidate,
                        fallbackTriggered,
                        requestedAgent,
                        failureMessages
                );
            }

            fallbackTriggered = true;
            String reason = availability.getBlockMessage() != null ?
                    availability.getBlockMessage() : "Unavailable";
            log.warn("Agent '{}' unavailable: {}", candidate.getDisplayName(), reason);
            failureMessages.add(String.format("%s: %s", candidate.getDisplayName(), reason));

            if (!allowFallback) {
                break;
            }
        }

        // No agent available
        String combinedMessage = "No agent available. Tried: " + String.join("; ", failureMessages);
        log.error(combinedMessage);
        throw new NoAgentAvailableException(combinedMessage, failureMessages);
    }

    /**
     * Select the default agent with fallback enabled.
     */
    public AgentSelectionResult selectDefaultAgent() {
        return selectAgent(null, true);
    }

    /**
     * Check if a specific agent is available.
     */
    public boolean isAgentAvailable(String agentName) {
        Optional<AgentProvider> provider = agentRegistry.getProvider(agentName);
        if (provider.isEmpty()) {
            return false;
        }
        return evaluateAvailability(provider.get()).isAvailable();
    }

    /**
     * Get availability status for all agents.
     */
    public List<AgentAvailabilityInfo> getAllAgentAvailability() {
        List<AgentAvailabilityInfo> result = new ArrayList<>();
        for (AgentProvider provider : agentRegistry.getAllProviders()) {
            AgentAvailability availability = evaluateAvailability(provider);
            result.add(new AgentAvailabilityInfo(
                    provider.getName(),
                    provider.getDisplayName(),
                    availability.isAvailable(),
                    availability.getBlockMessage()
            ));
        }
        return result;
    }

    /**
     * Build ordered list of agents to try, with requested agent first.
     */
    private List<AgentProvider> buildPreferredAgentList(String requestedAgent) {
        List<AgentProvider> allAgents = agentRegistry.getAllProviders();
        List<AgentProvider> ordered = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        // Add requested agent first
        if (requestedAgent != null) {
            for (AgentProvider agent : allAgents) {
                if (agent.getName() != null &&
                        agent.getName().equalsIgnoreCase(requestedAgent)) {
                    ordered.add(agent);
                    seen.add(agent.getName().toLowerCase(Locale.ROOT));
                    break;
                }
            }
        }

        // Add remaining agents
        for (AgentProvider agent : allAgents) {
            if (agent.getName() == null) continue;
            String key = agent.getName().toLowerCase(Locale.ROOT);
            if (seen.add(key)) {
                ordered.add(agent);
            }
        }

        return ordered;
    }

    /**
     * Evaluate if an agent is available for use.
     */
    private AgentAvailability evaluateAvailability(AgentProvider provider) {
        if (provider == null || provider.getName() == null) {
            return AgentAvailability.blocked("Unknown agent");
        }

        // Check if CLI is installed/available
        if (!provider.isAvailable()) {
            return AgentAvailability.blocked("CLI not installed or not found");
        }

        // Check rate limits
        String agentName = provider.getName().toLowerCase(Locale.ROOT);
        if (agentLimitService.shouldBlockAgent(agentName)) {
            AgentLimitService.AgentLimitStatus status = agentLimitService.getStatus(agentName);
            String message = String.format(
                    "%s limit reached. Resets at: %s (%s minutes remaining)",
                    provider.getDisplayName(),
                    status.getResetTime() != null ? status.getResetTime() : "unknown",
                    status.getMinutesUntilReset() != null ? status.getMinutesUntilReset() : "unknown"
            );
            return AgentAvailability.blocked(message);
        }

        return AgentAvailability.available();
    }

    /**
     * Result of agent selection.
     */
    @Getter
    public static class AgentSelectionResult {
        private final AgentProvider agent;
        private final boolean fallbackUsed;
        private final String requestedAgent;
        private final List<String> unavailableAgents;

        public AgentSelectionResult(AgentProvider agent, boolean fallbackUsed,
                                    String requestedAgent, List<String> unavailableAgents) {
            this.agent = agent;
            this.fallbackUsed = fallbackUsed;
            this.requestedAgent = requestedAgent;
            this.unavailableAgents = unavailableAgents != null ? unavailableAgents : new ArrayList<>();
        }
    }

    /**
     * Agent availability info for API responses.
     */
    @Getter
    public static class AgentAvailabilityInfo {
        private final String name;
        private final String displayName;
        private final boolean available;
        private final String blockReason;

        public AgentAvailabilityInfo(String name, String displayName, boolean available, String blockReason) {
            this.name = name;
            this.displayName = displayName;
            this.available = available;
            this.blockReason = blockReason;
        }
    }

    /**
     * Internal availability state.
     */
    private static class AgentAvailability {
        private final boolean available;
        private final String blockMessage;

        private AgentAvailability(boolean available, String blockMessage) {
            this.available = available;
            this.blockMessage = blockMessage;
        }

        static AgentAvailability available() {
            return new AgentAvailability(true, null);
        }

        static AgentAvailability blocked(String message) {
            return new AgentAvailability(false, message);
        }

        boolean isAvailable() {
            return available;
        }

        String getBlockMessage() {
            return blockMessage;
        }
    }

    /**
     * Exception thrown when no agent is available.
     */
    public static class NoAgentAvailableException extends RuntimeException {
        @Getter
        private final List<String> triedAgents;

        public NoAgentAvailableException(String message, List<String> triedAgents) {
            super(message);
            this.triedAgents = triedAgents;
        }
    }
}
