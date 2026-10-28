package ai.elthoria.models;

import java.util.EnumSet;
import java.util.Set;

/**
 * Defines all possible bonus types, effect types, penalties,
 * stacking categories, derivation methods, and meta-types used in the system.
 * This enum aims to be comprehensive based on Pathfinder 1e rules and system needs.
 */
public enum UnifiedBonusType {

    // --- Core Bonus Effects / Categories (Pathfinder Types) ---
    ENHANCEMENT,    // Stacking Category: Enhancement bonus (doesn't stack)
    MORALE,         // Stacking Category: Morale bonus (doesn't stack)
    COMPETENCE,     // Stacking Category: Competence bonus (doesn't stack)
    SACRED,         // Stacking Category: Sacred bonus (doesn't stack)
    PROFANE,        // Stacking Category: Profane bonus (doesn't stack)
    CIRCUMSTANCE,   // Stacking Category: Circumstance bonus (stacks if different circumstances)
    SIZE,           // Stacking Category: Size bonus or penalty (doesn't stack)
    ALCHEMICAL,     // Stacking Category: Alchemical bonus (doesn't stack)
    DODGE,          // Stacking Category: Dodge bonus (AC - STACKS)
    INSIGHT,        // Stacking Category: Insight bonus (doesn't stack)
    ARMOR,          // Stacking Category: AC bonus from worn armor (usually doesn't stack)
    SHIELD,         // Stacking Category: AC bonus from shield (usually doesn't stack)
    DEFLECTION,     // Stacking Category: AC bonus that applies against touch attacks (doesn't stack)
    NATURAL,        // Stacking Category: AC bonus from natural armor (doesn't stack)
    LUCK,           // Stacking Category: Luck bonus (doesn't stack)
    RACIAL,         // Stacking Category: Racial bonus (doesn't stack with same type)
    PENALTY,        // Represents a generic penalty effect

    // --- Specific Bonus Effects / Applications ---
    ARMOR_CLASS,            // Target: Standard AC
    TOUCH_ARMOR_CLASS,      // Target: Touch AC
    FLAT_FOOTED_ARMOR_CLASS,// Target: Flat-footed AC
    DEX_AC_BONUS,           // Effect: Represents the Dex mod *to* AC, not a stacking category

    ATTACK,                 // Target: Attack rolls (Main hand unless specified)
    OFFHAND,                // Target: Off-hand attack rolls
    GLOBAL_ATTACK_BONUS,    // Target: All attack rolls (may be legacy?)
    DAMAGE_BONUS,           // Target: Damage rolls (Main hand unless specified)
    OFF_HAND_DAMAGE_BONUS,  // Target: Off-hand damage rolls

    FORTITUDE_SAVE,         // Target: Fortitude saving throws
    REFLEX_SAVE,            // Target: Reflex saving throws
    WILL_SAVE,              // Target: Will saving throws
    ALL_SAVES,              // Target: All three saving throws

    INITIATIVE,             // Target: Initiative checks
    HIT_POINTS,             // Target: Total Hit Points
    SPEED,                  // Target: Movement Speed(s)
    BASE_ATTACK_BONUS,      // Effect: Represents the BAB value itself (e.g., for CMB/CMD)

    // Skills & Checks
    CMB,                    // Target: Combat Maneuver Bonus
    CMD,                    // Target: Combat Maneuver Defense
    SKILL_CHECK,            // Target: Generic Skill Check (often needs specific skill context)
    ABILITY_CHECK,          // Target: Generic Ability Check (often needs specific ability context)
    SURVIVAL,               // Target: Survival skill checks
    SPELLCRAFT,             // Target: Spellcraft skill checks
    KNOWLEDGE,              // Target: Knowledge skill checks (often needs subtype)
    PERFORM,                // Target: Perform skill checks (often needs subtype)
    STEALTH,                // Target: Stealth skill checks
    CONCENTRATION_CHECK,    // Target: Concentration checks
    INTIMIDATE_SKILL,       // Target: Intimidate skill checks
    BLUFF_SKILL,           // Target: Bluff skill checks
    DIPLOMACY_SKILL,        // Target: Diplomacy skill checks
    PERCEPTION_SKILL,       // Target: Perception skill checks
    ACROBATICS_SKILL,       // Target: Acrobatics skill checks
    CLIMB_SKILL,            // Target: Climb skill checks
    ESCAPE_ARTIST_SKILL,    // Target: Escape Artist skill checks
    FLY_SKILL,              // Target: Fly skill checks
    HEAL_SKILL,             // Target: Heal skill checks
    LINGUISTICS_SKILL,      // Target: Linguistics skill checks
    SENSE_MOTIVE_SKILL,     // Target: Sense Motive skill checks
    SLEIGHT_OF_HAND_SKILL,  // Target: Sleight of Hand skill checks
    SWIM_SKILL,             // Target: Swim skill checks
    USE_MAGIC_DEVICE_SKILL, // Target: Use Magic Device skill checks
    APPRAISE_SKILL,         // Target: Appraise skill checks
    DISABLE_DEVICE_SKILL,   // Target: Disable Device skill checks
    DISGUISE_SKILL,         // Target: Disguise skill checks
    HANDLE_ANIMAL_SKILL,    // Target: Handle Animal skill checks
    RIDE_SKILL,             // Target: Ride skill checks

