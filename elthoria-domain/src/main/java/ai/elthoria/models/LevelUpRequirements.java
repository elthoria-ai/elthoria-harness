package ai.elthoria.models;

import ai.elthoria.models.dto.LevelUpRequirementsDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
public class LevelUpRequirements {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private int level;

    private int statPointsToAllocate;

    private int skillPointsToAllocate;

    private boolean featSelection;

    @ElementCollection
    @Builder.Default
    private List<String> abilityChoices = new ArrayList<>();
    @ManyToOne(cascade =  CascadeType.ALL,fetch = FetchType.EAGER)
    private RPGClass  rpgClass;

    public LevelUpRequirementsDTO mapToDTO() {
        return mapToDTO(true);
    }

    public LevelUpRequirementsDTO mapToDTO(boolean includeIds) {
        LevelUpRequirementsDTO.LevelUpRequirementsDTOBuilder builder = LevelUpRequirementsDTO.builder()
                .level(this.level)
                .statPointsToAllocate(this.statPointsToAllocate)
                .skillPointsToAllocate(this.skillPointsToAllocate)
                .featSelection(this.featSelection)
                .abilityChoices(this.abilityChoices != null ?
                        new ArrayList<>(this.abilityChoices) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}