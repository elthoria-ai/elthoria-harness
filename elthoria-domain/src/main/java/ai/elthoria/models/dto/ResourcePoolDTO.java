package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResourcePoolDTO {
    private long id;
    private String name;
    private String description;
    private String icon;
    private boolean hasLevels;
    private int maxLevel;
    private RPGClassDTO rpgClass;
    private Set<ResourcePoolLevelDTO> resourcePoolLevels = new HashSet<>();
    private String abilityModifierType;
    private int costPerUse = 1;
    private Long triggeredBuffId;
    private BuffDTO triggeredBuff;
    private Long sharedPoolId;
}
