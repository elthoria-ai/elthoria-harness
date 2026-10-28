package ai.elthoria.models.dto.kompile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Request DTO for Kompile RAG query. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class KompileRagQuery {
    private String query;
    private int topK = 5;
}
