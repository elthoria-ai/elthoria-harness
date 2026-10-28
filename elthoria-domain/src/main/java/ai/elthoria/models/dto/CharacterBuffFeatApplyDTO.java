package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/** DTO for applying a buff's feats to a character. */
@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class CharacterBuffFeatApplyDTO {
    private Long characterId;
    private Long buffId;
    private List<Long> featIds;
    /** Multiple character IDs for group buff application. */
    private List<Long> characterIds;
    /** Multiple buff IDs for group buff application. */
    private List<Long> buffIds;
}
