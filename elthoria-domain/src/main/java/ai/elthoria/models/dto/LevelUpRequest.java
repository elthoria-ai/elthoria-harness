package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelUpRequest {
    private String className;
    private List<String> feats;
    private int hpIncrease;
    private List<String> spells;
    private List<AbilityScoreIncrease> abilityScoreIncreases;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AbilityScoreIncrease {
        private String abilityType;
        private int increase;
    }
}