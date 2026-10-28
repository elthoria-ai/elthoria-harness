package ai.elthoria.models;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents categories of bonuses for stacking rules.
 * Some categories stack (like Dodge, Circumstance), while others don't (like Enhancement, Morale).
 */

public enum BonusCategory {
    NONE(true),             // Should not stack unless explicit source stacks
    ARMOR(false),           // Armor bonuses do not stack
    SHIELD(false),          // Shield bonuses do not stack
    ENHANCEMENT(false),     // Enhancement bonuses do not stack
    DEFLECTION(false),      // Deflection bonuses do not stack
    NATURAL(false),         // Natural armor bonuses do not stack
    DODGE(true),            // Dodge bonuses stack
    SIZE(false),            // Size bonuses usually don't stack (use best or worst)
    MORALE(false),          // Morale bonuses do not stack
    COMPETENCE(false),      // Competence bonuses do not stack
    INSIGHT(false),         // Insight bonuses do not stack
    LUCK(false),            // Luck bonuses do not stack
    RACIAL(false),          // Racial bonuses of the same type usually don't stack
    CIRCUMSTANCE(true),     // Circumstance bonuses stack if from different sources/reasons
    SACRED(false),          // Sacred bonuses do not stack
    PROFANE(false),         // Profane bonuses do not stack
    ALCHEMICAL(false),      // Alchemical bonuses do not stack
    PENALTY(true),          // Penalties generally stack, unless specified otherwise
    UNTYPED(true);          // Untyped bonuses generally stack

    private final boolean stackable;

    BonusCategory(boolean stackable) {
        this.stackable = stackable;
    }

    public boolean isStackable() {
        return stackable;
    }

    // --- Mapping from UnifiedBonusType ---

    private static final Map<UnifiedBonusType, BonusCategory> categoryMap = new HashMap<>();

    static {
        // Map specific effect types if they imply a category not covered by _TYPE suffix
        categoryMap.put(UnifiedBonusType.DODGE, DODGE);
        categoryMap.put(UnifiedBonusType.PENALTY, PENALTY); // Direct penalty effect maps to PENALTY category

        // Default mapping for common non-stacking effect types if no _TYPE is specified
        categoryMap.put(UnifiedBonusType.ARMOR, ARMOR);
        categoryMap.put(UnifiedBonusType.SHIELD, SHIELD);
        categoryMap.put(UnifiedBonusType.ENHANCEMENT, ENHANCEMENT);
        categoryMap.put(UnifiedBonusType.DEFLECTION, DEFLECTION);
        categoryMap.put(UnifiedBonusType.NATURAL, NATURAL);
        categoryMap.put(UnifiedBonusType.SIZE, SIZE);
        categoryMap.put(UnifiedBonusType.MORALE, MORALE);
        categoryMap.put(UnifiedBonusType.COMPETENCE, COMPETENCE);
        categoryMap.put(UnifiedBonusType.INSIGHT, INSIGHT);
        categoryMap.put(UnifiedBonusType.LUCK, LUCK);
        categoryMap.put(UnifiedBonusType.RACIAL, RACIAL);
        categoryMap.put(UnifiedBonusType.CIRCUMSTANCE, CIRCUMSTANCE);
        categoryMap.put(UnifiedBonusType.SACRED, SACRED);
        categoryMap.put(UnifiedBonusType.PROFANE, PROFANE);
        categoryMap.put(UnifiedBonusType.ALCHEMICAL, ALCHEMICAL);

        // Map _TYPE suffixes explicitly
        categoryMap.put(UnifiedBonusType.ARMOR_TYPE, ARMOR);
        categoryMap.put(UnifiedBonusType.SHIELD_TYPE, SHIELD);
        categoryMap.put(UnifiedBonusType.ENHANCEMENT_TYPE, ENHANCEMENT);
        categoryMap.put(UnifiedBonusType.DEFLECTION_TYPE, DEFLECTION);
        categoryMap.put(UnifiedBonusType.NATURAL_TYPE, NATURAL);
        categoryMap.put(UnifiedBonusType.DODGE_TYPE, DODGE); // Dodge always stacks
        categoryMap.put(UnifiedBonusType.SIZE_TYPE, SIZE);
        categoryMap.put(UnifiedBonusType.MORALE_TYPE, MORALE);
        categoryMap.put(UnifiedBonusType.COMPETENCE_TYPE, COMPETENCE);
        categoryMap.put(UnifiedBonusType.INSIGHT_TYPE, INSIGHT);
        categoryMap.put(UnifiedBonusType.LUCK_TYPE, LUCK);
        categoryMap.put(UnifiedBonusType.RACIAL_TYPE, RACIAL);
        categoryMap.put(UnifiedBonusType.CIRCUMSTANCE_TYPE, CIRCUMSTANCE); // Circumstance usually stacks
        categoryMap.put(UnifiedBonusType.SACRED_TYPE, SACRED);
        categoryMap.put(UnifiedBonusType.PROFANE_TYPE, PROFANE);
        categoryMap.put(UnifiedBonusType.ALCHEMICAL_TYPE, ALCHEMICAL);
        categoryMap.put(UnifiedBonusType.PENALTY_TYPE, PENALTY); // Penalties often stack or have specific rules

        // Map defaults
        categoryMap.put(UnifiedBonusType.NONE, NONE);
        categoryMap.put(UnifiedBonusType.UNSPECIFIED_TYPE, UNTYPED); // Untyped/Unspecified map to UNTYPED (stackable)

    }

    /**
     * Determines the BonusCategory based on the stacking category type provided.
     * Falls back to the effect type if no specific stacking type is given.
     *
     * @param stackingType The UnifiedBonusType representing the stacking category (e.g., MORALE_TYPE).
     * @param effectType The UnifiedBonusType representing the effect (e.g., ATTACK).
     * @return The corresponding BonusCategory.
     */
    public static BonusCategory getCategory(UnifiedBonusType stackingType, UnifiedBonusType effectType) {
        // Prioritize the stackingType if it's a valid category type
        if (stackingType != null && stackingType != UnifiedBonusType.NONE && UnifiedBonusType.isStackingCategoryType(stackingType)) {
            return categoryMap.getOrDefault(stackingType, UNTYPED); // Default to UNTYPED if stacking type isn't mapped
        }
        // Otherwise, determine category based on the effect type
        return categoryMap.getOrDefault(effectType, UNTYPED); // Default to UNTYPED if effect type isn't mapped
    }

    /**
     * Deprecated or less preferred: Use getCategory(stackingType, effectType) instead.
     * Determines the BonusCategory based *only* on the effect type.
     * This does not account for explicitly defined stacking categories (_TYPE suffix).
     *
     * @param effectType The UnifiedBonusType of the bonus effect (e.g., ATTACK, DODGE, ENHANCEMENT).
     * @return The corresponding BonusCategory.
     */
    @Deprecated
    public static BonusCategory fromUnifiedBonusType(UnifiedBonusType effectType) {
        return categoryMap.getOrDefault(effectType, UNTYPED); // Default to UNTYPED
    }
}