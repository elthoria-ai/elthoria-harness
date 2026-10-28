package ai.elthoria.contracts.agents;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Provider-neutral structured event emitted while an agent is running.
 *
 * <p>Tool inputs and results remain opaque values so providers can preserve their
 * native JSON shape without leaking a parser implementation through the port.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentExecutionEvent(
        String type,
        String textContent,
        boolean result,
        boolean error,
        Integer durationMs,
        Double costUsd,
        Integer numTurns,
        String toolName,
        Object toolInput,
        String toolUseId,
        Object toolResultContent,
        Integer inputTokens,
        Integer outputTokens,
        Integer totalTokens
) {
}
