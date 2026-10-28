package ai.elthoria.models;

import ai.elthoria.models.dto.ResourcePoolLevelDTO;
import lombok.*;

import javax.persistence.*;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "resource_pool_level")
@EqualsAndHashCode(exclude = {"resourcePool"})
public class ResourcePoolLevel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private int level;

    @Column(nullable = false)
    private int maxPoints;

    @Column
    private String description;

    @ManyToOne
    @JoinColumn(name = "resource_pool_id", nullable = false)
    private ResourcePool resourcePool;

    public ResourcePoolLevelDTO mapToDTO(boolean includeIds) {
        ResourcePoolLevelDTO dto = ResourcePoolLevelDTO.builder()
                .level(this.level)
                .maxPoints(this.maxPoints)
                .description(this.description)
                .build();

        if (includeIds) {
            dto.setId(this.id);
        }
        
        return dto;
    }
}