    // Knowledge sub-skills
    KNOWLEDGE_ARCANA_SKILL,
    KNOWLEDGE_DUNGEONEERING_SKILL,
    KNOWLEDGE_ENGINEERING_SKILL,
    KNOWLEDGE_GEOGRAPHY_SKILL,
    KNOWLEDGE_HISTORY_SKILL,
    KNOWLEDGE_LOCAL_SKILL,
    KNOWLEDGE_NATURE_SKILL,
    KNOWLEDGE_NOBILITY_SKILL,
    KNOWLEDGE_PLANES_SKILL,
    KNOWLEDGE_RELIGION_SKILL,

    // Other skills
    CRAFT_SKILL,
    PROFESSION_SKILL,

    // Aliases with _SKILL suffix for backward compatibility
    SURVIVAL_SKILL,
    SPELLCRAFT_SKILL,
    KNOWLEDGE_SKILL,
    PERFORM_SKILL,
    STEALTH_SKILL,
    CONCENTRATION_SKILL,
    CMB_SKILL,
    CMD_SKILL,

    // Combat Maneuvers (Specific bonuses, often Circumstance or Competence)
    DIRTY_TRICK,            // Target: CMB for Dirty Trick
    DISARM,                 // Target: CMB for Disarm
    DRAG,                   // Target: CMB for Drag
    GRAPPLE,                // Target: CMB/CMD for Grapple
    OVERRUN,                // Target: CMB for Overrun
    REPOSITION,             // Target: CMB for Reposition
    STEAL,                  // Target: CMB for Steal
    TRIP,                   // Target: CMB for Trip
    BULL_RUSH,              // Target: CMB for Bull Rush
    SUNDER,                 // Target: CMB for Sunder
    FEINT,                  // Target: Skill check related to Feint (e.g., Bluff)

    // Spell Related
    CASTER_LEVEL,                               // Target: Caster Level
    CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME,     // Target: CL checks vs SR
    CASTER_LEVEL_SPELL_RESISTANCE_DISPEL,       // Target: CL for dispel checks
    SPELL_RESISTANCE,                           // Target: Spell Resistance value (SR)
    SPELL_DC,                                   // Target: Spell Save DCs (generic)
    SPELL_DC_SCHOOL,                            // Target: Spell Save DCs for a specific school
    SPELL_SAVE_DC_ABILITY,                      // Meta: Defines which ability affects spell save DCs
    SPELL_FOCUS,                                // Effect: Bonus to spell DCs from Spell Focus feat line
    DEFENSIVE_CASTING_DC,                       // Target: DC required to cast defensively

    // Resistances & DR
    DAMAGE_REDUCTION,               // Effect: Damage Reduction (requires subtype, e.g., DR 5/magic)
    FIRE_RESISTANCE,                // Target: Resistance vs Fire
    COLD_RESISTANCE,                // Target: Resistance vs Cold
    ELECTRICITY_RESISTANCE,         // Target: Resistance vs Electricity
    ACID_RESISTANCE,                // Target: Resistance vs Acid
    SONIC_RESISTANCE,               // Target: Resistance vs Sonic
    FORCE_RESISTANCE,               // Target: Resistance vs Force
    POSITIVE_ENERGY_RESISTANCE,     // Target: Resistance vs Positive Energy
    NEGATIVE_ENERGY_RESISTANCE,     // Target: Resistance vs Negative Energy
    SLASHING_RESISTANCE,            // Target: Resistance vs Slashing
    PIERCING_RESISTANCE,            // Target: Resistance vs Piercing
    BLUDGEONING_RESISTANCE,         // Target: Resistance vs Bludgeoning
    ADAMANTINE_RESISTANCE,          // Meta: Type of DR bypassed by Adamantine
    SILVER_RESISTANCE,              // Meta: Type of DR bypassed by Silver
    COLD_IRON_RESISTANCE,           // Meta: Type of DR bypassed by Cold Iron
    DIVINE_RESISTANCE,              // Target: Resistance vs Divine effects/damage
    ARCANE_RESISTANCE,              // Target: Resistance vs Arcane effects/damage
    GOOD_ALIGNED_RESISTANCE,        // Meta: Type of DR bypassed by Good
    EVIL_ALIGNED_RESISTANCE,        // Meta: Type of DR bypassed by Evil
    LAWFUL_ALIGNED_RESISTANCE,      // Meta: Type of DR bypassed by Lawful
    CHAOTIC_ALIGNED_RESISTANCE,     // Meta: Type of DR bypassed by Chaotic

