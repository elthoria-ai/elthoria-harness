package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import ai.elthoria.models.CustomIcon;
import ai.elthoria.models.IconType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomIconDTO {
    private long id;
    private String name;
    private String description;
    private String iconPath;
    private String materialIconName;
    private IconType iconType;
    private Long campaignId;

    /**
     * Maps this DTO to its entity representation.
     * @return The entity representation of this DTO
     */
    public CustomIcon mapToEntity() {
        return mapToEntity(true);
    }

    /**
     * Maps this DTO to its entity representation.
     * @param includeIds Whether to include IDs in the entity
     * @return The entity representation of this DTO
     */
    public CustomIcon mapToEntity(boolean includeIds) {
        CustomIcon.CustomIconBuilder builder = CustomIcon.builder()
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
