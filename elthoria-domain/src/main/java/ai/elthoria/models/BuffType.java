package ai.elthoria.models;

/**
 * Represents the type/category of a buff or debuff.
 * This helps distinguish between positive effects (buffs) and negative effects (debuffs/conditions/curses).
 */
public enum BuffType {
    /**
     * Standard positive effect that grants bonuses
     */
    BUFF,

    /**
     * Standard negative effect that applies penalties
     */
    DEBUFF,

    /**
     * A specific condition from the game rules (e.g., Shaken, Sickened, Fatigued)
     * Usually has well-defined mechanical effects
     */
    CONDITION,

    /**
     * A curse effect - typically harder to remove than standard debuffs
     */
    CURSE,

    /**
     * A disease effect - may progress over time
     */
    DISEASE,

    /**
     * A poison effect - may deal ongoing damage
     */
    POISON,

    /**
     * Environmental effects (e.g., from weather, terrain)
     */
    ENVIRONMENTAL,

    /**
     * Temporary effect from a spell
     */
    SPELL_EFFECT,

    /**
     * Unspecified/legacy buff type
     */
    UNSPECIFIED;

    /**
     * Returns true if this buff type represents a negative effect (debuff/condition/curse/etc.)
     */
    public boolean isNegative() {
        return this == DEBUFF || this == CONDITION || this == CURSE ||
               this == DISEASE || this == POISON;
    }

    /**
     * Returns true if this buff type represents a positive effect
     */
    public boolean isPositive() {
        return this == BUFF || this == SPELL_EFFECT;
    }
}
