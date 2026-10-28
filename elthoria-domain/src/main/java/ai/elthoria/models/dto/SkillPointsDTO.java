package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** DTO for skill points calculation. */
@Data @Builder @AllArgsConstructor @NoArgsConstructor
public class SkillPointsDTO {
    private int totalSkillPoints;
    private int usedSkillPoints;
    private int remainingSkillPoints;
    private int intModifier;

    // Extended fields used by BonusCalculatorService
    private List<ClassBreakdown> classBreakdowns;
    private String raceName;
    private int raceBonusPerLevel;
    private int totalFavoredClassSkillPoints;
    private int totalAvailable;
    private int totalSpent;
    private int remaining;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ClassBreakdown {
        private String className;
        private int level;
        private int basePoints;
        private int intModifier;
        private int raceBonusPerLevel;
        private int pointsPerLevel;
        private boolean favoredClass;
        private int favoredClassSkillPoints;
        private int totalPoints;
    }
}
