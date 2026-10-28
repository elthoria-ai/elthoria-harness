package ai.elthoria.models.spells;

import ai.elthoria.models.CalculatedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;

import java.util.HashMap;
import java.util.Map;

/**
 * Extensions to BonusCalculator for generating spell statistics
 */
public class SpellCalculator {

    private BonusCalculator bonusCalculator;

    public SpellCalculator(BonusCalculator bonusCalculator) {
        this.bonusCalculator = bonusCalculator;
    }

    public SpellStatistics generateSpellStatistics() {

        SpellStatistics.SpellStatisticsBuilder builder = SpellStatistics.builder();


        // Calculate caster level (includes Spell Penetration for SR checks)
        CalculatedBonus casterLevel = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL)
                        .build()
        );
        builder.casterLevel(casterLevel);


        CalculatedBonus concentrationCheck = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.CONCENTRATION_CHECK)
                        .build()
        );
        builder.concentrationCheck(concentrationCheck);

        CalculatedBonus casterLevelSpellResistance = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .rpgClass(bonusCalculator.getCharacter().getHighestClass())
                        .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME)
                        .build()
        );
        builder.casterLevelSpellResistance(casterLevelSpellResistance);

        CalculatedBonus casterLevelDispel = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .rpgClass(bonusCalculator.getCharacter().getHighestClass())
                        .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_DISPEL)
                        .build()
        );
        builder.casterLevelDispel(casterLevelDispel);
        
        // Calculate general spell resistance
        CalculatedBonus spellResistance = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SPELL_RESISTANCE)
                        .build()
        );
        builder.spellResistance(spellResistance);

        // Calculate DCs for each spell level
        Map<Integer, SpellDC> dcMap = new HashMap<>();
        Map<Integer, CalculatedBonus> defensiveDCMap = new HashMap<>();  // Add this

        for (int level = 1; level <= 9; level++) {
            dcMap.put(level, calculateSpellLevelDC(level));
            CalculatedBonus defensiveDC = bonusCalculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.DEFENSIVE_CASTING_DC)
                            .spellLevel(level)
                            .build()
            );
            defensiveDCMap.put(level, defensiveDC);
        }

        builder.defensiveCastingDCs(defensiveDCMap);  // Add this
        builder.spellDCs(dcMap);

        // Calculate school-specific DC bonuses
        Map<SpellSchool, CalculatedBonus> schoolBonuses = new HashMap<>();

        for (SpellSchool school : SpellSchool.values()) {
            CalculatedBonus schoolBonus = bonusCalculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.SPELL_DC_SCHOOL)
                            .school(school)
                            .build()
            );
            schoolBonuses.put(school, schoolBonus);
        }
        builder.schoolDCs(schoolBonuses);
        
        // Calculate damage type resistances
        Map<DamageType, CalculatedBonus> damageResistances = new HashMap<>();
        
        for (DamageType damageType : DamageType.values()) {
            UnifiedBonusType resistanceType = damageType.toResistanceType();
            CalculatedBonus resistance = bonusCalculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(resistanceType)
                            .build()
            );
            damageResistances.put(damageType, resistance);
        }
        builder.damageTypeResistances(damageResistances);

        return builder.build();
    }

    private SpellDC calculateSpellLevelDC(int spellLevel) {
        // Calculate base DC (10 + spell level + ability modifier)
        CalculatedBonus baseDC = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SPELL_DC)
                        .spellLevel(spellLevel)
                        .build()
        );

        // Add focus bonus if any
        CalculatedBonus focusBonus = bonusCalculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SPELL_FOCUS)
                        .spellLevel(spellLevel)
                        .build()
        );

        return SpellDC.builder()
                .baseSpellDC(baseDC)
                .focusBonus(focusBonus)
                .build();
    }
}