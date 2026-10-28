package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavingThrowsDTO {
    private BonusDetailsDTO fortitude;
    private BonusDetailsDTO reflex;
    private BonusDetailsDTO will;
}
