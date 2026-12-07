package ai.elthoria.util;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.UnifiedBonusType;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Contains mapping information for bonus types including ability modifiers,
 * stacking rules, and AC application rules based on BonusCalculator logic.
 */
@Data
@AllArgsConstructor
public class BonusTypeInfo {
    private final UnifiedBonusType bonusType;
    private final AbilityType abilityType;
    private final boolean isGlobalPenalty;
    private final boolean applyToTouchAc;
    private final boolean applyToFlatFootedAc;
}
