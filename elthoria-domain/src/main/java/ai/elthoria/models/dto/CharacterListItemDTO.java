package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Lightweight DTO for character list views.
 * Contains only essential display information to minimize data transfer
 * and improve load times in the Data Tab.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterListItemDTO {
    private long id;
    private String name;
    private String description;
    private int level;
    private int hitPoints;
    private int currentHitPoints;
    private String raceName;
    private List<CharacterClassSummaryDTO> classes;
    private String profilePictureUrl;
    private String gameName;
    private Long gameId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CharacterClassSummaryDTO {
        private String className;
        private int level;
    }
}
