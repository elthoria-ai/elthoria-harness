package ai.elthoria.models.npc;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.models.hp.CombatantHP;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;
import ai.elthoria.models.dto.NPCDTO;
import ai.elthoria.models.dto.hp.CombatantHPDTO;

import javax.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "npc_encounter_entry")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NPCEncounterEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "encounter_id")
    private NPCEncounter encounter;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "combatant_hp_id")
    private CombatantHP combatantHP;

    @ManyToOne
    @JoinColumn(name = "npc_id")
    private NPC npc;

    @Column(name = "quantity")
    @Builder.Default
    private int quantity = 1;

    @Column(name = "current_hit_points")
    private int currentHitPoints;

    @Column(name = "current_initiative")
    private int currentInitiative;

    @Column(name = "current_status")
    private String currentStatus;

    @Column(name = "combat_notes")
    private String combatNotes;

    @Override
    public String toString() {
        return "NPCEncounterEntry{" +
                "id=" + id +
                ", npc=" + npc +
                ", quantity=" + quantity +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NPCEncounterEntry that = (NPCEncounterEntry) o;
        return Objects.equals(id, that.id) && Objects.equals(npc, that.npc) && Objects.equals(quantity, that.quantity);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, npc, quantity);
    }



    public NPCEncounterEntryDTO mapToDTO() {
        return mapToDTO(true);
    }

    public NPCEncounterEntryDTO mapToDTO(boolean includeIds) {
        NPCEncounterEntryDTO dto = new NPCEncounterEntryDTO();
        dto.setNpc(this.npc != null ? this.npc.mapToDTO(includeIds) : null);
        dto.setCombatantHP(this.combatantHP != null ? this.combatantHP.mapToDTO(includeIds) : null);
        dto.setQuantity(this.quantity);
        dto.setCurrentHitPoints(this.currentHitPoints);
        dto.setCurrentInitiative(this.currentInitiative);
        dto.setCurrentStatus(this.currentStatus);
        dto.setCombatNotes(this.combatNotes);
        if (includeIds) {
            dto.setId(this.id);
        }
        return dto;
    }
}