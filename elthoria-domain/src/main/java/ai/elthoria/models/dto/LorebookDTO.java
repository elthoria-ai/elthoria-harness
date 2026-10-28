package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

/** DTO for Lorebook entity. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LorebookDTO {
    private Long id;
    private String name;
    private String description;
    private String scope;
    private Long campaignId;
    private Long characterId;
    private Long chatSessionId;
    private boolean enabled;
    private int scanDepth;
    private int tokenBudget;
    private boolean recursiveScanningEnabled;
    private String insertionPosition;
    private int priority;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<LorebookEntryDTO> entries;
}
