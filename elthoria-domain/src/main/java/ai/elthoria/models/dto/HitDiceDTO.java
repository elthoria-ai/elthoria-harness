package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.HitDice;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HitDiceDTO {
    private long id;
    private int amount;
    private DiceDTO dice;



    public HitDice mapToEntity() {
        return mapToEntity(true);
    }

    public HitDice mapToEntity(boolean includeIds) {
        return HitDice.builder()
                .id(includeIds ? this.id : 0)
                .amount(this.amount)
                .dice(this.dice != null ? this.dice.mapToEntity(includeIds) : null)
                .build();
    }
}