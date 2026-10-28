package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllBonusesDTO {
    private BonusDetailsDTO armorClass;
    private BonusDetailsDTO touch;
    private BonusDetailsDTO flatFooted;
    private AttackBonusesDTO attacks;
    private BonusDetailsDTO damage;
    private SavingThrowsDTO saves;
    private Map<String, BonusDetailsDTO> skills;
    private BonusDetailsDTO cmb;
    private BonusDetailsDTO cmd;
    private BonusDetailsDTO initiative;
    private BonusDetailsDTO concentrationCheck;
}