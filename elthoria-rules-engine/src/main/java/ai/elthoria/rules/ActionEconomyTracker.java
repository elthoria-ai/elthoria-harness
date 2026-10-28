package ai.elthoria.rules;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/**
 * Tracks action economy for a single combatant's turn in PF1e.
 * Standard + Move = Full-Round. One swift per turn. Unlimited free actions.
 */
@Data
public class ActionEconomyTracker {

    private boolean standardUsed = false;
    private boolean moveUsed = false;
    private boolean fullRoundUsed = false;
    private boolean swiftUsed = false;
    private boolean immediateUsedLastTurn = false; // If immediate was used off-turn, swift is consumed
    private boolean fiveFootStepUsed = false;
    private final List<String> actionLog = new ArrayList<>();

    /**
     * Check if an action type is available.
     */
    public boolean canUse(ActionType action) {
        switch (action) {
            case STANDARD:
                return !standardUsed && !fullRoundUsed;
            case MOVE:
                return !fullRoundUsed && (!moveUsed || (!standardUsed)); // Can take 2 moves if no standard
            case FULL_ROUND:
                return !standardUsed && !moveUsed && !fullRoundUsed;
            case SWIFT:
                return !swiftUsed && !immediateUsedLastTurn;
            case IMMEDIATE:
                return !swiftUsed && !immediateUsedLastTurn; // Immediate shares the same swift budget
            case FREE:
                return true;
            case NOT_AN_ACTION:
                return true;
            default:
                return false;
        }
    }

    /**
     * Use an action. Returns true if successful, false if not available.
     */
    public boolean useAction(ActionType action) {
        if (!canUse(action)) {
            return false;
        }
        switch (action) {
            case STANDARD:
                standardUsed = true;
                break;
            case MOVE:
                if (moveUsed) {
                    standardUsed = true; // A second move replaces the standard action.
                }
                moveUsed = true;
                break;
            case FULL_ROUND:
                fullRoundUsed = true;
                standardUsed = true;
                moveUsed = true;
                break;
            case SWIFT:
                swiftUsed = true;
                break;
            case IMMEDIATE:
                swiftUsed = true;
                break;
            case FREE:
            case NOT_AN_ACTION:
                break;
        }
        actionLog.add(action.getDisplayName());
        return true;
    }

    /**
     * Can the combatant take a 5-foot step?
     * Only if they haven't moved (no move action used, no full-round that includes movement).
     */
    public boolean canFiveFootStep() {
        return !fiveFootStepUsed && !moveUsed && !fullRoundUsed;
    }

    public boolean useFiveFootStep() {
        if (!canFiveFootStep()) return false;
        fiveFootStepUsed = true;
        actionLog.add("5-foot step");
        return true;
    }

    /**
     * Convert standard action to move action (you can take 2 move actions instead of standard+move).
     */
    public boolean canConvertStandardToMove() {
        return !standardUsed && !fullRoundUsed;
    }

    /**
     * Reset for a new turn.
     */
    public void reset(boolean usedImmediateLastTurn) {
        standardUsed = false;
        moveUsed = false;
        fullRoundUsed = false;
        swiftUsed = false;
        fiveFootStepUsed = false;
        immediateUsedLastTurn = usedImmediateLastTurn;
        actionLog.clear();
    }

    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        if (standardUsed) sb.append("STD ");
        if (moveUsed) sb.append("MOV ");
        if (fullRoundUsed) sb.append("FULL ");
        if (swiftUsed) sb.append("SWF ");
        if (fiveFootStepUsed) sb.append("5FT ");
        return sb.toString().trim();
    }
}
