package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.HexMap;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HexMapDTO implements Serializable {
    private Long id;
    private String name;
    private String description;
    private List<HexLocationDTO> hexLocations;

    public HexMap mapToEntity(boolean includeIds) {
        return HexMap.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .hexLocations(this.hexLocations.stream()
                        .map(hexLocationDTO -> hexLocationDTO.mapToEntity(includeIds))
                        .collect(Collectors.toList()))
                .build();
    }

    public HexMap mapToEntity() {
        return mapToEntity(true);
    }
}