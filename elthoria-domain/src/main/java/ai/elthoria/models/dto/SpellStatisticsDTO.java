package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.spells.DamageType;
import ai.elthoria.models.spells.SpellDC;
import ai.elthoria.models.spells.SpellSchool;
import ai.elthoria.models.spells.SpellStatistics;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpellStatisticsDTO {
    private BonusDetailsDTO casterLevel;
    private BonusDetailsDTO concentrationCheck;
    private Map<Integer, SpellDCDTO> spellDCs;
    private Map<SpellSchool, BonusDetailsDTO> schoolDCs;
    private BonusDetailsDTO casterLevelSpellResistance;
    private BonusDetailsDTO casterLevelDispel;
    private Map<Integer, BonusDetailsDTO> defensiveCastingDCs;
    private BonusDetailsDTO spellResistance;
    private Map<DamageType, BonusDetailsDTO> damageTypeResistances;
    
    public static SpellStatisticsDTO createFrom(SpellStatistics stats) {
        // Handle defensive casting DCs
        Map<Integer, BonusDetailsDTO> defensiveDCs = new HashMap<>();
        if (stats.getDefensiveCastingDCs() != null) {
            stats.getDefensiveCastingDCs().forEach((level, dc) ->
                    defensiveDCs.put(level, BonusDetailsDTO.createFrom(dc)));
        }
        
        // Handle damage type resistances
        Map<DamageType, BonusDetailsDTO> damageResistances = new HashMap<>();
        if (stats.getDamageTypeResistances() != null) {
            stats.getDamageTypeResistances().forEach((damageType, resistance) ->
                    damageResistances.put(damageType, BonusDetailsDTO.createFrom(resistance)));
        }

        return SpellStatisticsDTO.builder()
                .concentrationCheck(BonusDetailsDTO.createFrom(stats.getConcentrationCheck()))
                .defensiveCastingDCs(defensiveDCs)
                .casterLevel(BonusDetailsDTO.createFrom(stats.getCasterLevel()))
                .spellDCs(stats.getSpellDCs().entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> SpellDCDTO.createFrom(e.getValue())
                        )))
                .schoolDCs(stats.getSchoolDCs().entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> BonusDetailsDTO.createFrom(e.getValue())
                        )))
                .casterLevelDispel(BonusDetailsDTO.createFrom(stats.getCasterLevelDispel()))
                .casterLevelSpellResistance(BonusDetailsDTO.createFrom(stats.getCasterLevelSpellResistance()))
                .spellResistance(stats.getSpellResistance() != null ? 
                        BonusDetailsDTO.createFrom(stats.getSpellResistance()) : null)
                .damageTypeResistances(damageResistances)
                .build();
    }
}