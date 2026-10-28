package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ClassFeatAvailability;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClassFeatAvailabilityDTO {
    private long id;
    private RPGClassDTO rpgClass;
    private FeatDTO feat;
    private int minLevel;



    public ClassFeatAvailability mapToEntity(boolean includeIds) {
        // NOTE: Set rpgClass to null to avoid creating stub entities with incomplete data
        // This prevents "null id in RPGClass" errors during migration
        return ClassFeatAvailability.builder()
                .id(includeIds ? this.id : 0)
                .rpgClass(null)
                .feat(this.feat != null ? this.feat.mapToEntity(includeIds) : null)
                .minLevel(this.minLevel)
                .build();
    }
    public ClassFeatAvailability mapToEntity() {
        return mapToEntity(true);
    }
}