package ai.elthoria.rules;

import ai.elthoria.services.DiceRollerService;
import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Pathfinder 1e combat maneuver resolution.
 * Resolves d20 + CMB vs CMD with automatic effect descriptions.
 *
 * Gated behind the combatManeuvers toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CombatManeuverService {

    private final DiceRollerService diceRollerService;
    private final RuleToggleProvider ruleToggleProvider;

    public enum ManeuverType {
        BULL_RUSH("Bull Rush", "Push target back 5 ft + 5 ft per 5 over CMD"),
        DIRTY_TRICK("Dirty Trick", "Apply condition (blinded, dazzled, deafened, entangled, shaken, sickened) for 1 round + 1 per 5 over CMD"),
        DISARM("Disarm", "Target drops one held item"),
        DRAG("Drag", "Pull target 5 ft toward you + 5 ft per 5 over CMD"),
        GRAPPLE("Grapple", "Target gains grappled condition; you also gain grappled"),
        OVERRUN("Overrun", "Move through target's space; target falls prone if you succeed"),
        REPOSITION("Reposition", "Move target 5 ft + 5 ft per 5 over CMD to any adjacent square"),
        STEAL("Steal", "Take item from target"),
        SUNDER("Sunder", "Damage target's equipment"),
        TRIP("Trip", "Target falls prone"),
        FEINT("Feint", "Target denied DEX bonus to AC against your next attack");

        private final String displayName;
        private final String successEffect;

        ManeuverType(String displayName, String successEffect) {
            this.displayName = displayName;
            this.successEffect = successEffect;
        }

        public String getDisplayName() { return displayName; }
        public String getSuccessEffect() { return successEffect; }
    }

    /**
     * Resolve a combat maneuver: d20 + CMB vs target CMD.
     */
    public ManeuverResult resolveManeuver(ManeuverType type, int cmb, int targetCMD) {
        int d20 = diceRollerService.rollDie(20);
        int totalCMB = d20 + cmb;
        boolean naturalTwenty = (d20 == 20);
        boolean naturalOne = (d20 == 1);

        // Natural 20 auto-success, natural 1 auto-fail for combat maneuvers
        boolean success = naturalOne ? false : (naturalTwenty || totalCMB >= targetCMD);
        int marginOfSuccess = totalCMB - targetCMD;

        String effect = "";
        String appliedCondition = null;

        if (success) {
            effect = type.getSuccessEffect();

            switch (type) {
                case BULL_RUSH:
                case DRAG:
                case REPOSITION:
                    int extraDistance = Math.max(0, (marginOfSuccess - 0) / 5) * 5;
                    effect = String.format("Move target %d ft", 5 + extraDistance);
                    break;
                case DIRTY_TRICK:
                    int extraRounds = Math.max(0, (marginOfSuccess) / 5);
                    effect = String.format("Apply condition for %d round(s)", 1 + extraRounds);
                    break;
                case TRIP:
                    appliedCondition = "PRONE";
                    break;
                case GRAPPLE:
                    appliedCondition = "GRAPPLED";
                    break;
                case OVERRUN:
                    if (marginOfSuccess >= 0) {
                        appliedCondition = "PRONE";
                        effect = "Target falls prone, you may continue movement";
                    }
                    break;
                case DISARM:
                    effect = "Target drops held item";
                    if (marginOfSuccess >= 10) {
                        effect = "Target drops held item at your feet (you may pick up as free action)";
                    }
                    break;
                default:
                    break;
            }
        }

        return ManeuverResult.builder()
                .maneuverType(type)
                .d20Roll(d20)
                .cmb(cmb)
                .totalCMBRoll(totalCMB)
                .targetCMD(targetCMD)
                .success(success)
                .naturalTwenty(naturalTwenty)
                .naturalOne(naturalOne)
                .marginOfSuccess(marginOfSuccess)
                .effectDescription(effect)
                .appliedCondition(appliedCondition)
                .build();
    }

    /**
     * Resolve a grapple maintenance check.
     * Already grappling: d20 + CMB vs target CMD to maintain.
     * On success: can deal damage, pin, move, or tie up.
     */
    public ManeuverResult resolveGrappleMaintain(int cmb, int targetCMD, String maintainAction) {
        ManeuverResult result = resolveManeuver(ManeuverType.GRAPPLE, cmb, targetCMD);
        if (result.isSuccess()) {
            switch (maintainAction != null ? maintainAction.toLowerCase() : "damage") {
                case "damage":
                    result.setEffectDescription("Deal unarmed/light weapon damage to grappled target");
                    break;
                case "pin":
                    result.setEffectDescription("Target is now pinned (held immobile)");
                    result.setAppliedCondition("PINNED");
                    break;
                case "move":
                    result.setEffectDescription("Move yourself and target up to half your speed");
                    break;
                case "tieup":
                    result.setEffectDescription("Target is tied up (helpless)");
                    result.setAppliedCondition("HELPLESS");
                    break;
                default:
                    break;
            }
        }
        return result;
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isCombatManeuversEnabled(gameId);
    }

    @Data
    @Builder
    public static class ManeuverResult {
        private ManeuverType maneuverType;
        private int d20Roll;
        private int cmb;
        private int totalCMBRoll;
        private int targetCMD;
        private boolean success;
        private boolean naturalTwenty;
        private boolean naturalOne;
        private int marginOfSuccess;
        private String effectDescription;
        private String appliedCondition;
    }
}
