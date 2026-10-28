package ai.elthoria.contracts.agents;

import java.time.LocalDateTime;

/**
 * Provider-neutral summary of agent process activity.
 */
public record AgentDiagnosticSummary(
        boolean hasActiveProcess,
        String activeProcessId,
        String activeAgentName,
        String activeProcessState,
        long activeProcessDurationMs,
        int activeProcessLinesReceived,
        int recentProcessCount,
        int failedProcessCount,
        LocalDateTime lastProcessTime,
        String lastError
) {
}
