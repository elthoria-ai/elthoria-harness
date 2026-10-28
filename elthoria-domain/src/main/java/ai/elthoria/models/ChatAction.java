package ai.elthoria.models;

import ai.elthoria.models.dto.ChatActionDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * An action parsed from an AI agent response.
 * Actions can be auto-executed or queued for user approval.
 */
@Entity
@Table(name = "chat_actions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")  // Use only id for equals/hashCode to prevent circular reference with ChatMessage
public class ChatAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    @JsonIgnore
    private ChatMessage message;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ActionType actionType;

    @Lob
    @Column(nullable = false)
    private String actionPayload;  // JSON payload for action

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ActionStatus status = ActionStatus.PENDING;

    @Lob
    private String result;  // Execution result or error message

    private LocalDateTime executedAt;

    @Builder.Default
    private int orderIndex = 0;  // Execution order

    @Builder.Default
    private boolean requiresApproval = false;  // Whether user must approve

    public enum ActionType {
        // Grid/Map actions
        UPDATE_GRID,          // Modify grid cells, terrain
        PLACE_ENTITY,         // Add/move entity on grid
        REMOVE_ENTITY,        // Remove entity from grid
        MOVE_TOKEN,           // Move character/entity token
        REVEAL_AREA,          // Reveal fog of war

        // Entity actions
        UPDATE_ENTITY_STATS,  // Modify entity stat block
        SPAWN_ENTITY,         // Create new entity from description

        // Character actions
        UPDATE_CHARACTER,     // Modify player character
        UPDATE_HP,            // Change HP (damage/healing)
        APPLY_BUFF,           // Add buff to character
        REMOVE_BUFF,          // Remove buff
        SET_CONDITION,        // Apply condition (stunned, prone, etc.)
        UPDATE_RESOURCES,     // Modify spell slots, ki points, etc.

        // Combat actions
        ROLL_DICE,            // Roll dice and report result
        UPDATE_INITIATIVE,    // Set/modify initiative order
        TRIGGER_TRAP,         // Activate trap
        START_COMBAT,         // Begin combat encounter
        END_COMBAT,           // End combat encounter

        // Narrative actions
        ADD_JOURNAL_ENTRY,    // Add narrative entry
        REVEAL_SECRET,        // Reveal hidden content
        SPAWN_LOOT,           // Create loot container
        UPDATE_QUEST,         // Modify quest state

        // Generation actions
        GENERATE_ENCOUNTER,   // Generate new encounter
        GENERATE_NPC,         // Generate NPC with stats
        GENERATE_ROOM,        // Generate room description
        GENERATE_LOOT,        // Generate treasure

        // Meta actions
        REQUEST_CLARIFICATION,  // Ask user for more info
        SUGGEST_OPTIONS         // Present choices to user
    }

    public enum ActionStatus {
        PENDING,    // Awaiting execution
        APPROVED,   // User approved, ready to execute
        EXECUTED,   // Successfully executed
        FAILED,     // Execution failed
        SKIPPED,    // User skipped/rejected
        ROLLED_BACK // Action was undone
    }

    public ChatActionDTO mapToDTO() {
        return mapToDTO(true);
    }

    public ChatActionDTO mapToDTO(boolean includeIds) {
        return ChatActionDTO.builder()
                .id(includeIds ? this.id : null)
                .messageId(this.message != null ? this.message.getId() : null)
                .actionType(this.actionType != null ? this.actionType.name() : null)
                .actionPayload(this.actionPayload)
                .status(this.status != null ? this.status.name() : null)
                .result(this.result)
                .executedAt(this.executedAt)
                .orderIndex(this.orderIndex)
                .requiresApproval(this.requiresApproval)
                .build();
    }
}
