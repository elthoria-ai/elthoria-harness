package ai.elthoria.models.items;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Ability;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Optional;

@Entity
@Table(name = "weapon_attacks")
@Getter
@Setter
@NoArgsConstructor
public class WeaponAttack {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne()
    @JoinColumn(name = "attacker_id")
    private RPGCharacter attacker;

    @ManyToOne()
    @JoinColumn(name = "weapon_id")
    private Weapon weapon;

    private int targetAC;
    private int attackBonus;
    private int additionalAttackBonus;
    private int additionalDamageBonus;

    private int attackRoll;
    private int totalAttackRoll;
    private boolean isHit;
    private boolean isCriticalThreat;
    private boolean isCriticalHit;
    private int damageRoll;
    private int totalDamage;

    @Enumerated(EnumType.STRING)
    private DamageType damageType;

    private LocalDateTime timestamp;

    private boolean isRangedAttack;
    private int range;
    private int rangePenalty;

    private boolean isOffHand;
    private static final int OFF_HAND_PENALTY = -4;

    @Transient
    private final Random random = new Random();

    @Builder
    public WeaponAttack(int additionalAttackBonus, int additionalDamageBonus, int attackBonus, RPGCharacter attacker, int attackRoll, int damageRoll, DamageType damageType, Long id, boolean isCriticalHit, boolean isCriticalThreat, boolean isHit, boolean isOffHand, boolean isRangedAttack, int range, int rangePenalty, int targetAC, LocalDateTime timestamp, int totalAttackRoll, int totalDamage, Weapon weapon) {
        this.additionalAttackBonus = additionalAttackBonus;
        this.additionalDamageBonus = additionalDamageBonus;
        this.attackBonus = attackBonus;
        this.attacker = attacker;
        this.attackRoll = attackRoll;
        this.damageRoll = damageRoll;
        this.damageType = damageType;
        this.id = id;
        this.isCriticalHit = isCriticalHit;
        this.isCriticalThreat = isCriticalThreat;
        this.isHit = isHit;
        this.isOffHand = isOffHand;
        this.isRangedAttack = isRangedAttack;
        this.range = range;
        this.rangePenalty = rangePenalty;
        this.targetAC = targetAC;
        this.timestamp = timestamp;
        this.totalAttackRoll = totalAttackRoll;
        this.totalDamage = totalDamage;
        this.weapon = weapon;
    }

    public int getTotalAttackBonus() {
        int offHandPenalty = isOffHand ? OFF_HAND_PENALTY : 0;
        if (isRangedAttack) {
            calculateRangePenalty();
            return attackBonus + additionalAttackBonus + rangePenalty + offHandPenalty;
        } else {
            return attackBonus + additionalAttackBonus + offHandPenalty;
        }
    }

    public int getTotalCritBonus() {
        int offHandPenalty = isOffHand ? OFF_HAND_PENALTY : 0;
        int critConfirmTotal = attackBonus + additionalAttackBonus + offHandPenalty;
        if (isRangedAttack) {
            critConfirmTotal += rangePenalty;
        }

        return critConfirmTotal;
    }

    public void performAttack() {
        attackRoll = rollD20();
        totalAttackRoll = attackRoll + getTotalAttackBonus();

        isHit = totalAttackRoll >= targetAC;
        isCriticalThreat = attackRoll >= weapon.getCriticalRange();

        if (isCriticalThreat) {
            int critConfirmRoll = rollD20();
            int critConfirmTotal = critConfirmRoll + getTotalCritBonus();
            isCriticalHit = critConfirmTotal >= targetAC;
        }

        if (isHit) {
            rollDamage();
        }
    }

    private void calculateRangePenalty() {
        int rangeIncrement = (range / weapon.getRange());
        if (weapon.isThrown() && rangeIncrement <= 5) {
            rangePenalty = (rangeIncrement - 1) * -2;
        } else {
            rangePenalty = Math.min(rangeIncrement * -2, -10);
        }
    }

    private void rollDamage() {
        damageRoll = weapon.rollDamage();
        int damageBonus = getDamageStatModifier() + additionalDamageBonus;

        totalDamage = damageRoll + damageBonus;

        if (isCriticalHit) {
            for (int i = 1; i < weapon.getCriticalMultiplier(); i++) {
                totalDamage += weapon.rollDamage() + damageBonus;
            }
        }
    }

    private int getDamageStatModifier() {
        if (weapon.addsDexterityToDamage()) {
            int strengthMod = getAbilityModifier(AbilityType.STRENGTH);
            int dexterityMod = getAbilityModifier(AbilityType.DEXTERITY);
            return Math.max(strengthMod, dexterityMod);
        } else if (!isRangedAttack) {
            return getAbilityModifier(AbilityType.STRENGTH);
        } else {
            return 0; // Most ranged weapons don't add ability modifier to damage
        }
    }

    private int getAbilityModifier(AbilityType abilityType) {
        Optional<Ability> abilityOpt = attacker.getStatBlock().getAbilities().stream()
                .filter(a -> a.getType() == abilityType)
                .findFirst();
        if (abilityOpt.isPresent()) {
            int totalScore = abilityOpt.get().getTotalScore();
            return (int) Math.floor((totalScore - 10) / 2.0);
        }
        return 0;
    }

    private int rollD20() {
        return random.nextInt(20) + 1;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        result.append("Attack Roll: ").append(attackRoll).append(" + ")
                .append(attackBonus + additionalAttackBonus);
        if (isRangedAttack) {
            result.append(" + ").append(rangePenalty).append(" (range penalty)");
        }
        if (isOffHand) {
            result.append(" + ").append(OFF_HAND_PENALTY).append(" (off-hand penalty)");
        }
        result.append(" = ").append(totalAttackRoll).append("\n");

        if (isHit) {
            result.append("Hit! ");
            if (isCriticalHit) {
                result.append("Critical Hit! ");
            }
            result.append("Damage: ").append(totalDamage).append(" ").append(damageType).append("\n");
        } else {
            result.append("Miss!\n");
        }

        return result.toString();
    }
}
