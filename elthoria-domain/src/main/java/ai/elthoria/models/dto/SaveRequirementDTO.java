package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SaveRequirement;
import ai.elthoria.models.SaveType;

import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaveRequirementDTO {
    private long id;
    private SaveType type;
    private int dc;
    private String effect;
    private String partialEffect;

    public SaveRequirement mapToEntity(boolean includeIds) {
        return SaveRequirement.builder()
                .id(includeIds ? this.id : 0)
                .type(this.type)
                .dc(this.dc)
                .effect(this.effect)
                .partialEffect(this.partialEffect)
                .build();
    }

    public static SaveRequirementDTO fromEntity(SaveRequirement saveRequirement, boolean includeIds) {
        if (saveRequirement == null) return null;
        return SaveRequirementDTO.builder()
                .id(includeIds ? saveRequirement.getId() : 0)
                .type(saveRequirement.getType())
                .dc(saveRequirement.getDc())
                .effect(saveRequirement.getEffect())
                .partialEffect(saveRequirement.getPartialEffect())
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SaveRequirementDTO that = (SaveRequirementDTO) o;
        return id == that.id && dc == that.dc && type == that.type && Objects.equals(effect, that.effect) && Objects.equals(partialEffect, that.partialEffect);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, dc, effect, partialEffect);
    }
}
