package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SpellEffect;

import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpellEffectDTO {
    private long id;
    private String type;
    private String description;
    private int duration;
    private String condition;

    public SpellEffect mapToEntity(boolean includeIds) {
        return SpellEffect.builder()
                .id(includeIds ? this.id : 0)
                .type(this.type)
                .description(this.description)
                .duration(this.duration)
                .condition(this.condition)
                .build();
    }

    public static SpellEffectDTO fromEntity(SpellEffect effect, boolean includeIds) {
        if (effect == null) return null;
        return SpellEffectDTO.builder()
                .id(includeIds ? effect.getId() : 0)
                .type(effect.getType())
                .description(effect.getDescription())
                .duration(effect.getDuration())
                .condition(effect.getCondition())
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SpellEffectDTO that = (SpellEffectDTO) o;
        return id == that.id && duration == that.duration && Objects.equals(type, that.type) && Objects.equals(description, that.description) && Objects.equals(condition, that.condition);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, description, duration, condition);
    }
}
