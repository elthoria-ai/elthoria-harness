package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SavedMap;
import ai.elthoria.models.BiomeType;

import java.time.LocalDateTime;

/**
 * Data Transfer Object for SavedMap entity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedMapDTO {
    
    private String id;
    private String title;
    private String author;
    private String campaign;
    private String antlrContent;
    private Integer width;
    private Integer height;
    private String biomeType;
    private String gridType;
    private String algorithm;
    private Long seed;
    private Integer trapCount;
    private Integer roomCount;
    private Integer entityCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String description;
    private String tags;
    
    /**
     * Constructor from SavedMap entity
     */
    public SavedMapDTO(SavedMap savedMap) {
        this.id = savedMap.getId();
        this.title = savedMap.getTitle();
        this.author = savedMap.getAuthor();
        this.campaign = savedMap.getCampaign();
        this.antlrContent = savedMap.getAntlrContent();
        this.width = savedMap.getWidth();
        this.height = savedMap.getHeight();
        this.biomeType = savedMap.getBiomeType() != null ? savedMap.getBiomeType().name() : null;
        this.gridType = savedMap.getGridType();
        this.algorithm = savedMap.getAlgorithm();
        this.seed = savedMap.getSeed();
        this.trapCount = savedMap.getTrapCount();
        this.roomCount = savedMap.getRoomCount();
        this.entityCount = savedMap.getEntityCount();
        this.createdAt = savedMap.getCreatedAt();
        this.updatedAt = savedMap.getUpdatedAt();
        this.description = savedMap.getDescription();
        this.tags = savedMap.getTags();
    }
    
    /**
     * Convert DTO to entity
     */
    public SavedMap toEntity() {
        return SavedMap.builder()
            .id(this.id)
            .title(this.title)
            .author(this.author)
            .campaign(this.campaign)
            .antlrContent(this.antlrContent)
            .width(this.width)
            .height(this.height)
            .biomeType(this.biomeType != null ? BiomeType.valueOf(this.biomeType) : null)
            .gridType(this.gridType)
            .algorithm(this.algorithm)
            .seed(this.seed)
            .trapCount(this.trapCount)
            .roomCount(this.roomCount)
            .entityCount(this.entityCount)
            .createdAt(this.createdAt != null ? this.createdAt : LocalDateTime.now())
            .updatedAt(this.updatedAt != null ? this.updatedAt : LocalDateTime.now())
            .description(this.description)
            .tags(this.tags)
            .build();
    }
    
    /**
     * Create DTO from entity
     */
    public static SavedMapDTO fromEntity(SavedMap savedMap) {
        if (savedMap == null) return null;
        
        return SavedMapDTO.builder()
            .id(savedMap.getId())
            .title(savedMap.getTitle())
            .author(savedMap.getAuthor())
            .campaign(savedMap.getCampaign())
            .antlrContent(savedMap.getAntlrContent())
            .width(savedMap.getWidth())
            .height(savedMap.getHeight())
            .biomeType(savedMap.getBiomeType() != null ? savedMap.getBiomeType().name() : null)
            .gridType(savedMap.getGridType())
            .algorithm(savedMap.getAlgorithm())
            .seed(savedMap.getSeed())
            .trapCount(savedMap.getTrapCount())
            .roomCount(savedMap.getRoomCount())
            .entityCount(savedMap.getEntityCount())
            .createdAt(savedMap.getCreatedAt())
            .updatedAt(savedMap.getUpdatedAt())
            .description(savedMap.getDescription())
            .tags(savedMap.getTags())
            .build();
    }
}
