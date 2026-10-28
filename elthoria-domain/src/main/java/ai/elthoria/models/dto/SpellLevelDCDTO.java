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
public class SpellLevelDCDTO {
    private int level;
    private int baseTotal;
    private BonusDetailsDTO baseDetails;
    private BonusDetailsDTO focusDetails;
    private Map<String, Integer> schoolTotals;  // School name -> total DC
}