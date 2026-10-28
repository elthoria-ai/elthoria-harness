package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Reviewable extraction proposal produced from pasted lore. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreIntakePreview {
    @Builder.Default
    private List<Entity> entities = new ArrayList<>();
    @Builder.Default
    private List<Relation> relations = new ArrayList<>();
    @Builder.Default
    private List<String> skippedNames = new ArrayList<>();
    @Builder.Default
    private List<String> warnings = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Entity {
        private String key;
        private String kind;
        private String name;
        private String description;
        private String matchedEntityId;
        private double confidence;
        private String source;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Relation {
        private String relationType;
        private String subjectKey;
        private String objectKey;
        private double confidence;
    }
}
