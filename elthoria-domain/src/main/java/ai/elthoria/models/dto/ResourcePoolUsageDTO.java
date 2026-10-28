package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResourcePoolUsageDTO {
    private long id;
    @JsonBackReference("character-resource-pool-usage")
    private RPGCharacterDTO character;
    private ResourcePoolDTO resourcePool;
    private Long characterId;
    private Long resourcePoolId;

    @Builder.Default
    private Map<Integer, Integer> usedPoints = new HashMap<>();
}
