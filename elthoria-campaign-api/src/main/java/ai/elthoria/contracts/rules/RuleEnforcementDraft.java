package ai.elthoria.contracts.rules;

/**
 * Provider-neutral update input for per-game rule configuration.
 */
public record RuleEnforcementDraft(
        Long id,
        Long gameId,
        Boolean classFeatures,
        Boolean spellSlots,
        Boolean racialTraits,
        Boolean featPrerequisites,
        Boolean xpLeveling,
        Boolean combatResolution,
        Boolean actionEconomy,
        Boolean combatManeuvers,
        Boolean attacksOfOpportunity,
        Boolean grappleStateMachine,
        Boolean damageReduction,
        Boolean deathDying,
        Boolean metamagic,
        Boolean arcaneSpellFailure,
        Boolean encumbrance,
        Boolean sizeModifiers
) {
}
