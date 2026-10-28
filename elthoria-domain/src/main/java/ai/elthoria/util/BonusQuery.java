package ai.elthoria.util;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.spells.SpellSchool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class BonusQuery implements Serializable {
    private int index;
    @Builder.Default
    private UnifiedBonusType unifiedBonusType = UnifiedBonusType.NONE;
    @Builder.Default
    private AbilityType abilityType = AbilityType.NONE;
    private boolean offhand;
    private int spellLevel;
    private SpellSchool school;
    private RPGClass rpgClass;

}
