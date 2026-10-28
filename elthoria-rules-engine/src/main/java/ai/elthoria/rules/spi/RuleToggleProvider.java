package ai.elthoria.rules.spi;

/**
 * Application-supplied rule configuration boundary.
 *
 * <p>The rules engine owns the capability contract while executable hosts decide
 * where feature state is stored. A standalone host can provide an in-memory
 * implementation; Elthoria's application adapter persists the values per game.</p>
 */
@FunctionalInterface
public interface RuleToggleProvider {

    boolean isEnabled(Long gameId, RuleFeature feature);

    default boolean isClassFeaturesEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.CLASS_FEATURES);
    }

    default boolean isSpellSlotsEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.SPELL_SLOTS);
    }

    default boolean isRacialTraitsEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.RACIAL_TRAITS);
    }

    default boolean isFeatPrerequisitesEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.FEAT_PREREQUISITES);
    }

    default boolean isXpLevelingEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.XP_LEVELING);
    }

    default boolean isCombatResolutionEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.COMBAT_RESOLUTION);
    }

    default boolean isActionEconomyEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.ACTION_ECONOMY);
    }

    default boolean isCombatManeuversEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.COMBAT_MANEUVERS);
    }

    default boolean isAttacksOfOpportunityEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.ATTACKS_OF_OPPORTUNITY);
    }

    default boolean isGrappleStateMachineEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.GRAPPLE_STATE_MACHINE);
    }

    default boolean isDamageReductionEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.DAMAGE_REDUCTION);
    }

    default boolean isDeathDyingEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.DEATH_DYING);
    }

    default boolean isMetamagicEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.METAMAGIC);
    }

    default boolean isArcaneSpellFailureEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.ARCANE_SPELL_FAILURE);
    }

    default boolean isEncumbranceEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.ENCUMBRANCE);
    }

    default boolean isSizeModifiersEnabled(Long gameId) {
        return isEnabled(gameId, RuleFeature.SIZE_MODIFIERS);
    }

    enum RuleFeature {
        CLASS_FEATURES,
        SPELL_SLOTS,
        RACIAL_TRAITS,
        FEAT_PREREQUISITES,
        XP_LEVELING,
        COMBAT_RESOLUTION,
        ACTION_ECONOMY,
        COMBAT_MANEUVERS,
        ATTACKS_OF_OPPORTUNITY,
        GRAPPLE_STATE_MACHINE,
        DAMAGE_REDUCTION,
        DEATH_DYING,
        METAMAGIC,
        ARCANE_SPELL_FAILURE,
        ENCUMBRANCE,
        SIZE_MODIFIERS
    }
}
