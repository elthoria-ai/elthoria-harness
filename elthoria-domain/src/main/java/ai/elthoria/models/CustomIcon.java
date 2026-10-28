package ai.elthoria.models;

import ai.elthoria.models.dto.CustomIconDTO;
import lombok.*;

import javax.persistence.*;

/**
 * Represents a custom icon that can be associated with buffs, feats, or class features.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "custom_icons")
public class CustomIcon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @Column(nullable = false)
    private String iconPath;

    @Column
    private String materialIconName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IconType iconType;

    /**
     * Maps this entity to its DTO representation.
     * @return The DTO representation of this entity
     */
    public CustomIconDTO mapToDTO() {
        return mapToDTO(true);
    }

    /**
     * Maps this entity to its DTO representation.
     * @param includeIds Whether to include IDs in the DTO
     * @return The DTO representation of this entity
     */
    public CustomIconDTO mapToDTO(boolean includeIds) {
        CustomIconDTO.CustomIconDTOBuilder builder = CustomIconDTO.builder()
                .name(this.name)
                .description(this.description)
                .iconPath(this.iconPath)
                .materialIconName(this.materialIconName)
                .iconType(this.iconType);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
