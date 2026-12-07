package ai.elthoria.application.adapter;

import ai.elthoria.application.port.RuleConfigurationPort;
import ai.elthoria.contracts.rules.RuleEnforcementConfig;
import ai.elthoria.contracts.rules.RuleEnforcementDraft;
import ai.elthoria.models.dto.RuleEnforcementConfigDTO;
import ai.elthoria.services.RuleEnforcementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compatibility adapter that keeps the persistence-backed rule configuration
 * behind a reusable provider-neutral port.
 */
@Service
@RequiredArgsConstructor
public class RuleConfigurationAdapter implements RuleConfigurationPort {

    private final RuleEnforcementService ruleService;

    @Override
    public RuleEnforcementConfig get(Long gameId) {
        return map(ruleService.getConfigForGame(gameId));
    }

    @Override
    public RuleEnforcementConfig update(Long gameId, RuleEnforcementDraft draft) {
        return map(ruleService.updateConfig(gameId, toDto(draft)));
    }

    @Override
    public RuleEnforcementConfig toggle(Long gameId, String ruleName, boolean enabled) {
        return map(ruleService.toggleRule(gameId, ruleName, enabled));
    }

    @Override
    public boolean isEnabled(Long gameId, String ruleName) {
        return switch (ruleName) {
            case "classFeatures" -> ruleService.isClassFeaturesEnabled(gameId);
            case "spellSlots" -> ruleService.isSpellSlotsEnabled(gameId);
            case "racialTraits" -> ruleService.isRacialTraitsEnabled(gameId);
            case "featPrerequisites" -> ruleService.isFeatPrerequisitesEnabled(gameId);
            case "xpLeveling" -> ruleService.isXpLevelingEnabled(gameId);
            case "combatResolution" -> ruleService.isCombatResolutionEnabled(gameId);
            case "actionEconomy" -> ruleService.isActionEconomyEnabled(gameId);
            case "combatManeuvers" -> ruleService.isCombatManeuversEnabled(gameId);
            case "attacksOfOpportunity" -> ruleService.isAttacksOfOpportunityEnabled(gameId);
            case "grappleStateMachine" -> ruleService.isGrappleStateMachineEnabled(gameId);
            case "damageReduction" -> ruleService.isDamageReductionEnabled(gameId);
            case "deathDying" -> ruleService.isDeathDyingEnabled(gameId);
            case "metamagic" -> ruleService.isMetamagicEnabled(gameId);
            case "arcaneSpellFailure" -> ruleService.isArcaneSpellFailureEnabled(gameId);
            case "encumbrance" -> ruleService.isEncumbranceEnabled(gameId);
            case "sizeModifiers" -> ruleService.isSizeModifiersEnabled(gameId);
            default -> throw new IllegalArgumentException("Unknown rule name: " + ruleName);
        };
    }

    private static RuleEnforcementConfigDTO toDto(RuleEnforcementDraft draft) {
        if (draft == null) {
            return new RuleEnforcementConfigDTO();
        }
        return RuleEnforcementConfigDTO.builder()
                .id(draft.id())
                .gameId(draft.gameId())
                .classFeatures(value(draft.classFeatures()))
                .spellSlots(value(draft.spellSlots()))
                .racialTraits(value(draft.racialTraits()))
                .featPrerequisites(value(draft.featPrerequisites()))
                .xpLeveling(value(draft.xpLeveling()))
                .combatResolution(value(draft.combatResolution()))
                .actionEconomy(value(draft.actionEconomy()))
                .combatManeuvers(value(draft.combatManeuvers()))
                .attacksOfOpportunity(value(draft.attacksOfOpportunity()))
                .grappleStateMachine(value(draft.grappleStateMachine()))
                .damageReduction(value(draft.damageReduction()))
                .deathDying(value(draft.deathDying()))
                .metamagic(value(draft.metamagic()))
                .arcaneSpellFailure(value(draft.arcaneSpellFailure()))
                .encumbrance(value(draft.encumbrance()))
                .sizeModifiers(value(draft.sizeModifiers()))
                .build();
    }

    private static boolean value(Boolean flag) {
        return Boolean.TRUE.equals(flag);
    }

    private static RuleEnforcementConfig map(RuleEnforcementConfigDTO config) {
        return new RuleEnforcementConfig(
                config.getId(),
                config.getGameId(),
                config.isClassFeatures(),
                config.isSpellSlots(),
                config.isRacialTraits(),
                config.isFeatPrerequisites(),
                config.isXpLeveling(),
                config.isCombatResolution(),
                config.isActionEconomy(),
                config.isCombatManeuvers(),
                config.isAttacksOfOpportunity(),
                config.isGrappleStateMachine(),
                config.isDamageReduction(),
                config.isDeathDying(),
                config.isMetamagic(),
                config.isArcaneSpellFailure(),
                config.isEncumbrance(),
                config.isSizeModifiers());
    }
}
