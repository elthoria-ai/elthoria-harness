package ai.elthoria.models;

import ai.elthoria.models.dto.HistoricalEventDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class HistoricalEvent {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    private String date;
    
    @OneToMany()
    @Builder.Default
    private Set<RPGCharacter> participants = new HashSet<>();
    
    @OneToMany()
    @Builder.Default
    private Set<Location> locations = new HashSet<>();

    public HistoricalEventDTO mapToDTO() {
        return mapToDTO(false);
    }

    public HistoricalEventDTO mapToDTO(boolean includeIds) {
        HistoricalEventDTO.HistoricalEventDTOBuilder builder = HistoricalEventDTO.builder()
                .name(this.name)
                .description(this.description)
                .date(this.date)
                .participants(this.participants != null ?
                        this.participants.stream()
                                .map(participant -> participant.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .locations(this.locations != null ?
                        this.locations.stream()
                                .map(location -> location.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
