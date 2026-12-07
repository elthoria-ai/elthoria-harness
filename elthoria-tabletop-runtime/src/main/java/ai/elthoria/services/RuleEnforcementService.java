package ai.elthoria.services;

import ai.elthoria.models.Game;
import ai.elthoria.models.RuleEnforcementConfig;
import ai.elthoria.models.dto.RuleEnforcementConfigDTO;
import ai.elthoria.rules.spi.RuleToggleProvider;
import ai.elthoria.rules.spi.RuleToggleProvider.RuleFeature;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.RuleEnforcementConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service for managing per-game rule enforcement configuration.
 * Provides a convenience method isEnabled(gameId, toggle) for use by all rule subsystem services.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RuleEnforcementService implements RuleToggleProvider {

    private final RuleEnforcementConfigRepository configRepository;
    private final GameRepository gameRepository;

    /**
     * Get config for a game, creating a default (all-off) config if none exists.
     */
    public RuleEnforcementConfigDTO getConfigForGame(Long gameId) {
        RuleEnforcementConfig config = getOrCreateConfig(gameId);
        return config.mapToDTO();
    }

    /**
     * Update the config for a game.
     */
    public RuleEnforcementConfigDTO updateConfig(Long gameId, RuleEnforcementConfigDTO dto) {
        RuleEnforcementConfig config = getOrCreateConfig(gameId);
        config.updateFromDTO(dto);
        config = configRepository.save(config);
        log.info("Updated rule enforcement config for game {}: {}", gameId, dto);
        return config.mapToDTO();
    }

    /**
     * Toggle a single rule subsystem on or off.
     */
    public RuleEnforcementConfigDTO toggleRule(Long gameId, String ruleName, boolean enabled) {
        RuleEnforcementConfig config = getOrCreateConfig(gameId);
        switch (ruleName) {
            case "classFeatures": config.setClassFeatures(enabled); break;
            case "spellSlots": config.setSpellSlots(enabled); break;
            case "racialTraits": config.setRacialTraits(enabled); break;
            case "featPrerequisites": config.setFeatPrerequisites(enabled); break;
            case "xpLeveling": config.setXpLeveling(enabled); break;
            case "combatResolution": config.setCombatResolution(enabled); break;
            case "actionEconomy": config.setActionEconomy(enabled); break;
            case "combatManeuvers": config.setCombatManeuvers(enabled); break;
            case "attacksOfOpportunity": config.setAttacksOfOpportunity(enabled); break;
            case "grappleStateMachine": config.setGrappleStateMachine(enabled); break;
            case "damageReduction": config.setDamageReduction(enabled); break;
            case "deathDying": config.setDeathDying(enabled); break;
            case "metamagic": config.setMetamagic(enabled); break;
            case "arcaneSpellFailure": config.setArcaneSpellFailure(enabled); break;
            case "encumbrance": config.setEncumbrance(enabled); break;
            case "sizeModifiers": config.setSizeModifiers(enabled); break;
            default:
                throw new IllegalArgumentException("Unknown rule name: " + ruleName);
        }
        config = configRepository.save(config);
        log.info("Toggled rule '{}' to {} for game {}", ruleName, enabled, gameId);
        return config.mapToDTO();
    }

    // --- Convenience query methods used by rule subsystem services ---

    @Override
    public boolean isEnabled(Long gameId, RuleFeature feature) {
        return switch (feature) {
            case CLASS_FEATURES -> isClassFeaturesEnabled(gameId);
            case SPELL_SLOTS -> isSpellSlotsEnabled(gameId);
            case RACIAL_TRAITS -> isRacialTraitsEnabled(gameId);
            case FEAT_PREREQUISITES -> isFeatPrerequisitesEnabled(gameId);
            case XP_LEVELING -> isXpLevelingEnabled(gameId);
            case COMBAT_RESOLUTION -> isCombatResolutionEnabled(gameId);
            case ACTION_ECONOMY -> isActionEconomyEnabled(gameId);
            case COMBAT_MANEUVERS -> isCombatManeuversEnabled(gameId);
            case ATTACKS_OF_OPPORTUNITY -> isAttacksOfOpportunityEnabled(gameId);
            case GRAPPLE_STATE_MACHINE -> isGrappleStateMachineEnabled(gameId);
            case DAMAGE_REDUCTION -> isDamageReductionEnabled(gameId);
            case DEATH_DYING -> isDeathDyingEnabled(gameId);
            case METAMAGIC -> isMetamagicEnabled(gameId);
            case ARCANE_SPELL_FAILURE -> isArcaneSpellFailureEnabled(gameId);
            case ENCUMBRANCE -> isEncumbranceEnabled(gameId);
            case SIZE_MODIFIERS -> isSizeModifiersEnabled(gameId);
        };
    }

    public boolean isClassFeaturesEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isClassFeatures();
    }

    public boolean isSpellSlotsEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isSpellSlots();
    }

    public boolean isRacialTraitsEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isRacialTraits();
    }

    public boolean isFeatPrerequisitesEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isFeatPrerequisites();
    }

    public boolean isXpLevelingEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isXpLeveling();
    }

    public boolean isCombatResolutionEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isCombatResolution();
    }

    public boolean isActionEconomyEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isActionEconomy();
    }

    public boolean isCombatManeuversEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isCombatManeuvers();
    }

    public boolean isAttacksOfOpportunityEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isAttacksOfOpportunity();
    }

    public boolean isGrappleStateMachineEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isGrappleStateMachine();
    }

    public boolean isDamageReductionEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isDamageReduction();
    }

    public boolean isDeathDyingEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isDeathDying();
    }

    public boolean isMetamagicEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isMetamagic();
    }

    public boolean isArcaneSpellFailureEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isArcaneSpellFailure();
    }

    public boolean isEncumbranceEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isEncumbrance();
    }

    public boolean isSizeModifiersEnabled(Long gameId) {
        return getOrCreateConfig(gameId).isSizeModifiers();
    }

    private RuleEnforcementConfig getOrCreateConfig(Long gameId) {
        Optional<RuleEnforcementConfig> existing = configRepository.findByGameId(gameId);
        if (existing.isPresent()) {
            return existing.get();
        }

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found: " + gameId));

        RuleEnforcementConfig config = RuleEnforcementConfig.builder()
                .game(game)
                .build();
        return configRepository.save(config);
    }
}
