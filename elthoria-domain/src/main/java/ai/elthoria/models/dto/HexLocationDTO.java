package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.HexLocation;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HexLocationDTO {
    private Long id;
    private String hexId;
    private String name;
    private String description;
    private int x;
    private int y;
    private ActDTO act;

    // Tactical grid link fields
    private Long linkedGridId;
    private String poiType;
    private Boolean explored;
    private Integer explorationProgress;

    // Environment context fields
    private String terrainType;
    private String climate;
    private Integer dangerLevel;

    // Exploration state (JSON serialized)
    private String explorationState;

    public HexLocation mapToEntity(boolean includeIds) {
        return HexLocation.builder()
                .id(includeIds ? this.id : null)
                .hexId(this.hexId)
                .name(this.name)
                .description(this.description)
                .x(this.x)
                .y(this.y)
                .act(this.act != null ? this.act.mapToEntity(includeIds) : null)
                .linkedGridId(this.linkedGridId)
                .poiType(this.poiType)
                .explored(this.explored != null ? this.explored : false)
                .explorationProgress(this.explorationProgress != null ? this.explorationProgress : 0)
                .terrainType(this.terrainType)
                .climate(this.climate)
                .dangerLevel(this.dangerLevel)
                .explorationState(this.explorationState)
                .build();
    }

    public HexLocation toEntity() {
        return HexLocation.builder()
                .id(id)
                .hexId(hexId)
                .name(name)
                .description(description)
                .x(x)
                .y(y)
                .linkedGridId(linkedGridId)
                .poiType(poiType)
                .explored(explored != null ? explored : false)
                .explorationProgress(explorationProgress != null ? explorationProgress : 0)
                .terrainType(terrainType)
                .climate(climate)
                .dangerLevel(dangerLevel)
                .explorationState(explorationState)
                .build();
    }
}
