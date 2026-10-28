package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.HistoricalEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import ai.elthoria.models.Location;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HistoricalEventDTO {
    private long id;
    private String name;
    private String description;
    private String date;

    @Builder.Default
    private Set<RPGCharacterDTO> participants = new HashSet<>();

    @Builder.Default
    private Set<LocationDTO> locations = new HashSet<>();

    public HistoricalEvent mapToEntity() {
        return mapToEntity(true);
    }

    public HistoricalEvent mapToEntity(boolean includeIds) {
        HistoricalEvent event = HistoricalEvent.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .date(this.date)
                .participants(this.participants != null ?
                        this.participants.stream()
                                .map(participant -> participant.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) : null)
                .locations(this.locations != null ?
                        this.locations.stream()
                                .map(location -> location.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) : null)
                .build();

        return event;
    }


}
