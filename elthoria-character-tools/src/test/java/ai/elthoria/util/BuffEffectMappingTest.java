package ai.elthoria.util;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.Buff;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuffEffectMappingTest {

    @Test
    void mapsRepresentativeBuffEffectsToStableBonuses() {
        Buff haste = BuffEffectMapping.createBuff("Haste", 1);

        assertEquals(5, haste.getEffects().size());
        assertBonus(haste.getEffects().get(0), UnifiedBonusType.REFLEX_SAVE, 1);
        assertBonus(haste.getEffects().get(1), UnifiedBonusType.DODGE, 1);
        assertBonus(haste.getEffects().get(2), UnifiedBonusType.ATTACK, 1);
        assertBonus(haste.getEffects().get(3), UnifiedBonusType.SPEED, 30);
        assertBonus(haste.getEffects().get(4), UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1);
        assertEquals(0, haste.getEffects().get(4).getDeriveAttackBonusFromBaseAttackAt());
        assertTrue(haste.getEffects().stream()
                .allMatch(effect -> effect.getSource() == BonusSourceType.BUFF));

        Buff enlargePerson = BuffEffectMapping.createBuff("Enlarge Person", 1);
        assertTrue(enlargePerson.getEffects().stream().anyMatch(effect ->
                effect.getBonusType() == UnifiedBonusType.SIZE
                        && effect.getDirectAbilityType() == AbilityType.STRENGTH
                        && effect.getAmount() == 2));
        assertTrue(enlargePerson.getEffects().stream().anyMatch(effect ->
                effect.getBonusType() == UnifiedBonusType.SIZE
                        && effect.getDirectAbilityType() == AbilityType.DEXTERITY
                        && effect.getAmount() == -2));
        assertTrue(enlargePerson.getEffects().stream().anyMatch(effect ->
                effect.getBonusType() == UnifiedBonusType.NATURAL
                        && effect.getAmount() == -1));

        Buff powerAttack = BuffEffectMapping.createBuff("Power Attack", 1);
        UnifiedBonus globalPenalty = powerAttack.getEffects().stream()
                .filter(effect -> effect.getBonusType() == UnifiedBonusType.ATTACK)
                .findFirst()
                .orElseThrow();
        assertEquals(-3, globalPenalty.getAmount());
        assertEquals(-3.0, globalPenalty.getGlobalPenalty());
        assertTrue(globalPenalty.isPenaltyApplicableToAll());
    }

    @Test
    void scalesFiniteDurationsAndPreservesIndefiniteValues() {
        assertEquals(10, BuffEffectMapping.getBuffDuration("Haste"));
        assertEquals(30, BuffEffectMapping.createBuff("Haste", 3).getDuration());

        assertEquals(-1, BuffEffectMapping.getBuffDuration("Power Attack"));
        assertEquals(-1, BuffEffectMapping.createBuff("Power Attack", 3).getDuration());
        assertEquals(-2, BuffEffectMapping.getBuffDuration("Flanking"));
        assertEquals(-2, BuffEffectMapping.createBuff("Flanking", 3).getDuration());
    }

    @Test
    void exposesStackabilityAsAStableBuffContract() {
        assertTrue(BuffEffectMapping.isStackable("Divine Favor"));
        assertTrue(BuffEffectMapping.isStackable("Smite"));
        assertFalse(BuffEffectMapping.isStackable("Haste"));
        assertFalse(BuffEffectMapping.isStackable("Power Attack"));
    }

    @Test
    void returnsNullAndDefaultMetadataForUnknownBuffMappings() {
        assertNull(BuffEffectMapping.createBuff("Unknown Buff", 5));
        assertEquals(-1, BuffEffectMapping.getBuffDuration("Unknown Buff"));
        assertFalse(BuffEffectMapping.isStackable("Unknown Buff"));
        assertFalse(BuffEffectMapping.getBuffEffects().containsKey("Unknown Buff"));
    }

    @Test
    void createsIndependentEffectInstancesForEachBuff() {
        Buff first = BuffEffectMapping.createBuff("Haste", 1);
        Buff second = BuffEffectMapping.createBuff("Haste", 1);

        assertNotSame(first, second);
        assertNotSame(first.getEffects(), second.getEffects());
        for (int index = 0; index < first.getEffects().size(); index++) {
            assertNotSame(first.getEffects().get(index), second.getEffects().get(index));
            assertSame(first, first.getEffects().get(index).getBuff());
            assertSame(second, second.getEffects().get(index).getBuff());
        }

        first.getEffects().get(0).setAmount(99);
        assertEquals(1, second.getEffects().get(0).getAmount());
    }

    private static void assertBonus(UnifiedBonus bonus, UnifiedBonusType type, int amount) {
        assertEquals(type, bonus.getBonusType());
        assertEquals(amount, bonus.getAmount());
    }
}
