package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.spells.SpellDC;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpellDCDTO {
    private BonusDetailsDTO baseSpellDC;
    private BonusDetailsDTO focusBonus;
    private int totalDC;

    public static SpellDCDTO createFrom(SpellDC spellDC) {
        return SpellDCDTO.builder()
                .baseSpellDC(BonusDetailsDTO.createFrom(spellDC.getBaseSpellDC()))
                .focusBonus(BonusDetailsDTO.createFrom(spellDC.getFocusBonus()))
                .totalDC(spellDC.getTotalDC())
                .build();
    }
}