    // Special Attacks / Class Features Effects
    SNEAK_ATTACK,                   // Effect: Extra damage dice on qualifying attacks
    CHANNEL_ENERGY,                 // Effect: Bonus related to Channel Energy (e.g., DC, healing/damage)
    NATURAL_ATTACK,                 // Meta/Effect: Represents a natural attack or bonus related to it
    NATURE_BOND,                    // Effect: Bonus related to Nature Bond
    BLOODLINE_POWER,                // Effect: Bonus related to Bloodline Power
    KI_STRIKE,                      // Effect: Bonus related to Ki Strike (e.g., damage, DR bypass)
    DIVINE_HEALTH,                  // Effect: Immunity/bonus related to Divine Health
    DOMAIN_POWER,                   // Effect: Bonus related to Domain Power
    SWIFT_TRACKER,                  // Effect: Reduces penalty for tracking while moving

    // Penalties & Restrictions
    ATTACK_PENALTY_MAIN_HAND,       // Penalty: Applies to main-hand attack rolls
    ATTACK_PENALTY_OFF_HAND,        // Penalty: Applies to off-hand attack rolls
    ARMOR_CHECK_PENALTY,            // Penalty: Applies to certain skills based on armor/shield
    MAX_DEX_BONUS,                  // Meta: Represents the cap from armor/shield, not a bonus/penalty itself

    // Attack Count / Iteratives
    ADDITIONAL_MAIN_HAND_ATTACK,    // Effect: Grants an extra main-hand attack
    ADDITIONAL_OFF_HAND_ATTACK,     // Effect: Grants an extra off-hand attack
    ATTACK_COUNT_PRIMARY,           // Meta/Legacy?: Represents number of primary attacks
    ATTACK_COUNT_MAIN_HAND,         // Meta/Legacy?: Represents number of main-hand attacks
    ATTACK_COUNT_OFF_HAND,          // Meta/Legacy?: Represents number of off-hand attacks
    ATTACK_PENALTY_ADJUSTMENT_PRIMARY, // Meta: Modifies iterative penalties for primary attacks
    ATTACK_PENALTY_ADJUSTMENT_OFF_HAND,// Meta: Modifies iterative penalties for off-hand attacks

    // Meta / Overrides / Derivations
    NONE,                           // Meta: No type / Placeholder
    FINESSE,                        // Meta: Enables Dex-to-hit
    DEX_ATTACK,                     // Meta/Effect: Explicit Dex-to-hit bonus source?
    INITIATIVE_BONUS_OVERRIDE,      // Meta: Signals using a different ability for Initiative base
    REFLEX_SAVE_STAT_OVERRIDE,      // Meta: Signals using a different ability for Reflex base
    WILL_SAVE_STAT_OVERRIDE,        // Meta: Signals using a different ability for Will base
    FORTITUDE_SAVE_STAT_OVERRIDE,   // Meta: Signals using a different ability for Fortitude base
    OTHER_BONUS_FROM_ABILITY,       // Derivation: Generic bonus amount = ability mod
    ATTACK_BONUS_FROM_ABILITY,      // Derivation: Attack bonus amount = ability mod
    DAMAGE_BONUS_FROM_ABILITY,      // Derivation: Damage bonus amount = ability mod
    ATTACK_PENALTY_FROM_ABILITY,    // Derivation: Attack penalty amount = ability mod
    ATTACK_BONUS_FROM_LEVEL,        // Derivation: Bonus scales with total character level somehow
    DAMAGE_BONUS_FROM_LEVEL,        // Derivation: Damage scales with total character level somehow
    ATTACK_BONUS_FROM_CLASS_LEVEL,  // Derivation: Bonus scales with specific class level somehow
    DAMAGE_BONUS_FROM_CLASS_LEVEL,  // Derivation: Damage scales with specific class level somehow
    DERIVED_BONUS_FROM_LEVEL,       // Derivation: Bonus value/tiers scale with level progression
    DERIVED_PENALTY_FROM_LEVEL,     // Derivation: Penalty value/tiers scale with level progression
    DERIVED_BONUS_FROM_BAB,         // Derivation: Bonus value/tiers scale with BAB progression
    DERIVED_PENALTY_FROM_BAB,       // Derivation: Penalty value/tiers scale with BAB progression

