package ai.elthoria.models;

import ai.elthoria.models.dto.ResourcePoolDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "resource_pool")
public class ResourcePool {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String icon;

    @Column(nullable = false)
    private boolean hasLevels;

    @Column(nullable = false)
    private int maxLevel;

    @ManyToOne
    @JoinColumn(name = "rpg_class_id")
    private RPGClass rpgClass;

    /**
     * Optional ability type whose modifier is added to the level-based maxPoints.
     * e.g. "CHARISMA" for Lay on Hands (CHA mod + level/2 uses/day).
     * Null means no ability modifier is added — maxPoints is used as-is.
     */
    @Column
    private String abilityModifierType;

    /**
     * Optional reference to a parent resource pool that this pool draws charges from.
     * e.g. Paladin Channel Energy draws from Lay on Hands charges.
     * When set, this pool does not track its own usage — it consumes from the parent.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "shared_pool_id")
    private ResourcePool sharedPool;

    /**
     * How many charges from the parent (sharedPool) each use of this pool consumes.
     * e.g. Channel Energy costs 2 Lay on Hands uses, so costPerUse = 2.
     * Only meaningful when sharedPool is set. Defaults to 1.
     */
    @Column
    @Builder.Default
    private int costPerUse = 1;

    /**
     * Optional buff that gets auto-toggled ON when this resource is used.
     * When a character spends a use of this resource, the linked buff is
     * automatically enabled on that character.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "triggered_buff_id")
    private Buff triggeredBuff;

    @OneToMany(mappedBy = "resourcePool", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<ResourcePoolLevel> resourcePoolLevels = new HashSet<>();

    @OneToMany(mappedBy = "resourcePool", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<ResourcePoolUsage> resourcePoolUsages = new HashSet<>();

    public ResourcePoolDTO mapToDTO(boolean includeIds) {
        ResourcePoolDTO dto = ResourcePoolDTO.builder()
                .name(this.name)
                .description(this.description)
                .icon(this.icon)
                .hasLevels(this.hasLevels)
                .maxLevel(this.maxLevel)
                .abilityModifierType(this.abilityModifierType)
                .costPerUse(this.costPerUse)
                .build();

        if (includeIds) {
            dto.setId(this.id);

            if (this.rpgClass != null) {
                dto.setRpgClass(this.rpgClass.mapToDTO(true));
            }

            if (this.sharedPool != null) {
                dto.setSharedPoolId(this.sharedPool.getId());
            }

            if (this.triggeredBuff != null) {
                dto.setTriggeredBuffId(this.triggeredBuff.getId());
                dto.setTriggeredBuff(this.triggeredBuff.mapToDTO(true));
            }

            if (this.resourcePoolLevels != null && !this.resourcePoolLevels.isEmpty()) {
                Set<ResourcePoolLevel> levels = new HashSet<>();
                this.resourcePoolLevels.forEach(level -> levels.add(level));
                dto.setResourcePoolLevels(levels.stream().map(input -> input.mapToDTO(true)).collect(Collectors.toSet()));
            }
        }

        return dto;
    }
}
