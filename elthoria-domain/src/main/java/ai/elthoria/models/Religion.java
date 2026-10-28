package ai.elthoria.models;

import ai.elthoria.models.dto.ReligionDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Religion {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;

    @ElementCollection
    @Builder.Default
    private List<String> beliefs = new ArrayList<>();

    @OneToMany()
    @Builder.Default
    private List<RPGCharacter> followers = new ArrayList<>();

    public ReligionDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ReligionDTO mapToDTO(boolean includeIds) {
        ReligionDTO.ReligionDTOBuilder builder = ReligionDTO.builder()
                .name(this.name)
                .description(this.description)
                .beliefs(this.beliefs)
                .followers(this.followers != null ?
                        this.followers.stream()
                                .map(follower -> follower.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
