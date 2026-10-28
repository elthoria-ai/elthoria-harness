package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.SpellLevel;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpellLevelDTO {
    private long id;
    private String className;
    private int level;

    public SpellLevel mapToEntity(boolean includeIds) {
        // Note: The rpgClass will need to be resolved separately by looking up the className
        // This is typically done in a service layer that has access to repositories
        return SpellLevel.builder()
                .id(includeIds ? this.id : 0)
                .level(this.level)
                // The rpgClass field is set elsewhere after className lookup
                .build();
    }
}