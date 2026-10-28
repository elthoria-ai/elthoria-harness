package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Provider-neutral persisted action projection used by Play and Studio.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatActionState(
        Long id,
        Long messageId,
        String actionType,
        String actionPayload,
        String status,
        String result,
        LocalDateTime executedAt,
        int orderIndex,
        boolean requiresApproval
) {
}
