package ai.elthoria.models.spells;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CalculatedBonus;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SpellStatistics {
    // Base caster level with all bonuses
    private CalculatedBonus casterLevel;

    private CalculatedBonus casterLevelSpellResistance;
    private CalculatedBonus casterLevelDispel;

    // Map of spell level to DC calculation
    private Map<Integer, SpellDC> spellDCs;
    private CalculatedBonus concentrationCheck;

    // Map of spell school to school-specific DC bonuses
    private Map<SpellSchool, CalculatedBonus> schoolDCs;
    private Map<Integer, CalculatedBonus> defensiveCastingDCs;
    
    // General spell resistance
    private CalculatedBonus spellResistance;
    
    // Granular damage type resistances
    private Map<DamageType, CalculatedBonus> damageTypeResistances;
}
