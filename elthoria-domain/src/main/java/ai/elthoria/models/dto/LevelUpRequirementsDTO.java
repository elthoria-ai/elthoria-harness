package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.LevelUpRequirements;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LevelUpRequirementsDTO {
    private long id;
    private int level;
    private int statPointsToAllocate;
    private int skillPointsToAllocate;
    private boolean featSelection;
    @Builder.Default
    private List<String> abilityChoices = new ArrayList<>();

    public static LevelUpRequirementsDTO mapToDTO(LevelUpRequirements entity) {
        return LevelUpRequirementsDTO.builder()
                .id(entity.getId())
                .level(entity.getLevel())
                .statPointsToAllocate(entity.getStatPointsToAllocate())
                .skillPointsToAllocate(entity.getSkillPointsToAllocate())
                .featSelection(entity.isFeatSelection())
                .abilityChoices(new ArrayList<>(entity.getAbilityChoices()))
                .build();
    }


    public LevelUpRequirements mapToEntity(boolean includeIds) {
        return LevelUpRequirements.builder()
                .id(includeIds ? this.id : 0)
                .level(this.level)
                .statPointsToAllocate(this.statPointsToAllocate)
                .skillPointsToAllocate(this.skillPointsToAllocate)
                .featSelection(this.featSelection)
                .abilityChoices(new ArrayList<>(this.abilityChoices))
                .build();
    }
    public LevelUpRequirements mapToEntity() {
        return mapToEntity(true);
    }
}