package ai.elthoria.util;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BonusColumnMapperTest {

    @Test
    void mapsRepresentativeCoreColumnsToTypedBonuses() {
        List<UnifiedBonus> bonuses = BonusColumnMapper.mapColumnToBonuses(
                "ac_dex",
                "character sheet",
                3,
                BonusSourceType.ITEM,
                false,
                false,
                false);

        assertEquals(1, bonuses.size());
        UnifiedBonus bonus = bonuses.get(0);
        assertEquals(UnifiedBonusType.DEX_AC_BONUS, bonus.getBonusType());
        assertEquals(AbilityType.DEXTERITY, bonus.getDirectAbilityType());
        assertEquals(3, bonus.getAmount());
        assertEquals(BonusSourceType.ITEM, bonus.getSource());
    }

    @Test
    void exposesTouchAndFlatFootedAcApplicabilityRules() {
        assertTrue(BonusColumnMapper.shouldApplyToTouchAC(UnifiedBonusType.DEX_AC_BONUS));
        assertTrue(BonusColumnMapper.shouldApplyToTouchAC(UnifiedBonusType.ARMOR_CLASS));
        assertFalse(BonusColumnMapper.shouldApplyToTouchAC(UnifiedBonusType.ARMOR));
        assertFalse(BonusColumnMapper.shouldApplyToTouchAC(UnifiedBonusType.NATURAL));
        assertFalse(BonusColumnMapper.shouldApplyToTouchAC(UnifiedBonusType.SHIELD));

        assertFalse(BonusColumnMapper.shouldApplyToFlatFootedAC(UnifiedBonusType.DEX_AC_BONUS));
        assertTrue(BonusColumnMapper.shouldApplyToFlatFootedAC(UnifiedBonusType.ARMOR_CLASS));
    }

    @Test
    void mapsFeatBonusesPenaltiesAndAdditionalAttacks() {
        List<UnifiedBonus> powerAttack = BonusColumnMapper.getBonusesForFeat(
                "Power Attack",
                false,
                false,
                false);

        assertTrue(powerAttack.stream().anyMatch(bonus ->
                bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS
                        && bonus.getAmount() == 9
                        && bonus.getSource() == BonusSourceType.FEAT));

        assertTrue(powerAttack.stream().anyMatch(bonus ->
                bonus.getBonusType() == UnifiedBonusType.ATTACK
                        && bonus.getGlobalPenalty() == 2.0
                        && bonus.isPenaltyApplicableToAll()
                        && bonus.getSource() == BonusSourceType.FEAT));

        assertEquals(1, BonusColumnMapper.getAdditionalAttackCount(
                List.of("Rapid Shot"),
                false));
        assertEquals(1, BonusColumnMapper.getAdditionalAttackCount(
                List.of("Improved Two-Weapon Fighting"),
                true));
    }

    @Test
    void mapsBuffBonusesAndGlobalPenalties() {
        List<UnifiedBonus> charge = BonusColumnMapper.mapColumnToBonuses(
                "AB_UNTYPED",
                "Charge",
                0,
                BonusSourceType.BUFF,
                false,
                false,
                false);

        assertTrue(charge.stream().anyMatch(bonus ->
                bonus.getBonusType() == UnifiedBonusType.ATTACK
                        && bonus.getAmount() == 0));
        assertTrue(charge.stream().anyMatch(bonus ->
                bonus.getBonusType() == UnifiedBonusType.ATTACK
                        && bonus.getAmount() == 2
                        && bonus.getSource() == BonusSourceType.BUFF));
        assertTrue(charge.stream().anyMatch(bonus ->
                bonus.getBonusType() == UnifiedBonusType.ARMOR_CLASS
                        && bonus.getGlobalPenalty() == 2.0
                        && bonus.isPenaltyApplicableToAll()
                        && bonus.getSource() == BonusSourceType.BUFF));
    }

    @Test
    void returnsNoBonusForUnknownPublicMappings() {
        assertTrue(BonusColumnMapper.mapColumnToBonuses(
                "UNKNOWN_COLUMN",
                "character sheet",
                7,
                BonusSourceType.ITEM,
                false,
                false,
                false).isEmpty());
        assertTrue(BonusColumnMapper.getBonusesForFeat(
                "Unknown feat",
                false,
                false,
                false).isEmpty());
        assertTrue(BonusColumnMapper.getGlobalPenalties(
                List.of("Unknown feat")).isEmpty());
    }
}
