package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Dice;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeaponRequest {
    private String name;
    private WeaponType type;
    private WeaponProficiency proficiency;
    private WeaponCategory category;
    private DamageType damageType;
    private Dice damageDice;
    private int criticalMultiplier;
    private int criticalRange;
    private Weapon.Hand hand;
    private List<UnifiedBonus> bonuses;
    private int enhancement;  // For enhanced weapons
}