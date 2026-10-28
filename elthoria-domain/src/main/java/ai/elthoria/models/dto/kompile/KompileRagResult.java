package ai.elthoria.models.dto.kompile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/** DTO for Kompile RAG search result. */
@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class KompileRagResult {
    private String query;
    private List<String> results;
    private double score;
    private String answer;
    private List<RagSource> sources;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RagSource {
        private String source;
        private String content;
        private double score;
    }
}
