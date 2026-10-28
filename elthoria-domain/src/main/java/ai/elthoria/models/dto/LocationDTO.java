package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Location;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationDTO {
    private Long id;
    private String name;
    private String description;
    private String type;
    private String size;
    private String accessibility;
    private String security;
    private List<String> resources;
    private String history;
    private String reputation;
    private List<String> magicalProperties;
    private List<String> specialRules;
    private List<String> timeProperties;
    private Long parentId;
    private List<LocationDTO> children;
    public static LocationDTO fromEntity(Location location) {
        if (location == null) return null;
        return LocationDTO.builder()
                .id(location.getId())
                .name(location.getName())
                .description(location.getDescription())
                .type(location.getType())
                .size(location.getSize())
                .accessibility(location.getAccessibility())
                .security(location.getSecurity())
                .resources(location.getResources())
                .history(location.getHistory())
                .reputation(location.getReputation())
                .magicalProperties(location.getMagicalProperties())
                .specialRules(location.getSpecialRules())
                .timeProperties(location.getTimeProperties())
                .parentId(location.getParent() != null ? location.getParent().getId() : null)
                .children(location.getChildren() != null ? 
                        location.getChildren().stream()
                                .map(LocationDTO::fromEntity)
                                .collect(Collectors.toList()) : null)
                .build();
    }


    public Location mapToEntity(boolean includeIds) {
        Location location = new Location();
        location.setId(includeIds ? id : 0);
        location.setName(name);
        location.setDescription(description);
        location.setType(type);
        location.setSize(size);
        location.setAccessibility(accessibility);
        location.setSecurity(security);
        location.setResources(resources);
        location.setHistory(history);
        location.setReputation(reputation);
        location.setMagicalProperties(magicalProperties);
        location.setSpecialRules(specialRules);
        location.setTimeProperties(timeProperties);
        return location;
    }

    public Location mapToEntity() {
       return mapToEntity(true);
    }
}
