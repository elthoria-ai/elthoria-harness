package ai.elthoria.contracts.agents;

/**
 * Millisecond timeout settings for an agent integration.
 *
 * <p>Nullable values are intentional: update requests can change one timeout
 * without overwriting the other settings.</p>
 */
public record AgentTimeouts(
        Long processTimeoutMs,
        Long sseTimeoutMs,
        Long responseTimeoutMs
) {
}
