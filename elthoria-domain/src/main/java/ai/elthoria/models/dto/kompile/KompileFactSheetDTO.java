package ai.elthoria.models.dto.kompile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/** DTO for Kompile fact sheet. */
@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class KompileFactSheetDTO {
    private String id;
    private String title;
    private String name;
    private String description;
    private List<String> facts;
}
