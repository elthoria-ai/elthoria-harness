package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ChatAction;

import java.time.LocalDateTime;

/**
 * DTO for ChatAction to avoid circular references during JSON serialization.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatActionDTO {
    private Long id;
    private Long messageId;
    private String actionType;
    private String actionPayload;
    private String status;
    private String result;
    private LocalDateTime executedAt;
    private int orderIndex;
    private boolean requiresApproval;

    /**
     * Convert entity to DTO.
     */
    public static ChatActionDTO fromEntity(ChatAction action) {
        if (action == null) {
            return null;
        }

        return ChatActionDTO.builder()
                .id(action.getId())
                .messageId(action.getMessage() != null ? action.getMessage().getId() : null)
                .actionType(action.getActionType() != null ? action.getActionType().name() : null)
                .actionPayload(action.getActionPayload())
                .status(action.getStatus() != null ? action.getStatus().name() : null)
                .result(action.getResult())
                .executedAt(action.getExecutedAt())
                .orderIndex(action.getOrderIndex())
                .requiresApproval(action.isRequiresApproval())
                .build();
    }
}
