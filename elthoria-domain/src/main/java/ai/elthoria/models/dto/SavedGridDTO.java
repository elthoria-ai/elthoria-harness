package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SavedGrid;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedGridDTO {
    
    private Long id;
    
    private String gridId;

    private Long gameId;

    private String boardRevision;

    private boolean tacticalManaged;
    
    private String name;
    
    private String description;
    
    private String campaign;
    
    private String gridType;
    
    private int width;
    
    private int height;
    
    private Long seed;
    
    private String algorithm;
    
    private String gridData;
    
    private String ttrpgMapContent;
    
    private String discoveryState;
    
    private String parameters;
    
    private String tags;
    
    @JsonProperty("createdAt")
    private LocalDateTime createdAt;
    
    @JsonProperty("updatedAt")
    private LocalDateTime updatedAt;
    
    public SavedGrid toEntity() {
        return SavedGrid.builder()
            .id(this.id)
            .gridId(this.gridId)
            .name(this.name)
            .description(this.description)
            .campaign(this.campaign)
            .gridType(this.gridType)
            .width(this.width)
            .height(this.height)
            .seed(this.seed)
            .algorithm(this.algorithm)
            .gridData(this.gridData)
            .ttrpgMapContent(this.ttrpgMapContent)
            .discoveryState(this.discoveryState)
            .parameters(this.parameters)
            .tags(this.tags)
            .createdAt(this.createdAt != null ? this.createdAt : LocalDateTime.now())
            .updatedAt(this.updatedAt != null ? this.updatedAt : LocalDateTime.now())
            .build();
    }
    
    public static SavedGridDTO fromEntity(SavedGrid savedGrid) {
        if (savedGrid == null) return null;
        
        return SavedGridDTO.builder()
            .id(savedGrid.getId())
            .gridId(savedGrid.getGridId())
            .gameId(savedGrid.getGame() == null ? null : savedGrid.getGame().getId())
            .boardRevision(savedGrid.getBoardRevision())
            .tacticalManaged(savedGrid.isTacticalManaged())
            .name(savedGrid.getName())
            .description(savedGrid.getDescription())
            .campaign(savedGrid.getCampaign())
            .gridType(savedGrid.getGridType())
            .width(savedGrid.getWidth())
            .height(savedGrid.getHeight())
            .seed(savedGrid.getSeed())
            .algorithm(savedGrid.getAlgorithm())
            .gridData(savedGrid.getGridData())
            .ttrpgMapContent(savedGrid.getTtrpgMapContent())
            .discoveryState(savedGrid.getDiscoveryState())
            .parameters(savedGrid.getParameters())
            .tags(savedGrid.getTags())
            .createdAt(savedGrid.getCreatedAt())
            .updatedAt(savedGrid.getUpdatedAt())
            .build();
    }
}
