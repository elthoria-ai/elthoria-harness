package ai.elthoria.rules;

import ai.elthoria.services.DiceRollerService;
import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Pathfinder 1e death, dying, and stabilization rules.
 *
 * HP States:
 * - Positive HP: Healthy (normal actions)
 * - 0 HP: Disabled (staggered: one standard OR move action per turn; taking standard action deals 1 damage)
 * - Negative HP (above -CON): Dying (unconscious, loses 1 HP/round unless stabilized)
 * - HP <= -CON: Dead
 *
 * Stabilization: 10% chance per round while dying. DC 20 Constitution check (d20 + CON mod).
 * Stable: Stop losing HP, remain unconscious. Each hour: DC 20 CON check to regain consciousness.
 *
 * Gated behind the deathDying toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeathDyingService {

    private final DiceRollerService diceRollerService;
    private final RuleToggleProvider ruleToggleProvider;

    public enum HPState {
        HEALTHY("Healthy", "Normal actions available"),
        DISABLED("Disabled", "Staggered: one standard OR move action per turn. Standard action deals 1 HP self-damage."),
        DYING("Dying", "Unconscious. Loses 1 HP per round unless stabilized. 10% chance to stabilize each round."),
        STABLE("Stable", "Unconscious but no longer losing HP. Con check each hour to wake."),
        DEAD("Dead", "HP at or below negative Constitution score.");

        private final String name;
        private final String description;

        HPState(String name, String description) {
            this.name = name;
            this.description = description;
        }

        public String getDisplayName() { return name; }
        public String getDescription() { return description; }
    }

    /**
     * Determine HP state given current HP and Constitution score.
     */
    public HPState getHPState(int currentHP, int constitutionScore, boolean isStable) {
        if (currentHP > 0) {
            return HPState.HEALTHY;
        } else if (currentHP == 0) {
            return HPState.DISABLED;
        } else if (currentHP <= -constitutionScore) {
            return HPState.DEAD;
        } else if (isStable) {
            return HPState.STABLE;
        } else {
            return HPState.DYING;
        }
    }

    /**
     * Process a round of dying: lose 1 HP, check for stabilization.
     * Returns the round result including new HP and whether stabilized.
     */
    public DyingRoundResult processDyingRound(int currentHP, int constitutionScore, int constitutionModifier) {
        // Lose 1 HP
        int newHP = currentHP - 1;

        // Check for death
        if (newHP <= -constitutionScore) {
            return DyingRoundResult.builder()
                    .previousHP(currentHP)
                    .newHP(newHP)
                    .stabilized(false)
                    .dead(true)
                    .message(String.format("Died at %d HP (negative CON threshold: -%d)", newHP, constitutionScore))
                    .build();
        }

        // Stabilization check: DC 20 Constitution check
        // d20 + CON modifier >= 20 (which approximates the 10% at low CON mods)
        int d20 = diceRollerService.rollDie(20);
        int stabilizationCheck = d20 + constitutionModifier;
        boolean stabilized = stabilizationCheck >= 20;

        String message;
        if (stabilized) {
            message = String.format("Stabilized! (d20=%d + CON mod %d = %d vs DC 20). HP: %d",
                    d20, constitutionModifier, stabilizationCheck, newHP);
        } else {
            message = String.format("Failed to stabilize (d20=%d + CON mod %d = %d vs DC 20). Lost 1 HP, now at %d",
                    d20, constitutionModifier, stabilizationCheck, newHP);
        }

        return DyingRoundResult.builder()
                .previousHP(currentHP)
                .newHP(newHP)
                .stabilized(stabilized)
                .dead(false)
                .stabilizationRoll(d20)
                .stabilizationTotal(stabilizationCheck)
                .message(message)
                .build();
    }

    /**
     * Process a stable character trying to wake up (hourly Con check).
     */
    public WakeUpResult processWakeUpCheck(int currentHP, int constitutionModifier) {
        int d20 = diceRollerService.rollDie(20);
        int total = d20 + constitutionModifier;
        boolean wokeUp = total >= 20;

        return WakeUpResult.builder()
                .d20Roll(d20)
                .total(total)
                .wokeUp(wokeUp)
                .message(wokeUp
                        ? String.format("Regained consciousness! (d20=%d + CON %d = %d vs DC 20)", d20, constitutionModifier, total)
                        : String.format("Still unconscious (d20=%d + CON %d = %d vs DC 20). Check again in 1 hour.", d20, constitutionModifier, total))
                .build();
    }

    /**
     * Check if taking a standard action while disabled causes self-damage.
     */
    public DisabledActionResult processDisabledAction(int currentHP, boolean isStrenuous) {
        if (currentHP != 0) {
            return DisabledActionResult.builder()
                    .hpLost(0)
                    .newHP(currentHP)
                    .message("Not disabled; normal action allowed")
                    .build();
        }

        if (isStrenuous) {
            int newHP = currentHP - 1;
            return DisabledActionResult.builder()
                    .hpLost(1)
                    .newHP(newHP)
                    .message("Took strenuous action while disabled: lost 1 HP, now dying at " + newHP)
                    .build();
        }

        return DisabledActionResult.builder()
                .hpLost(0)
                .newHP(currentHP)
                .message("Non-strenuous action while disabled: no HP loss")
                .build();
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isDeathDyingEnabled(gameId);
    }

    @Data
    @Builder
    public static class DyingRoundResult {
        private int previousHP;
        private int newHP;
        private boolean stabilized;
        private boolean dead;
        private int stabilizationRoll;
        private int stabilizationTotal;
        private String message;
    }

    @Data
    @Builder
    public static class WakeUpResult {
        private int d20Roll;
        private int total;
        private boolean wokeUp;
        private String message;
    }

    @Data
    @Builder
    public static class DisabledActionResult {
        private int hpLost;
        private int newHP;
        private String message;
    }
}
