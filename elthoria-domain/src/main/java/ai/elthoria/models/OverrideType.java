// File: src/main/java/org/campaignbuilder/models/OverrideType.java

package ai.elthoria.models;

/**
 * Enumeration of different types of overrides that can affect character calculations.
 */
public enum OverrideType {
    SPELL_RESISTANCE,
    GLOBAL_ATTACK_BONUS,
    SPELL_RANGE,
    BASE_MOVEMENT_SPEED, // Existing value, ensure consistency with "SPEED" if needed
    BASE_ARMOR_CLASS,
    SPELL_CASTING_TIME,
    SAVE_DC_MODIFIER,

    // Specific attack penalties and counts for main-hand and off-hand
    ATTACK_PENALTY_MAIN_HAND,
    ATTACK_PENALTY_OFF_HAND,
    ATTACK_COUNT_MAIN_HAND,
    ATTACK_COUNT_OFF_HAND,

    DAMAGE_BONUS,
    BASE_ATTACK_BONUS,
    OFF_HAND_DAMAGE_BONUS,

    // **Added Missing OverrideTypes**
    ADDITIONAL_MAIN_HAND_ATTACK,
    ADDITIONAL_OFF_HAND_ATTACK,
    HIT_POINTS,
    SPEED // Ensure this is distinct from BASE_MOVEMENT_SPEED or consider renaming for clarity
}
