package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** DTO for a single Lorebook entry. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LorebookEntryDTO {
    private Long id;
    private Long lorebookId;
    private String keys;
    private String secondaryKeys;
    private String content;
    private String comment;
    private boolean constant;
    private boolean enabled;
    private boolean selective;
    private boolean caseSensitive;
    private boolean useRegex;
    private int insertionOrder;
    private int priority;
    private String position;
    private int depth;
    private int sticky;
    private int cooldown;
    private int delay;
    private int probability;
    private String inclusionGroup;
    private int groupWeight;
    private int lastTriggeredMessageIndex;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
