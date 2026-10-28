package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import ai.elthoria.util.BonusCalculator;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Entity
@Table(name = "calculated_bonuses")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CalculatedBonus {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private double totalBonus;
    private double totalPenalty;

    @OneToMany(mappedBy = "calculatedBonus", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BonusDice> bonusDice = new ArrayList<>();

    @OneToMany()
    private List<BonusSource> appliedBonuses;

    @OneToMany()
    private List<BonusSource> ignoredBonuses;

    public CalculatedBonus(double totalBonus, double totalPenalty, List<BonusSource> appliedBonuses, List<BonusSource> ignoredBonuses) {
        this.totalBonus = totalBonus;
        this.totalPenalty = Double.isNaN(totalPenalty) ? 0.0 : totalPenalty;
        this.appliedBonuses = appliedBonuses;
        this.ignoredBonuses = ignoredBonuses;
        this.bonusDice = appliedBonuses != null ? appliedBonuses.stream()
                .flatMap(bs -> bs.getBonusDice().stream())
                .collect(Collectors.toList()) : new ArrayList<>();
    }

    /**
     * Calculate the total bonus including dice rolls
     * Note: This method should be used for actual gameplay calculations and already includes post-calculation modifiers
     */
    public double calculateTotalBonus() {
        double diceTotal = bonusDice.stream()
                .mapToDouble(bd -> bd.getDice().roll() * bd.getQuantity())
                .sum();
                
        // The totalBonus already includes post-calculation modifiers applied during construction
        double baseTotal = totalBonus + diceTotal - totalPenalty;
        
        return BonusCalculator.roundDown(baseTotal, 1);
    }
    
    /**
     * Calculate the total bonus including post-calculation modifiers
     * This should be used when constructing the CalculatedBonus initially,
     * but not for subsequent calculations which should use the stored totalBonus
     */
    public static double calculateWithModifiers(List<BonusSource> sources) {
        // First sum up all the basic bonus amounts
        double baseSum = sources.stream()
                .mapToDouble(BonusSource::getAmount)
                .sum();
                
        // Then apply any post-calculation modifiers
        for (BonusSource source : sources) {
            if (source.hasValidPostCalcModifier()) {
                baseSum = applyPostCalcModifier(baseSum, source);
            }
        }
        
        return baseSum;
    }
    
    /**
     * Applies a post-calculation modifier from a BonusSource to the current total
     * @param currentTotal The current calculated total
     * @param source The BonusSource with post-calculation modifiers
     * @return The modified total after applying the modifier
     */
    private static double applyPostCalcModifier(double currentTotal, BonusSource source) {
        double result = currentTotal;
        
        switch (source.getPostCalcModifierType()) {
            case MULTIPLY_FULL:
                if (!Double.isNaN(source.getMultiplyModifier())) {
                    result *= source.getMultiplyModifier();
                }
                break;
            case DIVIDE_FULL:
                if (!Double.isNaN(source.getDivideModifier()) && source.getDivideModifier() != 0.0) {
                    result /= source.getDivideModifier();
                }
                break;
            case ADD_FULL:
                if (!Double.isNaN(source.getAddModifier())) {
                    result += source.getAddModifier();
                }
                break;
            case SUBTRACT_FULL:
                if (!Double.isNaN(source.getSubtractModifier())) {
                    result -= source.getSubtractModifier();
                }
                break;
            default:
                // No modification needed
                break;
        }
        
        return result;
    }

    /**
     * Get just the fixed bonus without dice
     */
    public double getFixedBonus() {
        // The totalBonus already includes post-calculation modifiers
        double fixedBonus = totalBonus - totalPenalty;
        
        return BonusCalculator.roundDown(fixedBonus, 1);
    }

    public List<BonusDice> getBonusDice() {
        return bonusDice;
    }

    public String getFormattedBonus() {
        StringBuilder result = new StringBuilder();

        // Add dice first if present
        if (!bonusDice.isEmpty()) {
            // Group by dice type
            Map<Dice.DiceType, Integer> diceByType = bonusDice.stream()
                    .collect(Collectors.groupingBy(
                            bd -> bd.getDice().getType(),
                            Collectors.summingInt(bd -> bd.getDice().getNumber() * bd.getQuantity())
                    ));

            result.append(diceByType.entrySet().stream()
                    .sorted(Comparator.comparing(e -> e.getKey().getSides()))
                    .map(e -> String.format("%dd%d", e.getValue(), e.getKey().getSides()))
                    .collect(Collectors.joining("+")));
        }

        // Add fixed bonus if non-zero
        double fixedBonus = getFixedBonus();
        if (fixedBonus != 0) {
            if (result.length() > 0) {
                result.append(fixedBonus >= 0 ? "+" : "");
            }
            result.append((int)fixedBonus);
        }

        // Handle case where both dice and fixed bonus are zero/empty
        if (result.length() == 0) {
            result.append("0");
        }

        return result.toString();
    }

    public int getMinDamage() {
        double baseTotal = bonusDice.stream()
                .mapToInt(bd -> bd.getDice().getMinValue() * bd.getQuantity())
                .sum() + getFixedBonus();
                
        return (int)baseTotal;
    }

    public int getMaxDamage() {
        double baseTotal = bonusDice.stream()
                .mapToInt(bd -> bd.getDice().getMaxValue() * bd.getQuantity())
                .sum() + getFixedBonus();
                
        return (int)baseTotal;
    }

    public boolean isMainHand() {
        return appliedBonuses.stream().anyMatch(bonus -> bonus.getBonusType()
                .equals(UnifiedBonusType.ATTACK));
    }

    public boolean isOffHand() {
        return appliedBonuses.stream().anyMatch(bonus -> bonus.getBonusType()
                .equals(UnifiedBonusType.OFFHAND));
    }

    public boolean providesBonus() {
        return totalBonus != 0 || totalPenalty != 0 || (bonusDice != null && !bonusDice.isEmpty());
    }
}