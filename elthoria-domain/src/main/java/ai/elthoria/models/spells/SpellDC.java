package ai.elthoria.models.spells;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CalculatedBonus;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public  class SpellDC {
    // Base DC without focus items
    private CalculatedBonus baseSpellDC;

    // Additional DC from focus items
    private CalculatedBonus focusBonus;

    public int getTotalDC() {
        return (int)(baseSpellDC.getTotalBonus() + focusBonus.getTotalBonus());
    }
}

