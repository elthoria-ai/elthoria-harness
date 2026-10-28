package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ComponentType;
import ai.elthoria.models.SpellComponent;

import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpellComponentDTO {
    private long id;
    private ComponentType type;
    private String details;
    private boolean consumed;
    private Integer cost;

    public SpellComponent mapToEntity(boolean includeIds) {
        return SpellComponent.builder()
                .id(includeIds ? this.id : 0)
                .type(this.type)
                .details(this.details)
                .consumed(this.consumed)
                .cost(this.cost)
                .build();
    }

    public static SpellComponentDTO fromEntity(SpellComponent component, boolean includeIds) {
        if (component == null) return null;
        return SpellComponentDTO.builder()
                .id(includeIds ? component.getId() : 0)
                .type(component.getType())
                .details(component.getDetails())
                .consumed(component.isConsumed())
                .cost(component.getCost())
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SpellComponentDTO that = (SpellComponentDTO) o;
        return id == that.id && consumed == that.consumed && type == that.type && Objects.equals(details, that.details) && Objects.equals(cost, that.cost);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, details, consumed, cost);
    }
}