    // Post-Calculation Modifiers (Applied to final total)
    MULTIPLY_FULL,                  // Post-Calc: Multiply the final calculated value
    DIVIDE_FULL,                    // Post-Calc: Divide the final calculated value
    ADD_FULL,                       // Post-Calc: Add to the final calculated value
    SUBTRACT_FULL,                  // Post-Calc: Subtract from the final calculated value

    // --- Stacking Category Types (Used in derivedReferenceBonusType) ---
    UNSPECIFIED_TYPE,               // Stacking: Default/Untyped category (Usually Stacks)
    ARMOR_TYPE,                     // Stacking: Category for Armor bonuses
    SHIELD_TYPE,                    // Stacking: Category for Shield bonuses
    ENHANCEMENT_TYPE,               // Stacking: Category for Enhancement bonuses
    DEFLECTION_TYPE,                // Stacking: Category for Deflection bonuses
    NATURAL_TYPE,                   // Stacking: Category for Natural Armor bonuses
    DODGE_TYPE,                     // Stacking: Category for Dodge bonuses (Stacks)
    SIZE_TYPE,                      // Stacking: Category for Size bonuses
    MORALE_TYPE,                    // Stacking: Category for Morale bonuses
    COMPETENCE_TYPE,                // Stacking: Category for Competence bonuses
    INSIGHT_TYPE,                   // Stacking: Category for Insight bonuses
    LUCK_TYPE,                      // Stacking: Category for Luck bonuses
    RACIAL_TYPE,                    // Stacking: Category for Racial bonuses
    CIRCUMSTANCE_TYPE,              // Stacking: Category for Circumstance bonuses (Stacks)
    SACRED_TYPE,                    // Stacking: Category for Sacred bonuses
    PROFANE_TYPE,                   // Stacking: Category for Profane bonuses
    ALCHEMICAL_TYPE,                // Stacking: Category for Alchemical bonuses
    PENALTY_TYPE,                   // Stacking: Category for Penalties (Same type often don't stack)

    // Legacy / Unsorted - Review if needed
    CLASS_FEATURE,                  // Meta/Legacy?: Represents source? Use BonusSourceType instead.
    RACE_FEATURE,                   // Meta/Legacy?: Represents source? Use BonusSourceType instead.
    CONCENTRATION;                  // Meta/Legacy?: Duplicate of CONCENTRATION_CHECK?

    // --- Static Sets for Checks ---
    private static final Set<UnifiedBonusType> POST_CALCULATION_MODIFIERS = EnumSet.of(
            MULTIPLY_FULL, DIVIDE_FULL, ADD_FULL, SUBTRACT_FULL
    );

    // Which *named bonus types* can apply to raw ability scores
    private static final Set<UnifiedBonusType> STAT_APPLICABLE_BONUSES = EnumSet.of(
            ENHANCEMENT, MORALE, COMPETENCE, INSIGHT, LUCK, RACIAL, SACRED, PROFANE, ALCHEMICAL, PENALTY // Size can also apply (as penalty usually)
    );

    // Which types represent a *stacking category* (usually corresponding to named bonus types)
    private static final Set<UnifiedBonusType> STACKING_CATEGORY_TYPES = EnumSet.range(UNSPECIFIED_TYPE, PENALTY_TYPE);

    // --- Methods ---

    /**
     * Checks if this type triggers a post-calculation modification of the final bonus total.
     */
    public static boolean modifiesAfterCalculation(UnifiedBonusType type) {
        return type != null && POST_CALCULATION_MODIFIERS.contains(type);
    }

    /**
     * Checks if this bonus type typically applies directly to modify a raw ability score
     * (e.g., an Enhancement bonus to Strength).
     */
    public static boolean applicableToStat(UnifiedBonusType type) {
        return type != null && STAT_APPLICABLE_BONUSES.contains(type);
    }

    /**
     * Checks if this type primarily represents a stacking category (e.g., MORALE_TYPE)
     * rather than a direct effect. Used for interpreting derivedReferenceBonusType.
     */
    public static boolean isStackingCategoryType(UnifiedBonusType type) {
        return type != null && STACKING_CATEGORY_TYPES.contains(type);
    }

    /**
     * Determines the default ability score associated with certain bonus types (mainly saves).
     * Returns NONE if no direct association.
     */
    public static AbilityType modifierApplicable(UnifiedBonusType bonusType) {
        if (bonusType == null) return AbilityType.NONE;
        switch (bonusType) {
            // Saves: ability modifiers are added by handleXxxSaveBonuses() methods
            // which support stat overrides. Returning NONE here prevents double-counting.
            case FORTITUDE_SAVE:
            case REFLEX_SAVE:
            case WILL_SAVE:
                return AbilityType.NONE;
            default:
                return AbilityType.NONE;
        }
    }
}