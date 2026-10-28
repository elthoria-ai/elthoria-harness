package ai.elthoria.models;

import ai.elthoria.models.dto.ResourcePoolUsageDTO;
import lombok.*;

import javax.persistence.*;
import java.util.HashMap;
import java.util.Map;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(exclude = {"resourcePool","character"})
@Table(name = "resource_pool_usage")
public class ResourcePoolUsage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @ManyToOne
    @JoinColumn(name = "resource_pool_id")
    private ResourcePool resourcePool;

    @ElementCollection
    @CollectionTable(name = "resource_pool_usage_points",
            joinColumns = @JoinColumn(name = "resource_pool_usage_id"))
    @MapKeyColumn(name = "resource_level")
    @Column(name = "used_points")
    private Map<Integer, Integer> usedPoints = new HashMap<>();

    public ResourcePoolUsageDTO mapToDTO(boolean includeIds) {
        ResourcePoolUsageDTO dto = ResourcePoolUsageDTO.builder()
                .usedPoints(this.usedPoints)
                .build();

        if (includeIds) {
            dto.setId(this.id);

            // Set lightweight ID fields for frontend identification
            if (this.character != null) {
                dto.setCharacterId(this.character.getId());
            }

            if (this.resourcePool != null) {
                dto.setResourcePoolId(this.resourcePool.getId());
            }
        }

        return dto;
    }
}
