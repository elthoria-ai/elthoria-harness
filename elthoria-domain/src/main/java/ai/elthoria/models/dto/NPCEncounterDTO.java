package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;
import ai.elthoria.models.npc.NPCEncounter;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Builder
public class NPCEncounterDTO {
    @EqualsAndHashCode.Include
    private long id;
    private String name;
    private String description;

    @JsonManagedReference("encounter-entry")
    @ToString.Exclude
    private List<NPCEncounterEntryDTO> entries;
    private boolean active;

    /** Owning campaign id; null means legacy session-only (never campaign-visible). */
    private Long gameId;

    @JsonBackReference("campaign-encounter")
    @Override
    public String toString() {
        return "NPCEncounterDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", entriesCount=" + (entries != null ? entries.size() : 0) +
                ", gameId=" + gameId +
                ", active=" + active +
                '}';
    }

    public NPCEncounter mapToEntity(boolean includeIds) {
        NPCEncounter encounter = NPCEncounter.builder()
                .name(name)
                .description(description)
                .id(includeIds ? id : 0)
                .entries(entries == null ? new java.util.ArrayList<>() : entries.stream().map(entry -> entry.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .active(active)
                // Campaign ownership is assigned by the scoped service layer, never
                // through a client DTO round-trip.
                .build();
        return encounter;
    }

    public NPCEncounter mapToEntity() {
        return mapToEntity(true);
    }
}
