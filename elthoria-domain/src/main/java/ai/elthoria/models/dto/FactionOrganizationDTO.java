package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.FactionOrganization;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FactionOrganizationDTO {
    private long id;
    private String name;
    private String description;
    private String goals;
    
    @Builder.Default
    private List<RPGCharacterDTO> members = new ArrayList<>();
    
    @Builder.Default
    private List<LocationDTO> locations = new ArrayList<>();

    public  FactionOrganization mapToEntity(boolean includeIds) {
        return FactionOrganization.builder().
                id(includeIds ? this.id : 0)
                .name(getName())
                .description(getDescription())
                .goals(getGoals())
                .members(getMembers().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .locations(getLocations().stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
    }

    public FactionOrganization mapToEntity() {
        return mapToEntity(true);
    }
}
