package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.BonusSource;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.util.BonusCalculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DamageBonusesDTO {
    private List<DamageBonusDetailDTO> mainHandDamageBonus;
    private List<DamageBonusDetailDTO> offHandDamageBonus;
    private Map<String, List<BonusSourceDTO>> weaponSpecificBonuses;
    private double totalMainHandDamage;
    private double totalOffHandDamage;
    private List<String> weaponTypes;
    private Map<UnifiedBonusType, List<BonusSourceDTO>> bonusesByType;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DamageBonusDetailDTO {
        private double totalBonus;
        private double totalPenalty;
        private List<BonusSourceDTO> appliedBonuses;
        private List<BonusSourceDTO> ignoredBonuses;
        private int attackIndex;
        private Map<String, Double> bonusByType;
        private String attackType;  // e.g., "Primary", "Secondary", "Natural"
        private boolean isCritical;
        private double criticalMultiplier;
        private String formattedBonus; // Total bonus including dice in string format (e.g., "2d6+4")
        private int minDamage; // Minimum possible damage
        private int maxDamage; // Maximum possible damage

        public double getEffectiveBonus() {
            return totalBonus - totalPenalty;
        }

        public List<BonusSourceDTO> getBonusesByCategory(String category) {
            return appliedBonuses.stream()
                    .filter(bonus -> bonus.getType().equals(category))
                    .collect(Collectors.toList());
        }

        public boolean hasTemporaryBonuses() {
            return appliedBonuses.stream().anyMatch(BonusSourceDTO::isTemporary);
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BonusSourceDTO {
        private String source;
        private String type;
        private double value;
        private String description;
        private boolean isTemporary;
        private boolean isConditional;
        private String condition;
        private int duration;  // in rounds, -1 for permanent
        private String applicableWeaponType;
        private List<String> tags;  // e.g., "magical", "enhancement", "morale"
        private List<DiceDTO> bonusDice;
        private double penalty;
        private String sourceType;
        private String bonusType;
        private String category;
        
        public boolean isActive(String currentWeaponType) {
            return applicableWeaponType == null || 
                   applicableWeaponType.equals(currentWeaponType);
        }

        public double getValueRounded() {
            return BonusCalculator.roundDown(value,1);
        }

        public boolean hasTag(String tag) {
            return tags != null && tags.contains(tag);
        }



        public static BonusSourceDTO fromBonusSource(BonusSource source) {
            List<DiceDTO> dice = source.getBonusDice() != null ? source.getBonusDice().stream()
                .map(bd -> bd.mapToDTO(true).getDice())
                .collect(Collectors.toList()) : new ArrayList<>();

            return BonusSourceDTO.builder()
                    .source(source.getSourceName())
                    .type(source.getBonusType().name())
                    .value(BonusCalculator.roundDown(source.getAmount(),1))
                    .sourceType(source.getSourceType() == null ? "Unspecieifed " : source.getSourceType().name())
                    .penalty(source.getPenalty())
                    .bonusType(source.getBonusType().name())
                    .bonusDice(dice)
                    .build();
        }
    }
}
