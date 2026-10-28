package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.AbilityType;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CharacterStatsDTO {
    private RPGCharacterDTO character;
    private BonusDetailsDTO hitPoints;
    private BonusDetailsDTO armorClass;
    private BonusDetailsDTO initiative;
    private SavingThrowsDTO saves;
    private Map<AbilityType, BonusDetailsDTO> abilityScores;
}
