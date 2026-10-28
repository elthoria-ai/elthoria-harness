package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Provider-neutral action parsed from an agent response.
 *
 * <p>The contract keeps persistence concerns out of the parser boundary while
 * retaining the fields needed by Play, Studio, and action execution.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatActionDefinition(
        String actionType,
        String actionPayload,
        String status,
        int orderIndex,
        boolean requiresApproval
) {
}
