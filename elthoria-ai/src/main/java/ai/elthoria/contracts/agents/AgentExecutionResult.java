package ai.elthoria.contracts.agents;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Provider-neutral outcome of one agent execution.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentExecutionResult(
        String content,
        int tokenCount,
        long latencyMs,
        boolean success,
        String error,
        boolean rateLimitDetected,
        String rateLimitMessage,
        List<String> modifiedFiles,
        Integer durationMs,
        Double costUsd,
        Integer numTurns,
        String processId
) {
    public AgentExecutionResult {
        modifiedFiles = modifiedFiles == null ? List.of() : List.copyOf(modifiedFiles);
    }
}
