package ai.elthoria.rules;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionEconomyTrackerTest {

    @Test
    void secondMoveConsumesStandardAndPreventsThirdMove() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();

        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.isMoveUsed());
        assertFalse(tracker.isStandardUsed());
        assertTrue(tracker.canUse(ActionType.STANDARD));
        assertTrue(tracker.canUse(ActionType.MOVE));
        assertTrue(tracker.canConvertStandardToMove());
        assertRejectedWithoutMutation(tracker, ActionType.FULL_ROUND);

        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.isMoveUsed());
        assertTrue(tracker.isStandardUsed());
        assertFalse(tracker.isFullRoundUsed());
        assertFalse(tracker.canConvertStandardToMove());
        assertEquals("STD MOV", tracker.getSummary());
        assertEquals(List.of("Move Action", "Move Action"), tracker.getActionLog());
        assertMainBudgetExhausted(tracker);
        assertTrue(tracker.canUse(ActionType.SWIFT));
        assertTrue(tracker.useAction(ActionType.SWIFT));
    }

    @Test
    void standardAndMoveCanBeTakenInEitherOrder() {
        for (ActionType first : List.of(ActionType.STANDARD, ActionType.MOVE)) {
            ActionEconomyTracker tracker = new ActionEconomyTracker();
            ActionType second = first == ActionType.STANDARD ? ActionType.MOVE : ActionType.STANDARD;

            assertTrue(tracker.useAction(first));
            assertTrue(tracker.canUse(second));
            assertTrue(tracker.useAction(second));
            assertMainBudgetExhausted(tracker);
            assertTrue(tracker.useAction(ActionType.SWIFT));
            assertEquals(List.of(first.getDisplayName(), second.getDisplayName(), "Swift Action"),
                    tracker.getActionLog());
        }
    }

    @Test
    void swiftCanPrecedeBothMovesWithoutSpendingTheirBudgets() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();

        assertTrue(tracker.useAction(ActionType.SWIFT));
        assertFalse(tracker.isStandardUsed());
        assertFalse(tracker.isMoveUsed());
        assertRejectedWithoutMutation(tracker, ActionType.SWIFT);
        assertRejectedWithoutMutation(tracker, ActionType.IMMEDIATE);
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertMainBudgetExhausted(tracker);
    }

    @Test
    void fullRoundConsumesStandardAndMoveButLeavesSwiftAvailable() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();

        assertTrue(tracker.canUse(ActionType.FULL_ROUND));
        assertTrue(tracker.useAction(ActionType.FULL_ROUND));
        assertTrue(tracker.isFullRoundUsed());
        assertTrue(tracker.isStandardUsed());
        assertTrue(tracker.isMoveUsed());
        assertFalse(tracker.canConvertStandardToMove());
        assertMainBudgetExhausted(tracker);
        assertTrue(tracker.useAction(ActionType.SWIFT));
        assertRejectedWithoutMutation(tracker, ActionType.SWIFT);
        assertEquals(List.of("Full-Round Action", "Swift Action"), tracker.getActionLog());
    }

    @Test
    void freeAndNotAnActionRemainUnlimitedWhenBudgetsAreExhausted() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.SWIFT));
        List<Boolean> exhaustedState = budgetState(tracker);
        String exhaustedSummary = tracker.getSummary();

        for (int repetition = 0; repetition < 3; repetition++) {
            for (ActionType action : List.of(ActionType.FREE, ActionType.NOT_AN_ACTION)) {
                assertTrue(tracker.canUse(action));
                assertTrue(tracker.useAction(action));
                assertEquals(exhaustedState, budgetState(tracker));
                assertEquals(exhaustedSummary, tracker.getSummary());
            }
        }
        assertEquals(List.of("Move Action", "Move Action", "Swift Action",
                "Free Action", "Not an Action", "Free Action", "Not an Action",
                "Free Action", "Not an Action"), tracker.getActionLog());
        assertMainBudgetExhausted(tracker);
    }

    @Test
    void resetRestoresTwoMoveBudgetAndClearsHistory() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.SWIFT));

        tracker.reset(false);

        assertEquals(List.of(false, false, false, false, false, false), budgetState(tracker));
        assertTrue(tracker.getActionLog().isEmpty());
        assertEquals("", tracker.getSummary());
        assertTrue(tracker.canUse(ActionType.STANDARD));
        assertTrue(tracker.canUse(ActionType.FULL_ROUND));
        assertTrue(tracker.canConvertStandardToMove());
        assertTrue(tracker.canFiveFootStep());
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertTrue(tracker.useAction(ActionType.MOVE));
        assertMainBudgetExhausted(tracker);
        assertTrue(tracker.useAction(ActionType.SWIFT));
        assertEquals(List.of("Move Action", "Move Action", "Swift Action"), tracker.getActionLog());
    }

    @Test
    void resetClearsFullRoundAndFiveFootStepAndAppliesPreviousImmediateUse() {
        ActionEconomyTracker tracker = new ActionEconomyTracker();
        assertTrue(tracker.useFiveFootStep());
        assertTrue(tracker.useAction(ActionType.FULL_ROUND));
        assertTrue(tracker.useAction(ActionType.SWIFT));

        tracker.reset(true);

        assertEquals(List.of(false, false, false, false, true, false), budgetState(tracker));
        assertTrue(tracker.getActionLog().isEmpty());
        assertEquals("", tracker.getSummary());
        assertTrue(tracker.canUse(ActionType.STANDARD));
        assertTrue(tracker.canUse(ActionType.MOVE));
        assertTrue(tracker.canUse(ActionType.FULL_ROUND));
        assertTrue(tracker.canFiveFootStep());
        assertRejectedWithoutMutation(tracker, ActionType.SWIFT);
        assertRejectedWithoutMutation(tracker, ActionType.IMMEDIATE);

        tracker.reset(false);

        assertFalse(tracker.isImmediateUsedLastTurn());
        assertTrue(tracker.useAction(ActionType.SWIFT));
    }

    private void assertMainBudgetExhausted(ActionEconomyTracker tracker) {
        for (ActionType action : List.of(ActionType.STANDARD, ActionType.MOVE, ActionType.FULL_ROUND)) {
            assertRejectedWithoutMutation(tracker, action);
        }
    }

    private void assertRejectedWithoutMutation(ActionEconomyTracker tracker, ActionType action) {
        List<Boolean> stateBefore = budgetState(tracker);
        List<String> logBefore = List.copyOf(tracker.getActionLog());
        String summaryBefore = tracker.getSummary();

        assertFalse(tracker.canUse(action));
        assertFalse(tracker.useAction(action));

        assertEquals(stateBefore, budgetState(tracker));
        assertEquals(logBefore, tracker.getActionLog());
        assertEquals(summaryBefore, tracker.getSummary());
    }

    private List<Boolean> budgetState(ActionEconomyTracker tracker) {
        return List.of(tracker.isStandardUsed(), tracker.isMoveUsed(), tracker.isFullRoundUsed(),
                tracker.isSwiftUsed(), tracker.isImmediateUsedLastTurn(), tracker.isFiveFootStepUsed());
    }
}
