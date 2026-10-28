package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Read-only report of compiled lore constraints versus current world-sim state. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreConstraintValidationResult {

    private boolean consistent;
    private int entityCount;
    private int relationCount;
    private int issueCount;

    @Builder.Default
    private List<Issue> issues = new ArrayList<>();

    @Builder.Default
    private Recovery recovery = Recovery.builder().build();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Recovery {
        private double macroF1;
        private double inferredPrecision;
        private double inferredRecall;
        private double inferredF1;
        private int expectedRelationCount;
        private int recoveredRelationCount;
        private int truePositiveRelationCount;
        private int hallucinatedRelationCount;
        private int forbiddenViolationCount;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Issue {
        private String type;
        private String key;
        private String atomKey;
        private String sourceKey;
        private String message;
        private double confidence;
    }
}
