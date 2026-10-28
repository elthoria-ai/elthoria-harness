package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Act;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActDTO {
    private long id;
    private String name;
    private String description;
    private int orderInCampaign;
    private HexMapDTO map;
    
    @Builder.Default
    private List<SceneDTO> scenes = new ArrayList<>();

    public Act mapToEntity(boolean includeIds) {
        return Act.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .orderInCampaign(this.orderInCampaign)
                .scenes(scenes.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(java.util.stream.Collectors.toList()))
                .build();
    }

    public Act mapToEntity() {
        return mapToEntity(true);
    }
}
