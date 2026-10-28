package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessoryRequest {
    private String name;
    private AccessoryType type;
    private String description;
    private List<UnifiedBonus> bonuses;
}