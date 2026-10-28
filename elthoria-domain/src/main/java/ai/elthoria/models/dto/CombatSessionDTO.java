package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CombatSession;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DTO for CombatSession entity - used for API responses and requests.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CombatSessionDTO {
    private Long id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isActive;
    private Integer currentRound;
    private Integer currentTurn;
    private Long gameId;

    @Builder.Default
    private List<CombatSessionEntityDTO> entities = new ArrayList<>();

    // Summary info for list views
    private Integer entityCount;

    /**
     * Create a summary DTO (without entities) for list views
     */
    public static CombatSessionDTO fromEntity(CombatSession session) {
        return CombatSessionDTO.builder()
                .id(session.getId())
                .name(session.getName())
                .description(session.getDescription())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .isActive(session.getIsActive())
                .currentRound(session.getCurrentRound())
                .currentTurn(session.getCurrentTurn())
                .gameId(session.getGame() != null ? session.getGame().getId() : null)
                .entityCount(session.getEntities() != null ? session.getEntities().size() : 0)
                .build();
    }

    /**
     * Create a full DTO with entities
     */
    public static CombatSessionDTO fromEntityWithEntities(CombatSession session) {
        CombatSessionDTO dto = fromEntity(session);
        if (session.getEntities() != null) {
            dto.setEntities(session.getEntities().stream()
                    .map(CombatSessionEntityDTO::fromEntity)
                    .collect(Collectors.toList()));
        }
        return dto;
    }

    /**
     * Convert DTO to entity (for create/update operations)
     */
    public CombatSession mapToEntity() {
        return CombatSession.builder()
                .id(this.id)
                .name(this.name)
                .description(this.description)
                .createdAt(this.createdAt != null ? this.createdAt : LocalDateTime.now())
                .updatedAt(this.updatedAt != null ? this.updatedAt : LocalDateTime.now())
                .isActive(this.isActive != null ? this.isActive : true)
                .currentRound(this.currentRound != null ? this.currentRound : 1)
                .currentTurn(this.currentTurn != null ? this.currentTurn : 0)
                .build();
    }
}
