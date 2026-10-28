package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Ability;
import ai.elthoria.models.AbilityType;

import java.util.List;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"statBlock", "bonuses"})
public class AbilityDTO {
    private long id;
    private AbilityType type;
    private int baseScore;
    private int totalScore;
    @JsonManagedReference("ability-bonus")
    private List<UnifiedBonusDTO> bonuses;
    @JsonBackReference("stat-block-ability")
    private StatBlockDTO statBlock;



    public Ability mapToEntity() {
        return mapToEntity(true);
    }
    public Ability mapToEntity(boolean includeIds) {
        Ability ret =  Ability.builder()
                .id(includeIds ? this.id : 0)
                .type(this.type)
                .baseScore(this.baseScore)
                .totalScore(this.totalScore)
                .bonuses(this.bonuses.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
        return ret;
    }
}

