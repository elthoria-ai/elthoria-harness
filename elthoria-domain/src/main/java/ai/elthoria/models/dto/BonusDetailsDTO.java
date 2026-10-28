package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.CalculatedBonus;
import ai.elthoria.models.BonusSource;
import ai.elthoria.models.UnifiedBonusType;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusDetailsDTO {
    private int total;
    private int base;
    private List<BonusBreakdownDTO> breakdown;
    private List<BonusDiceDTO> allDice;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BonusBreakdownDTO {
        private String source;
        private double value;
        private String type;
        private List<BonusDiceDTO> dice;
        
        // Post-Calculation Modifiers
        private UnifiedBonusType postCalcModifierType;
        private Double multiplyModifier;
        private Double divideModifier;
        private Double addModifier;
        private Double subtractModifier;
        
        // Description for tooltip in UI
        private String description;
    }

    public static BonusDetailsDTO createFrom(CalculatedBonus calculatedBonus) {
        if (calculatedBonus == null) {
            return null;
        }

        // For correctly displaying individual contributions, use the base amount
        // from each bonus source without applying post-calculation modifiers in the breakdown
        List<BonusBreakdownDTO> breakdownList = calculatedBonus.getAppliedBonuses().stream()
                .map(bonus -> BonusBreakdownDTO.builder()
                        .source(bonus.getSourceName())
                        .value(bonus.getAmount()) // Use the raw amount without post-calculation modifiers
                        .dice(bonus.getBonusDice().stream()
                                .map(input -> input.mapToDTO(true))
                                .collect(Collectors.toList()))
                        .type(bonus.getBonusType() != null ? bonus.getBonusType().name() : BonusSourceType.NONE.name())
                        // Add post-calculation modifiers
                        .postCalcModifierType(bonus.getPostCalcModifierType())
                        .multiplyModifier(isValidDouble(bonus.getMultiplyModifier()) ? bonus.getMultiplyModifier() : null)
                        .divideModifier(isValidDouble(bonus.getDivideModifier()) ? bonus.getDivideModifier() : null)
                        .addModifier(isValidDouble(bonus.getAddModifier()) ? bonus.getAddModifier() : null)
                        .subtractModifier(isValidDouble(bonus.getSubtractModifier()) ? bonus.getSubtractModifier() : null)
                        // Add description (can be expanded later with more details)
                        .description(generateDescription(bonus))
                        .build())
                .collect(Collectors.toList());

        return BonusDetailsDTO.builder()
                .allDice(calculatedBonus.getBonusDice().stream()
                        .map(input -> input.mapToDTO(true))
                        .collect(Collectors.toList()))
                .total((int) calculatedBonus.calculateTotalBonus())
                .base((int) calculatedBonus.getTotalBonus())
                .breakdown(breakdownList)
                .build();
    }
    
    /**
     * Helper method to check if a double value is valid (not NaN)
     */
    private static boolean isValidDouble(double value) {
        return !Double.isNaN(value);
    }
    
    /**
     * Generate a description for the bonus source to show in the UI tooltip
     */
    private static String generateDescription(BonusSource bonus) {
        StringBuilder description = new StringBuilder();
        
        // Basic information
        description.append("Type: ").append(bonus.getBonusType());
        
        if (bonus.getAbilityType() != null) {
            description.append(", Ability: ").append(bonus.getAbilityType());
        }
        
        // Post-calculation modifiers information
        if (bonus.hasValidPostCalcModifier()) {
            description.append("\nPost-calculation modifier: ");
            
            switch (bonus.getPostCalcModifierType()) {
                case MULTIPLY_FULL:
                    description.append("Multiply by ").append(bonus.getMultiplyModifier());
                    break;
                case DIVIDE_FULL:
                    description.append("Divide by ").append(bonus.getDivideModifier());
                    break;
                case ADD_FULL:
                    description.append("Add ").append(bonus.getAddModifier());
                    break;
                case SUBTRACT_FULL:
                    description.append("Subtract ").append(bonus.getSubtractModifier());
                    break;
                default:
                    break;
            }
        }
        
        return description.toString();
    }
}