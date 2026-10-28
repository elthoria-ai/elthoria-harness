package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Game;

import java.time.LocalDateTime;

/**
 * DTO for Game entity - used for API responses and requests.
 * Contains summary information about the game without loading all relationships.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GameDTO {
    private Long id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime lastPlayedAt;
    private String imageUrl;
    private String gameSystem;
    private Long kompileFactSheetId;

    // Summary counts for display
    private int characterCount;
    private int actCount;

    /**
     * Convert DTO to entity (for create/update operations)
     */
    public Game mapToEntity() {
        return Game.builder()
                .id(this.id)
                .name(this.name)
                .description(this.description)
                .createdAt(this.createdAt != null ? this.createdAt : LocalDateTime.now())
                .lastPlayedAt(this.lastPlayedAt)
                .imageUrl(this.imageUrl)
                .gameSystem(this.gameSystem)
                .build();
    }
}
