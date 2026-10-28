package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.initiative.InitiativeTracker;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InitiativeTrackerDTO {
    private long id;
    private Long gameId;
    private NPCEncounterDTO encounter;
    private int currentTurn;
    private int roundNumber;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @JsonManagedReference("initiative-entries")
    private List<InitiativeEntryDTO> entries;


    public InitiativeTracker mapToEntity() {
        return mapToEntity(true);
    }

    public InitiativeTracker mapToEntity(boolean includeIds) {
        InitiativeTracker tracker = InitiativeTracker.builder()
                .id(includeIds ? this.id : 0)
                .gameId(this.gameId)
                .encounter(this.encounter == null ? null : this.encounter.mapToEntity(includeIds))
                .currentTurn(this.currentTurn)
                .roundNumber(this.roundNumber)
                .isActive(this.isActive)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .entries(this.entries == null ? List.of() : this.entries.stream()
                        .map(entry -> entry.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
        return tracker;
    }

}