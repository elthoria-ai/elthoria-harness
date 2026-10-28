package ai.elthoria.rules;

import ai.elthoria.services.DiceRollerService;
import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Pathfinder 1e combat resolution pipeline.
 * Handles: standard vs full attack, iterative attacks, flanking, charge,
 * and full attack resolution with d20 rolls against target AC.
 *
 * Gated behind the combatResolution toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CombatResolutionService {

    private final DiceRollerService diceRollerService;
    private final RuleToggleProvider ruleToggleProvider;

    // --- Attack Resolution ---

    /**
     * Resolve a single attack roll.
     */
    public AttackRollResult resolveAttack(int attackBonus, int targetAC,
                                          int critRange, int critMultiplier,
                                          int damageDiceCount, int damageDieSides, int damageBonus) {
        validateAttack(attackBonus, targetAC, critRange, critMultiplier,
                damageDiceCount, damageDieSides, damageBonus);
        int d20 = diceRollerService.rollDie(20);
        int totalAttack = d20 + attackBonus;
        boolean naturalTwenty = (d20 == 20);
        boolean naturalOne = (d20 == 1);
        boolean hit = naturalOne ? false : (naturalTwenty || totalAttack >= targetAC);
        boolean critThreat = hit && d20 >= critRange;

        int damage = 0;
        boolean critConfirmed = false;
        Integer confirmationRoll = null;
        List<Integer> damageRolls = new ArrayList<>();

        if (hit) {
            damage = rollDamage(damageDiceCount, damageDieSides, damageBonus, damageRolls);

            if (critThreat) {
                // Preserve primary -> base damage -> confirmation -> extra damage roll order.
                confirmationRoll = diceRollerService.rollDie(20);
                int confirmTotal = confirmationRoll + attackBonus;
                critConfirmed = confirmationRoll != 1 && (confirmationRoll == 20 || confirmTotal >= targetAC);

                if (critConfirmed) {
                    // Critical multiplier applies to base damage
                    int extraMultiplier = critMultiplier - 1;
                    for (int i = 0; i < extraMultiplier; i++) {
                        damage += rollDamage(damageDiceCount, damageDieSides, damageBonus, damageRolls);
                    }
                }
            }
        }

        return AttackRollResult.builder()
                .d20Roll(d20)
                .attackBonus(attackBonus)
                .totalAttackRoll(totalAttack)
                .targetAC(targetAC)
                .hit(hit)
                .naturalTwenty(naturalTwenty)
                .naturalOne(naturalOne)
                .criticalThreat(critThreat)
                .criticalConfirmed(critConfirmed)
                .confirmationRoll(confirmationRoll)
                .damageRolls(List.copyOf(damageRolls))
                .damage(damage)
                .build();
    }

    /**
     * Resolve a full attack action: all iterative attacks + off-hand attacks.
     */
    public FullAttackResult resolveFullAttack(FullAttackRequest request) {
        validateFullAttack(request);
        List<AttackRollResult> results = new ArrayList<>();
        int totalDamage = 0;

        // Main hand iterative attacks
        for (int bonus : request.getMainHandAttackBonuses()) {
            int finalBonus = bonus + request.getSituationalBonus();
            AttackRollResult result = resolveAttack(
                    finalBonus, request.getTargetAC(),
                    request.getMainHandCritRange(), request.getMainHandCritMultiplier(),
                    request.getMainHandDamageDice(), request.getMainHandDamageSides(),
                    request.getMainHandDamageBonus()
            );
            results.add(result);
            if (result.isHit()) totalDamage += result.getDamage();
        }

        // Off-hand attacks (if dual wielding)
        if (request.getOffHandAttackBonuses() != null) {
            for (int bonus : request.getOffHandAttackBonuses()) {
                int finalBonus = bonus + request.getSituationalBonus();
                AttackRollResult result = resolveAttack(
                        finalBonus, request.getTargetAC(),
                        request.getOffHandCritRange(), request.getOffHandCritMultiplier(),
                        request.getOffHandDamageDice(), request.getOffHandDamageSides(),
                        request.getOffHandDamageBonus()
                );
                results.add(result);
                if (result.isHit()) totalDamage += result.getDamage();
            }
        }

        return FullAttackResult.builder()
                .attacks(results)
                .totalDamage(totalDamage)
                .hitsLanded((int) results.stream().filter(AttackRollResult::isHit).count())
                .totalAttacks(results.size())
                .build();
    }

    /**
     * Calculate charge attack bonus: +2 attack, -2 AC.
     */
    public ChargeModifiers getChargeModifiers() {
        return ChargeModifiers.builder()
                .attackBonus(2)
                .acPenalty(-2)
                .description("+2 attack, -2 AC, must move at least 10 ft in straight line")
                .build();
    }

    /**
     * Flanking bonus: +2 to attack rolls.
     */
    public int getFlankingBonus() {
        return 2;
    }

    /**
     * Check if combat resolution is enabled for a game.
     */
    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isCombatResolutionEnabled(gameId);
    }

    private static void validateAttack(int attackBonus, int targetAC, int critRange, int critMultiplier,
                                       int damageDiceCount, int damageDieSides, int damageBonus) {
        requireRange("attack bonus", attackBonus, -1_000, 1_000);
        requireRange("target AC", targetAC, -10_000, 10_000);
        requireRange("critical range", critRange, 2, 20);
        requireRange("critical multiplier", critMultiplier, 2, 4);
        requireRange("damage dice", damageDiceCount, 1, 20);
        requireRange("damage sides", damageDieSides, 2, 1_000);
        requireRange("damage bonus", damageBonus, -10_000, 10_000);
    }

    private static void validateFullAttack(FullAttackRequest request) {
        if (request == null || request.getMainHandAttackBonuses() == null) {
            throw new IllegalArgumentException("Full attack requires main-hand attack bonuses");
        }
        requireRange("target AC", request.getTargetAC(), -10_000, 10_000);
        requireRange("situational bonus", request.getSituationalBonus(), -1_000, 1_000);
        // Validate every used profile before rolling even the first attack.
        for (Integer bonus : request.getMainHandAttackBonuses()) {
            validateAttack(combinedAttackBonus(bonus, request.getSituationalBonus()), request.getTargetAC(),
                    request.getMainHandCritRange(), request.getMainHandCritMultiplier(),
                    request.getMainHandDamageDice(), request.getMainHandDamageSides(),
                    request.getMainHandDamageBonus());
        }
        if (request.getOffHandAttackBonuses() != null) {
            for (Integer bonus : request.getOffHandAttackBonuses()) {
                validateAttack(combinedAttackBonus(bonus, request.getSituationalBonus()), request.getTargetAC(),
                        request.getOffHandCritRange(), request.getOffHandCritMultiplier(),
                        request.getOffHandDamageDice(), request.getOffHandDamageSides(),
                        request.getOffHandDamageBonus());
            }
        }
    }

    private static int combinedAttackBonus(Integer bonus, int situationalBonus) {
        if (bonus == null) {
            throw new IllegalArgumentException("Attack bonus must not be null");
        }
        requireRange("attack bonus", bonus, -1_000, 1_000);
        return bonus + situationalBonus;
    }

    private static void requireRange(String name, int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(name + " must be between " + minimum + " and " + maximum);
        }
    }

    private int rollDamage(int diceCount, int dieSides, int bonus, List<Integer> damageRolls) {
        int total = bonus;
        for (int i = 0; i < diceCount; i++) {
            int roll = diceRollerService.rollDie(dieSides);
            damageRolls.add(roll);
            total += roll;
        }
        return Math.max(1, total); // Preserve the generic resolver's existing minimum-damage behavior.
    }

    // --- Inner DTOs ---

    @Data
    @Builder
    public static class AttackRollResult {
        private int d20Roll;
        private int attackBonus;
        private int totalAttackRoll;
        private int targetAC;
        private boolean hit;
        private boolean naturalTwenty;
        private boolean naturalOne;
        private boolean criticalThreat;
        private boolean criticalConfirmed;
        private Integer confirmationRoll; // Raw d20, null when no confirmation was rolled.
        private List<Integer> damageRolls; // Immutable raw dice in roll order, including critical extra dice.
        private int damage;
    }

    @Data
    @Builder
    public static class FullAttackRequest {
        private List<Integer> mainHandAttackBonuses; // iterative: [+15, +10, +5]
        private int mainHandCritRange;      // e.g., 19 for 19-20
        private int mainHandCritMultiplier; // e.g., 2 for x2
        private int mainHandDamageDice;     // e.g., 1 for 1d8
        private int mainHandDamageSides;    // e.g., 8 for 1d8
        private int mainHandDamageBonus;    // flat damage bonus

        private List<Integer> offHandAttackBonuses; // null if not dual wielding
        private int offHandCritRange;
        private int offHandCritMultiplier;
        private int offHandDamageDice;
        private int offHandDamageSides;
        private int offHandDamageBonus;

        private int targetAC;
        private int situationalBonus; // flanking, charge, etc.
    }

    @Data
    @Builder
    public static class FullAttackResult {
        private List<AttackRollResult> attacks;
        private int totalDamage;
        private int hitsLanded;
        private int totalAttacks;
    }

    @Data
    @Builder
    public static class ChargeModifiers {
        private int attackBonus;
        private int acPenalty;
        private String description;
    }
}
