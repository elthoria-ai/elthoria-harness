package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Provider-neutral paginated message projection retaining usage metadata used by
 * the history viewport.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatMessagePageEntry(
        Long id,
        String role,
        String content,
        LocalDateTime timestamp,
        Integer tokenCount,
        Integer promptTokenCount,
        Integer completionTokenCount,
        Integer totalTokenCount,
        Integer mcpToolOverheadTokenCount,
        Integer toolUseOverheadTokenCount,
        Integer toolResultOverheadTokenCount,
        Integer toolOverheadTokenCount,
        Integer mcpToolOverheadCharCount,
        Integer toolUseOverheadCharCount,
        Integer toolResultOverheadCharCount,
        Integer toolOverheadCharCount,
        Integer toolCallCount,
        Integer toolResultCount,
        Boolean tokenCountsEstimated,
        Integer providerDurationMs,
        Double costUsd,
        Integer numTurns,
        Long latencyMs
) {
}
