package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SpellDCDetailsDTO {
    private Map<Integer, SpellLevelDCDTO> spellLevelDCs;
    private Map<String, SchoolDCDTO> schoolDCs;
}
