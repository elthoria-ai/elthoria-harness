package ai.elthoria.contracts.agents;

/**
 * Provider-neutral rate-limit status for an agent integration.
 */
public record AgentLimitStatus(
        String agentName,
        boolean blocked,
        String message,
        String resetTime,
        Long minutesUntilReset
) {
}
