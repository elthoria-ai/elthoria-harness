package ai.elthoria.models.initiative;

import javax.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonBackReference;
import ai.elthoria.models.dto.InitiativeEntryDTO;

@Entity
@Table(name = "initiative_entry")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiativeEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    @ManyToOne
    @JoinColumn(name = "tracker_id")
    @JsonBackReference
    private InitiativeTracker tracker;

    @Column(name = "initiative_roll")
    private int initiativeRoll;
    
    @Column(name = "initiative_bonus")
    private int initiativeBonus;
    
    @Column(name = "total_initiative")
    private int totalInitiative;
    
    @Column(name = "is_player")
    private boolean isPlayer;
    
    @Column(name = "entity_id")
    private long entityId;
    
    @Column(name = "name")
    private String name;

    @Column(name = "turn_number")
    private int turnNumber;

    @Column(name = "total_turns")
    private int totalTurns;

    /** Host-verified PC identity; a player-labelled custom combatant is not a character reference. */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "verified_character_id")
    private Long verifiedCharacterId;

    /** Durable instance identity; entityId remains the bestiary template reference. */
    @Column(name = "encounter_entry_id")
    private Long encounterEntryId;

    public InitiativeEntry(long id, InitiativeTracker tracker, int initiativeRoll, int initiativeBonus,
                           int totalInitiative, boolean isPlayer, long entityId, String name,
                           int turnNumber, int totalTurns, Long verifiedCharacterId) {
        this(id, tracker, initiativeRoll, initiativeBonus, totalInitiative, isPlayer, entityId,
                name, turnNumber, totalTurns, verifiedCharacterId, null);
    }

    public InitiativeEntry(long id, InitiativeTracker tracker, int initiativeRoll, int initiativeBonus,
                           int totalInitiative, boolean isPlayer, long entityId, String name,
                           int turnNumber, int totalTurns) {
        this(id, tracker, initiativeRoll, initiativeBonus, totalInitiative, isPlayer, entityId,
                name, turnNumber, totalTurns, null);
    }



    public InitiativeEntryDTO mapToDTO() {
        return mapToDTO(true);
    }

    public InitiativeEntryDTO mapToDTO(boolean includeIds) {
        return InitiativeEntryDTO.builder()
                .id(includeIds ? this.id : 0)
                .initiativeRoll(this.initiativeRoll)
                .initiativeBonus(this.initiativeBonus)
                .totalInitiative(this.totalInitiative)
                .isPlayer(this.isPlayer)
                .entityId(this.entityId)
                .encounterEntryId(includeIds ? this.encounterEntryId : null)
                .name(this.name)
                .turnNumber
                        (this.turnNumber)
                .totalTurns(this.totalTurns)
                .build();
        // Note: tracker will be set by the parent InitiativeTracker when mapping
    }
}