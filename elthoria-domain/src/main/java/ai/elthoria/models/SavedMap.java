package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity for storing TTRPG maps in ANTLR markup format
 */
@Entity
@Table(name = "saved_maps")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedMap {
    @Id
    @Column(name = "id", length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(nullable = false)
    private String title;
    
    @Column(nullable = false)
    private String author;
    
    @Column(nullable = false)
    private String campaign;
    
    @Lob
    @Column(name = "antlr_content", columnDefinition = "TEXT", nullable = false)
    private String antlrContent; // The complete ANTLR markup
    
    // Extracted metadata for searching/filtering
    @Column(name = "width")
    private Integer width;
    
    @Column(name = "height")
    private Integer height;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "biome_type")
    private BiomeType biomeType;
    
    @Column(name = "grid_type")
    private String gridType;
    
    @Column(name = "algorithm")
    private String algorithm;
    
    @Column(name = "seed")
    private Long seed;
    
    // Counts for filtering
    @Column(name = "trap_count")
    private Integer trapCount;
    
    @Column(name = "room_count")
    private Integer roomCount;
    
    @Column(name = "entity_count")
    private Integer entityCount;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    // Optional user-provided metadata
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "tags")
    private String tags; // Comma-separated tags
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
