package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusResponse {
    private String name;
    private int baseAttackBonus;
    private List<Integer> attacks;
    private int damageBonus;
    private int armorClass;
    private int touchAC;
    private int flatFootedAC;
    private int maxHP;
    private int currentHP;
    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    private int initiativeBonus;
}