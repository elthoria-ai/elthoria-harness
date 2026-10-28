package ai.elthoria.models;

import ai.elthoria.models.dto.FactionOrganizationDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
public class FactionOrganization {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    @JsonIgnore
    private Game game;

    @Column(name = "game_id", insertable = false, updatable = false)
    private Long gameId;

    private String name;
    private String description;
    private String goals;
    private String alignment;
    private Integer influence;
    private String leader;
    private String headquarters;
    private String status;

    @Column(columnDefinition = "CLOB")
    private String relationships;

    @ElementCollection
    @CollectionTable(name = "faction_territory", joinColumns = @JoinColumn(name = "faction_id"))
    @Column(name = "territory")
    @Builder.Default
    private List<String> territory = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "faction_resources", joinColumns = @JoinColumn(name = "faction_id"))
    @Column(name = "resource")
    @Builder.Default
    private List<String> resources = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "faction_goals_list", joinColumns = @JoinColumn(name = "faction_id"))
    @Column(name = "goal")
    @Builder.Default
    private List<String> goalsList = new ArrayList<>();

    @OneToMany()
    @Builder.Default
    private List<RPGCharacter> members = new ArrayList<>();

    @OneToMany()
    @Builder.Default
    private List<Location> locations = new ArrayList<>();

    public FactionOrganizationDTO mapToDTO() {
        return mapToDTO(false);
    }

    public FactionOrganizationDTO mapToDTO(boolean includeIds) {
        FactionOrganizationDTO.FactionOrganizationDTOBuilder builder = FactionOrganizationDTO.builder()
                .name(this.name)
                .description(this.description)
                .goals(this.goals)
                .members(this.members != null ?
                        this.members.stream()
                                .map(member -> member.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .locations(this.locations != null ?
                        this.locations.stream()
                                .map(location -> location.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
