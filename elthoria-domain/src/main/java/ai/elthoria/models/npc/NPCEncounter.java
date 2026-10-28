package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Game;
import ai.elthoria.models.hp.CombatantHP;
import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "npc_encounter")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NPCEncounter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "active")
    private boolean active;

    /**
     * Owning campaign. Null rows are legacy session-only encounters: they are
     * invisible to campaign lookups, never dispatch world-death events, and are
     * never inferred into a campaign. Deleting a campaign removes its encounters.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @OneToMany(mappedBy = "encounter", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<NPCEncounterEntry> entries = new ArrayList<>();

    public NPCEncounterEntry addEntry(NPC npc) {
        // Create a new entry each time with its own HP tracking
        NPCEncounterEntry newEntry = new NPCEncounterEntry();
        CombatantHP newTracker = new CombatantHP();
        // Set up the HP tracker
        newTracker.setEntry(newEntry);
        newTracker.setName(npc.getName());
        newTracker.setMaxHP(npc.getDefense() == null || npc.getDefense().getHp() == null ? 0 :
                Integer.parseInt(npc.getDefense().getHp()));
        newTracker.setCurrentHP(npc.getDefense() == null || npc.getDefense().getHp() == null ? 0 :
                Integer.parseInt(npc.getDefense().getHp()));
        newTracker.setEntityId(npc.getId());
        newTracker.setPlayer(false);

        // Set up the entry
        newEntry.setEncounter(this);
        newEntry.setNpc(npc);
        newEntry.setCombatantHP(newTracker);
        newEntry.setQuantity(1);  // Each entry represents one instance
        entries.add(newEntry);

        return newEntry;
    }

    public void removeEntry(NPC npc) {
        NPCEncounterEntry existingEntry = entries.stream()
                .filter(entry -> entry.getNpc().getId() == npc.getId())
                .findFirst()
                .orElse(null);

        if (existingEntry != null) {
            if (existingEntry.getQuantity() > 1) {
                existingEntry.setQuantity(existingEntry.getQuantity() - 1);
            } else {
                existingEntry.setEncounter(null); // Detach the entry from encounter
                entries.remove(existingEntry);
            }
        }
    }

    public void clearEntries() {
        entries.clear();
    }




    public NPCEncounterDTO mapToDTO() {
        return mapToDTO(true);
    }

    public NPCEncounterDTO mapToDTO(boolean includeIds) {
        NPCEncounterDTO dto = new NPCEncounterDTO();
        dto.setName(this.name);
        dto.setDescription(this.description);
        dto.setActive(this.active);
        dto.setGameId(this.game != null ? this.game.getId() : null);
        if(includeIds) {
            dto.setId(this.id);
        }
        if (this.entries != null) {
            List<NPCEncounterEntryDTO> entryDTOs = this.entries.stream()
                    .map(entry -> {
                        NPCEncounterEntryDTO entryDTO = entry.mapToDTO(includeIds);
                        entryDTO.setEncounter(dto);
                        return entryDTO;
                    })
                    .collect(Collectors.toList());
            dto.setEntries(entryDTOs);
        }

        return dto;
    }
}
