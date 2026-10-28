package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.AttackBonuses;
import ai.elthoria.models.CalculatedBonus;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackBonusesDTO {
    private List<BonusDetailsDTO> mainHandAttacks;
    private List<BonusDetailsDTO> offHandAttacks;

    public static AttackBonusesDTO createFrom(AttackBonuses attackBonuses) {
        if (attackBonuses == null) {
            return null;
        }

        List<BonusDetailsDTO> mainHand = new ArrayList<>();
        List<BonusDetailsDTO> offHand = new ArrayList<>();

        // Populate main hand and off hand attacks
        for (int i = 0; i < attackBonuses.numberOfAttacks(); i++) {
            CalculatedBonus bonus = attackBonuses.attackBonusAt(i);
            if (!attackBonuses.isOffHand(i)) {
                mainHand.add(BonusDetailsDTO.createFrom(bonus));
            } else {
                offHand.add(BonusDetailsDTO.createFrom(bonus));
            }
        }

        return AttackBonusesDTO.builder()
            .mainHandAttacks(mainHand)
            .offHandAttacks(offHand)
            .build();
    }

    /**
     * Gets the list of main hand attack bonuses.
     * @return List of main hand attack bonuses, never null
     */
    public List<BonusDetailsDTO> getMainHandAttacks() {
        return mainHandAttacks != null ? mainHandAttacks : new ArrayList<>();
    }

    /**
     * Gets the list of off hand attack bonuses.
     * @return List of off hand attack bonuses, never null
     */
    public List<BonusDetailsDTO> getOffHandAttacks() {
        return offHandAttacks != null ? offHandAttacks : new ArrayList<>();
    }
}