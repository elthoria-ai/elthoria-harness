package ai.elthoria.models.dto.hp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.hp.CombatantHP;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CombatantHPDTO {
    private long id;
    private String name;
    private int maxHP;
    private int currentHP;
    private int temporaryHP;
    private long entityId;
    private boolean isPlayer;
    private String notes;



    public CombatantHP mapToEntity() {
        return mapToEntity(true);
    }

    public CombatantHP mapToEntity(boolean includeIds) {
        CombatantHP combatantHP = CombatantHP.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .maxHP(this.maxHP)
                .currentHP(this.currentHP)
                .temporaryHP(this.temporaryHP)
                .entityId(this.entityId)
                .isPlayer(this.isPlayer)
                .notes(this.notes)
                .build();
        
        return combatantHP;
    }
}