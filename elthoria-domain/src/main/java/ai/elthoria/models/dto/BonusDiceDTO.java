package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.BonusDice;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BonusDiceDTO {
    private long id;
    private DiceDTO dice;
    private int quantity;
    private UnifiedBonusDTO unifiedBonus;


    public BonusDice mapToEntity() {
        return mapToEntity(true);
    }
    public BonusDice mapToEntity(boolean includeIds) {
        return BonusDice.builder()
                .id(includeIds ? this.id : 0)
                .dice(this.dice != null ? this.dice.mapToEntity(includeIds) : null)
                .quantity(this.quantity)
                .unifiedBonus(this.unifiedBonus != null ? this.unifiedBonus.mapToEntity(includeIds)
                        : null)
                .build();
    }

    public void updateFromEntity(BonusDice entity) {
        this.id = entity.getId();
        this.quantity = entity.getQuantity();

        // Handle dice
        if (entity.getDice() != null) {
            if (this.dice == null) {
                this.dice = new DiceDTO();
            }
            this.dice.updateFromEntity(entity.getDice());
        } else {
            this.dice = null;
        }

        // Handle unified bonus
        if (entity.getUnifiedBonus() != null) {
            if (this.unifiedBonus == null) {
                this.unifiedBonus = new UnifiedBonusDTO();
            }
            this.unifiedBonus.updateFromEntity(entity.getUnifiedBonus());
        } else {
            this.unifiedBonus = null;
        }
    }
}
