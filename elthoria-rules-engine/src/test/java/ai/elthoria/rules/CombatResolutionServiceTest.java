package ai.elthoria.rules;

import ai.elthoria.rules.CombatResolutionService.AttackRollResult;
import ai.elthoria.rules.CombatResolutionService.FullAttackRequest;
import ai.elthoria.rules.CombatResolutionService.FullAttackResult;
import ai.elthoria.rules.spi.RuleToggleProvider;
import ai.elthoria.services.DiceRollerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class CombatResolutionServiceTest {

    private static final RuleToggleProvider ALL_ENABLED = (gameId, feature) -> true;

    @Test
    void naturalOneMissesWithoutDamageOrCriticalRollsEvenWithHugeBonus() {
        CountingDiceRoller dice = new CountingDiceRoller(1);

        AttackRollResult result = service(dice).resolveAttack(1_000, -10_000, 2, 4, 20, 1_000, 10_000);

        assertTrue(result.isNaturalOne());
        assertFalse(result.isNaturalTwenty());
        assertFalse(result.isHit());
        assertFalse(result.isCriticalThreat());
        assertFalse(result.isCriticalConfirmed());
        assertNull(result.getConfirmationRoll());
        assertEquals(0, result.getDamage());
        assertEquals(List.of(), result.getDamageRolls());
        assertThrows(UnsupportedOperationException.class, () -> result.getDamageRolls().add(1));
        dice.assertCalls(20);
    }

    @Test
    void naturalTwentyHitsButNaturalOneConfirmationFailsEvenWithHugeBonus() {
        CountingDiceRoller dice = new CountingDiceRoller(20, 6, 1);

        AttackRollResult result = service(dice).resolveAttack(1_000, 100, 20, 4, 1, 8, 2);

        assertTrue(result.isHit());
        assertTrue(result.isNaturalTwenty());
        assertTrue(result.isCriticalThreat());
        assertFalse(result.isCriticalConfirmed());
        assertEquals(Integer.valueOf(1), result.getConfirmationRoll());
        assertEquals(8, result.getDamage());
        assertEquals(List.of(6), result.getDamageRolls());
        dice.assertCalls(20, 8, 20);
    }

    @Test
    void naturalTwentyConfirmsAgainstHugeAcEvenWithNegativeBonus() {
        CountingDiceRoller dice = new CountingDiceRoller(20, 2, 20, 5);

        AttackRollResult result = service(dice).resolveAttack(-1_000, 10_000, 20, 2, 1, 8, 3);

        assertTrue(result.isHit());
        assertTrue(result.isCriticalThreat());
        assertTrue(result.isCriticalConfirmed());
        assertEquals(Integer.valueOf(20), result.getConfirmationRoll());
        assertEquals(13, result.getDamage());
        assertEquals(List.of(2, 5), result.getDamageRolls());
        dice.assertCalls(20, 8, 20, 8);
    }

    @Test
    void expandedRangeIsNotAThreatUnlessTheAttackHits() {
        CountingDiceRoller dice = new CountingDiceRoller(19);

        AttackRollResult result = service(dice).resolveAttack(0, 20, 18, 2, 1, 8, 3);

        assertFalse(result.isHit());
        assertFalse(result.isCriticalThreat());
        assertFalse(result.isCriticalConfirmed());
        assertNull(result.getConfirmationRoll());
        assertEquals(0, result.getDamage());
        assertEquals(List.of(), result.getDamageRolls());
        dice.assertCalls(20);
    }

    @Test
    void ordinaryConfirmationMustMeetAc() {
        CountingDiceRoller dice = new CountingDiceRoller(19, 4, 17);

        AttackRollResult result = service(dice).resolveAttack(3, 21, 19, 2, 1, 8, 2);

        assertTrue(result.isHit());
        assertTrue(result.isCriticalThreat());
        assertFalse(result.isCriticalConfirmed());
        assertEquals(Integer.valueOf(17), result.getConfirmationRoll());
        assertEquals(6, result.getDamage());
        assertEquals(List.of(4), result.getDamageRolls());
        dice.assertCalls(20, 8, 20);
    }

    @Test
    void criticalMultiplierUsesFreshDiceAndAuditsThemInActualRollOrder() {
        CountingDiceRoller dice = new CountingDiceRoller(19, 2, 4, 15, 1, 6, 3, 5);

        AttackRollResult result = service(dice).resolveAttack(5, 20, 18, 3, 2, 6, 3);

        assertEquals(19, result.getD20Roll());
        assertEquals(24, result.getTotalAttackRoll());
        assertTrue(result.isHit());
        assertTrue(result.isCriticalThreat());
        assertTrue(result.isCriticalConfirmed());
        assertEquals(Integer.valueOf(15), result.getConfirmationRoll());
        assertEquals(30, result.getDamage()); // (2 + 4 + 3) + (1 + 6 + 3) + (3 + 5 + 3)
        assertEquals(List.of(2, 4, 1, 6, 3, 5), result.getDamageRolls());
        assertThrows(UnsupportedOperationException.class, () -> result.getDamageRolls().set(0, 6));
        dice.assertCalls(20, 6, 6, 20, 6, 6, 6, 6);
    }

    @Test
    void ordinaryHitHasOnlyItsActualDamageDiceAndNoConfirmation() {
        CountingDiceRoller dice = new CountingDiceRoller(12, 4, 3);

        AttackRollResult result = service(dice).resolveAttack(5, 17, 20, 2, 2, 6, -1);

        assertTrue(result.isHit());
        assertFalse(result.isCriticalThreat());
        assertFalse(result.isCriticalConfirmed());
        assertNull(result.getConfirmationRoll());
        assertEquals(6, result.getDamage());
        assertEquals(List.of(4, 3), result.getDamageRolls());
        dice.assertCalls(20, 6, 6);
    }

    @Test
    void genericResolverPreservesItsExistingMinimumDamageBehavior() {
        CountingDiceRoller dice = new CountingDiceRoller(12, 1);

        AttackRollResult result = service(dice).resolveAttack(0, 12, 20, 2, 1, 2, -10_000);

        assertEquals(1, result.getDamage());
        assertEquals(List.of(1), result.getDamageRolls());
        dice.assertCalls(20, 2);
    }

    @ParameterizedTest
    @MethodSource("invalidAttackInputs")
    void rejectsInvalidNumericalInputsBeforeAnyDice(int bonus, int ac, int range, int multiplier,
                                                  int count, int sides, int damageBonus) {
        CountingDiceRoller dice = new CountingDiceRoller();

        assertThrows(IllegalArgumentException.class,
                () -> service(dice).resolveAttack(bonus, ac, range, multiplier, count, sides, damageBonus));

        dice.assertCalls();
    }

    private static Stream<Arguments> invalidAttackInputs() {
        int[] valid = {5, 15, 20, 2, 1, 8, 3};
        int[][] invalidValues = {
                {-1_001, 1_001, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {-10_001, 10_001, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {1, 21, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {1, 5, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {0, 21, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {1, 1_001, Integer.MIN_VALUE, Integer.MAX_VALUE},
                {-10_001, 10_001, Integer.MIN_VALUE, Integer.MAX_VALUE}
        };
        Stream.Builder<Arguments> cases = Stream.builder();
        for (int field = 0; field < valid.length; field++) {
            for (int value : invalidValues[field]) {
                int[] invalid = valid.clone();
                invalid[field] = value;
                cases.add(arguments(invalid[0], invalid[1], invalid[2], invalid[3],
                        invalid[4], invalid[5], invalid[6]));
            }
        }
        return cases.build();
    }

    @ParameterizedTest
    @MethodSource("validBoundaryInputs")
    void acceptsInclusiveGenericNumericalBounds(int bonus, int ac, int range, int multiplier,
                                               int count, int sides, int damageBonus) {
        CountingDiceRoller dice = new CountingDiceRoller(1);

        assertFalse(service(dice).resolveAttack(bonus, ac, range, multiplier, count, sides, damageBonus).isHit());

        dice.assertCalls(20);
    }

    private static Stream<Arguments> validBoundaryInputs() {
        return Stream.of(arguments(-1_000, -10_000, 2, 2, 1, 2, -10_000),
                arguments(1_000, 10_000, 20, 4, 20, 1_000, 10_000));
    }

    @Test
    void fullAttackKeepsMainThenOffHandOrderingSituationalBonusAndTotals() {
        CountingDiceRoller dice = new CountingDiceRoller(12, 5, 2, 19, 3, 5, 2);

        FullAttackResult result = service(dice).resolveFullAttack(fullAttackRequest());

        assertEquals(3, result.getTotalAttacks());
        assertEquals(2, result.getHitsLanded());
        assertEquals(14, result.getTotalDamage());
        assertEquals(List.of(12, 7, 10), result.getAttacks().stream().map(AttackRollResult::getAttackBonus).toList());
        assertEquals(List.of(7, 0, 7), result.getAttacks().stream().map(AttackRollResult::getDamage).toList());
        assertEquals(List.of(5), result.getAttacks().get(0).getDamageRolls());
        assertEquals(List.of(), result.getAttacks().get(1).getDamageRolls());
        assertEquals(List.of(3, 2), result.getAttacks().get(2).getDamageRolls());
        assertEquals(Integer.valueOf(5), result.getAttacks().get(2).getConfirmationRoll());
        dice.assertCalls(20, 8, 20, 20, 4, 20, 4);
    }

    @Test
    void fullAttackWithoutOffHandIgnoresUnusedOffHandProfile() {
        CountingDiceRoller dice = new CountingDiceRoller(12, 5, 2);
        FullAttackRequest request = fullAttackRequest();
        request.setOffHandAttackBonuses(null);
        request.setOffHandDamageSides(0);
        request.setOffHandCritMultiplier(0);

        FullAttackResult result = service(dice).resolveFullAttack(request);

        assertEquals(2, result.getTotalAttacks());
        assertEquals(1, result.getHitsLanded());
        assertEquals(7, result.getTotalDamage());
        dice.assertCalls(20, 8, 20);
    }

    @Test
    void emptyFullAttackDoesNotValidateUnusedWeaponProfilesOrRollDice() {
        CountingDiceRoller dice = new CountingDiceRoller();
        FullAttackRequest request = FullAttackRequest.builder()
                .mainHandAttackBonuses(List.of()).build();

        FullAttackResult result = service(dice).resolveFullAttack(request);

        assertEquals(List.of(), result.getAttacks());
        assertEquals(0, result.getTotalDamage());
        assertEquals(0, result.getTotalAttacks());
        dice.assertCalls();
    }

    @ParameterizedTest
    @MethodSource("invalidFullAttackRequests")
    void validatesTheEntireFullAttackBeforeConsumingAnyDice(FullAttackRequest request) {
        CountingDiceRoller dice = new CountingDiceRoller();

        assertThrows(IllegalArgumentException.class, () -> service(dice).resolveFullAttack(request));

        dice.assertCalls();
    }

    private static Stream<FullAttackRequest> invalidFullAttackRequests() {
        FullAttackRequest laterBonus = fullAttackRequest();
        laterBonus.setMainHandAttackBonuses(List.of(10, 1_001));
        FullAttackRequest combinedBonus = fullAttackRequest();
        combinedBonus.setMainHandAttackBonuses(List.of(10, 999));
        FullAttackRequest offHandCombinedBonus = fullAttackRequest();
        offHandCombinedBonus.setOffHandAttackBonuses(List.of(999));
        FullAttackRequest offHandDamage = fullAttackRequest();
        offHandDamage.setOffHandDamageSides(1);
        FullAttackRequest mainHandCritical = fullAttackRequest();
        mainHandCritical.setMainHandCritRange(21);
        FullAttackRequest hugeSituational = fullAttackRequest();
        hugeSituational.setSituationalBonus(Integer.MAX_VALUE);
        FullAttackRequest hugeAc = fullAttackRequest();
        hugeAc.setTargetAC(Integer.MAX_VALUE);
        FullAttackRequest missingMainHand = fullAttackRequest();
        missingMainHand.setMainHandAttackBonuses(null);
        FullAttackRequest nullBonus = fullAttackRequest();
        nullBonus.setMainHandAttackBonuses(Arrays.asList(10, null));
        return Stream.of(null, laterBonus, combinedBonus, offHandCombinedBonus, offHandDamage,
                mainHandCritical, hugeSituational, hugeAc, missingMainHand, nullBonus);
    }

    private static FullAttackRequest fullAttackRequest() {
        return FullAttackRequest.builder()
                .mainHandAttackBonuses(List.of(10, 5))
                .mainHandCritRange(20).mainHandCritMultiplier(2)
                .mainHandDamageDice(1).mainHandDamageSides(8).mainHandDamageBonus(2)
                .offHandAttackBonuses(List.of(8))
                .offHandCritRange(19).offHandCritMultiplier(2)
                .offHandDamageDice(1).offHandDamageSides(4).offHandDamageBonus(1)
                .targetAC(15).situationalBonus(2)
                .build();
    }

    private static CombatResolutionService service(CountingDiceRoller dice) {
        return new CombatResolutionService(dice, ALL_ENABLED);
    }

    private static class CountingDiceRoller extends DiceRollerService {
        private final int[] rolls;
        private final List<Integer> requestedSides = new ArrayList<>();
        private int calls;

        private CountingDiceRoller(int... rolls) {
            this.rolls = rolls.clone();
        }

        @Override
        public int rollDie(int sides) {
            assertTrue(calls < rolls.length, "Unexpected extra dice roll");
            int roll = rolls[calls++];
            requestedSides.add(sides);
            assertTrue(roll >= 1 && roll <= sides, "Scripted roll must fit the requested die");
            return roll;
        }

        private void assertCalls(int... sides) {
            assertEquals(rolls.length, calls, "Every scripted die should be consumed exactly once");
            assertEquals(sides.length, calls, "Unexpected dice call count");
            assertEquals(Arrays.stream(sides).boxed().toList(), requestedSides, "Unexpected dice call order");
        }
    }
}
