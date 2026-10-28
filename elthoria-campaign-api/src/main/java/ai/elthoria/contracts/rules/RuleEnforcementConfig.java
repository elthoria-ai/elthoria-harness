package ai.elthoria.contracts.rules;

/**
 * Provider-neutral per-game rule configuration exposed to Play and Studio.
 */
public record RuleEnforcementConfig(
        Long id,
        Long gameId,
        boolean classFeatures,
        boolean spellSlots,
        boolean racialTraits,
        boolean featPrerequisites,
        boolean xpLeveling,
        boolean combatResolution,
        boolean actionEconomy,
        boolean combatManeuvers,
        boolean attacksOfOpportunity,
        boolean grappleStateMachine,
        boolean damageReduction,
        boolean deathDying,
        boolean metamagic,
        boolean arcaneSpellFailure,
        boolean encumbrance,
        boolean sizeModifiers
) {
}
