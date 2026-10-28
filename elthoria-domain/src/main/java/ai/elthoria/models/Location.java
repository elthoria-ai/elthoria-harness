package ai.elthoria.models;

import ai.elthoria.models.dto.LocationDTO;
import lombok.Data;

import javax.persistence.*;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Data
@Table(name = "location")
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String description;
    private String type;
    private String size;
    private String accessibility;
    private String security;
    
    @ElementCollection
    @CollectionTable(name = "location_resources")
    private List<String> resources;
    
    private String history;
    private String reputation;
    
    @ElementCollection
    @CollectionTable(name = "location_magical_properties")
    private List<String> magicalProperties;
    
    @ElementCollection
    @CollectionTable(name = "location_special_rules")
    private List<String> specialRules;
    
    @ElementCollection
    @CollectionTable(name = "location_time_properties")
    private List<String> timeProperties;
    
    @Column(name = "world_status")
    private String worldStatus; // intact, damaged, destroyed, discovered, hidden

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Location parent;
    
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL)
    private List<Location> children;

    public LocationDTO mapToDTO(boolean includeIds) {
        return LocationDTO.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .type(this.type)
                .size(this.size)
                .accessibility(this.accessibility)
                .security(this.security)
                .resources(this.resources)
                .history(this.history)
                .reputation(this.reputation)
                .magicalProperties(this.magicalProperties)
                .specialRules(this.specialRules)
                .timeProperties(this.timeProperties)
                .parentId(this.parent != null ? this.parent.getId() : null)
                .children(this.children != null ? this.children.stream()
                        .map(input -> input.mapToDTO(includeIds))
                        .collect(Collectors.toList()) : null)
                .build();
    }
    public LocationDTO mapToDTO() {
        return mapToDTO(false);
    }
}
