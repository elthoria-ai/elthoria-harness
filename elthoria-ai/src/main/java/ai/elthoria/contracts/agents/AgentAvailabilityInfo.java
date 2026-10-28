package ai.elthoria.contracts.agents;

/**
 * Provider-neutral availability projection for an agent integration.
 */
public record AgentAvailabilityInfo(
        String name,
        String displayName,
        boolean available,
        String blockReason
) {
}
