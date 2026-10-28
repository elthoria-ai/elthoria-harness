package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"unifiedBonus", "statBlock"})
public class UnifiedBonusApplicationDTO {
    private long id;
    private UnifiedBonusDTO unifiedBonus;
    private boolean active;
    private boolean temporary;
    @JsonBackReference("unified-bonus-app-stat-block")
    private StatBlockDTO statBlock;



    public UnifiedBonusApplication mapToEntity() {
        return mapToEntity(true);
    }
    public UnifiedBonusApplication mapToEntity(boolean includeIds) {
        return UnifiedBonusApplication.builder()
                .id(includeIds ? this.id : 0)
                .unifiedBonus(this.unifiedBonus.mapToEntity(includeIds))
                .active(this.active)
                .temporary(this.temporary)
                .build();
    }

}
