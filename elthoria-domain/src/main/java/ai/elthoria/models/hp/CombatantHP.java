package ai.elthoria.models.hp;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.hp.CombatantHPDTO;
import ai.elthoria.models.npc.NPCEncounterEntry;

import javax.persistence.*;

@Entity
@Table(name = "combatant_hp")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CombatantHP {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @OneToOne(mappedBy = "combatantHP")
    @JsonIgnore
    private NPCEncounterEntry entry;

    @Column(name = "name")
    private String name;

    @Column(name = "max_hp")
    private int maxHP;

    @Column(name = "current_hp")
    private int currentHP;

    @Column(name = "temporary_hp")
    @Builder.Default
    private int temporaryHP = 0;

    @Column(name = "entity_id")
    private long entityId;

    @Column(name = "is_player")
    private boolean isPlayer;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;


    public CombatantHPDTO mapToDTO(boolean includeIds) {
        CombatantHPDTO combatantHPDTO = CombatantHPDTO.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .maxHP(this.maxHP)
                .currentHP(this.currentHP)
                .temporaryHP(this.temporaryHP)
                .entityId(this.entityId)
                .build();
        return combatantHPDTO;
    }

    public CombatantHPDTO mapToDTO() {
        return mapToDTO(true);
    }
}