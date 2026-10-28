package ai.elthoria.contracts.agents;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Provider-neutral snapshot of a CLI agent process.
 */
public record AgentProcessStatus(
        String id,
        String agentName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String state,
        Long pid,
        String command,
        List<String> commandArgs,
        int exitCode,
        String errorMessage,
        int linesReceived,
        int chunksStreamed,
        long bytesReceived,
        List<String> modifiedFiles,
        List<String> recentOutput,
        Map<String, Object> metadata,
        long durationMs,
        boolean active
) {
}
