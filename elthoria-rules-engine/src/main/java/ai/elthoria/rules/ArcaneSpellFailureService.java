package ai.elthoria.rules;

import ai.elthoria.services.DiceRollerService;
import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Pathfinder 1e arcane spell failure chance enforcement.
 * When an arcane caster (Wizard, Sorcerer, Bard, Magus, etc.) casts a spell with somatic
 * components while wearing armor or using a shield, there is a percentage chance of spell failure.
 *
 * Failure chances by armor type:
 * - Padded: 5%        - Leather: 10%       - Studded Leather: 15%
 * - Chain Shirt: 20%  - Hide: 20%          - Scale Mail: 25%
 * - Chainmail: 30%    - Breastplate: 25%   - Splint Mail: 40%
 * - Banded Mail: 35%  - Half-Plate: 40%    - Full Plate: 35%
 * - Buckler: 5%       - Light Shield: 5%   - Heavy Shield: 15%
 * - Tower Shield: 50%
 *
 * Mithral reduces ASF by 10%. Some class features (e.g., Bard medium armor) may negate this.
 *
 * Gated behind the arcaneSpellFailure toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ArcaneSpellFailureService {

    private final DiceRollerService diceRollerService;
    private final RuleToggleProvider ruleToggleProvider;

    /**
     * Roll for arcane spell failure.
     * @param failureChance Total ASF % (armor + shield, after reductions)
     * @param hasSomaticComponent Whether the spell has a somatic component
     * @param isArcane Whether the caster is an arcane caster
     * @return Result of the ASF check
     */
    public ArcaneSpellFailureResult checkSpellFailure(int failureChance,
                                                       boolean hasSomaticComponent,
                                                       boolean isArcane) {
        // Non-arcane casters and spells without somatic components don't check
        if (!isArcane || !hasSomaticComponent || failureChance <= 0) {
            return ArcaneSpellFailureResult.builder()
                    .checked(false)
                    .failed(false)
                    .percentRoll(0)
                    .failureChance(failureChance)
                    .message("No arcane spell failure check required")
                    .build();
        }

        // Roll d100
        int roll = diceRollerService.rollDie(100);
        boolean failed = roll <= failureChance;

        return ArcaneSpellFailureResult.builder()
                .checked(true)
                .failed(failed)
                .percentRoll(roll)
                .failureChance(failureChance)
                .message(failed
                        ? String.format("Arcane spell failure! Rolled %d vs %d%% ASF. Spell is lost.", roll, failureChance)
                        : String.format("Arcane spell failure check passed. Rolled %d vs %d%% ASF.", roll, failureChance))
                .build();
    }

    /**
     * Calculate total ASF from armor and shield.
     */
    public int calculateTotalASF(int armorASF, int shieldASF, boolean mithralArmor, boolean mithralShield) {
        int adjustedArmorASF = mithralArmor ? Math.max(0, armorASF - 10) : armorASF;
        int adjustedShieldASF = mithralShield ? Math.max(0, shieldASF - 10) : shieldASF;
        return adjustedArmorASF + adjustedShieldASF;
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isArcaneSpellFailureEnabled(gameId);
    }

    @Data
    @Builder
    public static class ArcaneSpellFailureResult {
        private boolean checked;
        private boolean failed;
        private int percentRoll;
        private int failureChance;
        private String message;
    }
}
