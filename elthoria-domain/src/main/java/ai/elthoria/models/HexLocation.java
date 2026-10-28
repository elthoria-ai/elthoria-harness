package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.HexLocationDTO;

import javax.persistence.*;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HexLocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String hexId;
    private String name;
    private String description;
    private int x;
    private int y;

    @ManyToOne
    private Act act;

    // Tactical grid link fields
    private Long linkedGridId;
    private String poiType;

    @Builder.Default
    private Boolean explored = false;

    @Builder.Default
    private Integer explorationProgress = 0;

    // Environment context fields
    private String terrainType;
    private String climate;
    private Integer dangerLevel;

    // Exploration state (JSON serialized)
    @Column(columnDefinition = "CLOB")
    private String explorationState;

    public HexLocationDTO mapToDTO(boolean includeIds) {
        return HexLocationDTO.builder()
                .id(includeIds ? this.id : null)
                .hexId(this.hexId)
                .name(this.name)
                .description(this.description)
                .x(this.x)
                .y(this.y)
                .act(this.act != null ? this.act.mapToDTO(includeIds) : null)
                .linkedGridId(this.linkedGridId)
                .poiType(this.poiType)
                .explored(this.explored)
                .explorationProgress(this.explorationProgress)
                .terrainType(this.terrainType)
                .climate(this.climate)
                .dangerLevel(this.dangerLevel)
                .explorationState(this.explorationState)
                .build();
    }
}
