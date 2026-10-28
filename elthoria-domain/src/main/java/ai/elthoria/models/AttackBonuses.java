package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class AttackBonuses {

    private List<CalculatedBonus> attackBonuses;
    private List<CalculatedBonus> damageBonuses;
    private List<Boolean> isOffHand = new ArrayList<>();
    //whether the attack is ranged or melee
    private boolean ranged;


    public boolean isOffHand(int index) {
        return isOffHand.get(index);
    }

    public int numberOfAttacks() {
        return attackBonuses.size();
    }

    public CalculatedBonus attackBonusAt(int index) {
        return attackBonuses.get(index);
    }

    public CalculatedBonus damageBonusAt(int index) {
        return damageBonuses.get(index);
    }

}
