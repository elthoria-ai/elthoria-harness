package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ai.elthoria.models.initiative.InitiativeEntry;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"tracker"})
public class InitiativeEntryDTO {
    private long id;
    private int initiativeRoll;
    private int initiativeBonus;
    private int totalInitiative;
    private boolean isPlayer;
    private long entityId;
    private String name;
    private int turnNumber;
    private int totalTurns;
    @JsonBackReference("initiative-entries")
    @ToString.Exclude
    private InitiativeTrackerDTO tracker;

    private Long encounterEntryId;

    public InitiativeEntryDTO(long id, int initiativeRoll, int initiativeBonus, int totalInitiative,
                              boolean isPlayer, long entityId, String name, int turnNumber,
                              int totalTurns, InitiativeTrackerDTO tracker) {
        this(id, initiativeRoll, initiativeBonus, totalInitiative, isPlayer, entityId, name,
                turnNumber, totalTurns, tracker, null);
    }


    public InitiativeEntry mapToEntity(boolean includeIds) {
        return InitiativeEntry.builder()
                .id(includeIds ? this.id : 0)
                .initiativeRoll(this.initiativeRoll)
                .initiativeBonus(this.initiativeBonus)
                .totalInitiative(this.totalInitiative)
                .isPlayer(this.isPlayer)
                .entityId(this.entityId)
                .encounterEntryId(includeIds ? this.encounterEntryId : null)
                .name(this.name)
                .turnNumber(this.turnNumber)
                .totalTurns(this.totalTurns)
                .build();
    }

    public InitiativeEntry mapToEntity() {
        return mapToEntity(true);
    }

    @Override
    public String toString() {
        return "InitiativeEntryDTO{" +
                "id=" + id +
                ", initiativeRoll=" + initiativeRoll +
                ", initiativeBonus=" + initiativeBonus +
                ", totalInitiative=" + totalInitiative +
                ", isPlayer=" + isPlayer +
                ", entityId=" + entityId +
                ", name='" + name + '\'' +
                ", turnNumber=" + turnNumber +
                ", totalTurns=" + totalTurns +
                '}';
    }
}