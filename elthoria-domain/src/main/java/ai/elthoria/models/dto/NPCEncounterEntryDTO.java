package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.*;
import ai.elthoria.models.dto.hp.CombatantHPDTO;
import ai.elthoria.models.npc.NPCEncounterEntry;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Builder
public class NPCEncounterEntryDTO {
    @EqualsAndHashCode.Include
    private long id;
    
    @ToString.Exclude
    private NPCDTO npc;
    
    @JsonBackReference("encounter-entry")
    private NPCEncounterDTO encounter;

    private CombatantHPDTO combatantHP;

    private int currentHitPoints;
    private int currentInitiative;
    private String currentStatus;
    private String combatNotes;
    private int quantity;

    @Override
    public String toString() {
        return "NPCEncounterEntryDTO{" +
                "id=" + id +
                ", npcId=" + (npc != null ? npc.getId() : null) +
                ", encounterId=" + (encounter != null ? encounter.getId() : null) +
                ", currentHitPoints=" + currentHitPoints +
                ", currentInitiative=" + currentInitiative +
                ", currentStatus='" + currentStatus + '\'' +
                '}';
    }


    public NPCEncounterEntry mapToEntity(boolean includeIds) {
        NPCEncounterEntry entry = NPCEncounterEntry.builder()
                .id(includeIds ? id : 0)
                .npc(npc.mapToEntity(includeIds))
                .encounter(encounter.mapToEntity(includeIds))
                .combatantHP(combatantHP.mapToEntity(includeIds))
                .currentHitPoints(currentHitPoints)
                .currentInitiative(currentInitiative)
                .currentStatus(currentStatus)
                .combatNotes(combatNotes)
                .quantity(quantity)
                .build();
        return entry;
    }

    public NPCEncounterEntry mapToEntity() {
        return mapToEntity(true);
    }
}