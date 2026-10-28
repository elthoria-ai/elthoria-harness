package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pathfinder 1e grapple state machine.
 *
 * States: FREE -> GRAPPLED -> PINNED -> TIED_UP
 *
 * Transitions:
 * - FREE -> GRAPPLED: Successful grapple CMB check
 * - GRAPPLED -> FREE: Successful escape (CMB or Escape Artist vs CMD)
 * - GRAPPLED -> PINNED: Successful maintain + pin action
 * - PINNED -> FREE: Successful escape
 * - PINNED -> TIED_UP: Successful maintain + tie up action
 * - TIED_UP -> FREE: DC 20 Escape Artist or DC 26 Strength check to break bonds
 *
 * Gated behind the grappleStateMachine toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GrappleStateMachine {

    private final CombatManeuverService combatManeuverService;
    private final RuleToggleProvider ruleToggleProvider;

    public enum GrappleState {
        FREE("Free", "Not grappled",
                Collections.emptyList()),
        GRAPPLED("Grappled", "-4 DEX, -2 attack rolls, can only cast spells without somatic components, cannot move away",
                Arrays.asList("escape", "maintain_damage", "maintain_pin", "maintain_move")),
        PINNED("Pinned", "Flat-footed, -4 AC, immobilized, can only attempt to escape or take verbal-only actions",
                Arrays.asList("escape", "maintain_tieup")),
        TIED_UP("Tied Up", "Helpless. Cannot take physical actions. DC 20 Escape Artist or DC 26 STR check to escape.",
                Arrays.asList("escape_bonds"));

        private final String name;
        private final String effects;
        private final List<String> availableActions;

        GrappleState(String name, String effects, List<String> actions) {
            this.name = name;
            this.effects = effects;
            this.availableActions = actions;
        }

        public String getDisplayName() { return name; }
        public String getEffects() { return effects; }
        public List<String> getAvailableActions() { return availableActions; }
    }

    /**
     * Attempt to initiate a grapple from FREE state.
     */
    public GrappleTransitionResult attemptGrapple(int attackerCMB, int defenderCMD) {
        CombatManeuverService.ManeuverResult result =
                combatManeuverService.resolveManeuver(CombatManeuverService.ManeuverType.GRAPPLE, attackerCMB, defenderCMD);

        if (result.isSuccess()) {
            return GrappleTransitionResult.builder()
                    .success(true)
                    .previousState(GrappleState.FREE)
                    .newState(GrappleState.GRAPPLED)
                    .d20Roll(result.getD20Roll())
                    .totalRoll(result.getTotalCMBRoll())
                    .targetValue(defenderCMD)
                    .message(String.format("Grapple initiated! (d20=%d + CMB %d = %d vs CMD %d). Both combatants are grappled.",
                            result.getD20Roll(), attackerCMB, result.getTotalCMBRoll(), defenderCMD))
                    .attackerCondition("GRAPPLED")
                    .defenderCondition("GRAPPLED")
                    .build();
        } else {
            return GrappleTransitionResult.builder()
                    .success(false)
                    .previousState(GrappleState.FREE)
                    .newState(GrappleState.FREE)
                    .d20Roll(result.getD20Roll())
                    .totalRoll(result.getTotalCMBRoll())
                    .targetValue(defenderCMD)
                    .message(String.format("Grapple failed (d20=%d + CMB %d = %d vs CMD %d).",
                            result.getD20Roll(), attackerCMB, result.getTotalCMBRoll(), defenderCMD))
                    .build();
        }
    }

    /**
     * Attempt to maintain a grapple and perform an action (damage, pin, move, tie up).
     */
    public GrappleTransitionResult maintainGrapple(GrappleState currentState, String action,
                                                    int attackerCMB, int defenderCMD) {
        CombatManeuverService.ManeuverResult result =
                combatManeuverService.resolveGrappleMaintain(attackerCMB, defenderCMD, action);

        if (!result.isSuccess()) {
            // Failed to maintain: grapple ends
            return GrappleTransitionResult.builder()
                    .success(false)
                    .previousState(currentState)
                    .newState(GrappleState.FREE)
                    .d20Roll(result.getD20Roll())
                    .totalRoll(result.getTotalCMBRoll())
                    .targetValue(defenderCMD)
                    .message(String.format("Failed to maintain grapple (d20=%d + CMB %d = %d vs CMD %d). Grapple ends.",
                            result.getD20Roll(), attackerCMB, result.getTotalCMBRoll(), defenderCMD))
                    .attackerCondition(null) // Both freed
                    .defenderCondition(null)
                    .build();
        }

        GrappleState newState = currentState;
        String defenderCondition = currentState.name();

        switch (action != null ? action.toLowerCase() : "damage") {
            case "pin":
                if (currentState == GrappleState.GRAPPLED) {
                    newState = GrappleState.PINNED;
                    defenderCondition = "PINNED";
                }
                break;
            case "tieup":
                if (currentState == GrappleState.PINNED) {
                    newState = GrappleState.TIED_UP;
                    defenderCondition = "HELPLESS";
                }
                break;
            case "move":
            case "damage":
            default:
                // State stays the same
                break;
        }

        return GrappleTransitionResult.builder()
                .success(true)
                .previousState(currentState)
                .newState(newState)
                .d20Roll(result.getD20Roll())
                .totalRoll(result.getTotalCMBRoll())
                .targetValue(defenderCMD)
                .message(String.format("Maintained grapple (d20=%d + CMB %d = %d vs CMD %d). %s",
                        result.getD20Roll(), attackerCMB, result.getTotalCMBRoll(), defenderCMD,
                        result.getEffectDescription()))
                .attackerCondition("GRAPPLED")
                .defenderCondition(defenderCondition)
                .build();
    }

    /**
     * Attempt to escape from grapple using CMB or Escape Artist.
     */
    public GrappleTransitionResult attemptEscape(GrappleState currentState,
                                                  int escapeCMBOrSkill, int grapplerCMD,
                                                  boolean usingEscapeArtist) {
        CombatManeuverService.ManeuverResult result =
                combatManeuverService.resolveManeuver(CombatManeuverService.ManeuverType.GRAPPLE,
                        escapeCMBOrSkill, grapplerCMD);

        if (result.isSuccess()) {
            return GrappleTransitionResult.builder()
                    .success(true)
                    .previousState(currentState)
                    .newState(GrappleState.FREE)
                    .d20Roll(result.getD20Roll())
                    .totalRoll(result.getTotalCMBRoll())
                    .targetValue(grapplerCMD)
                    .message(String.format("Escaped grapple using %s! (d20=%d + %d = %d vs CMD %d)",
                            usingEscapeArtist ? "Escape Artist" : "CMB",
                            result.getD20Roll(), escapeCMBOrSkill, result.getTotalCMBRoll(), grapplerCMD))
                    .attackerCondition(null) // If defender escapes, both freed (for simple grapples)
                    .defenderCondition(null)
                    .build();
        } else {
            return GrappleTransitionResult.builder()
                    .success(false)
                    .previousState(currentState)
                    .newState(currentState)
                    .d20Roll(result.getD20Roll())
                    .totalRoll(result.getTotalCMBRoll())
                    .targetValue(grapplerCMD)
                    .message(String.format("Failed to escape using %s (d20=%d + %d = %d vs CMD %d). Still %s.",
                            usingEscapeArtist ? "Escape Artist" : "CMB",
                            result.getD20Roll(), escapeCMBOrSkill, result.getTotalCMBRoll(), grapplerCMD,
                            currentState.getDisplayName().toLowerCase()))
                    .build();
        }
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isGrappleStateMachineEnabled(gameId);
    }

    @Data
    @Builder
    public static class GrappleTransitionResult {
        private boolean success;
        private GrappleState previousState;
        private GrappleState newState;
        private int d20Roll;
        private int totalRoll;
        private int targetValue;
        private String message;
        private String attackerCondition; // condition to apply, or null to clear
        private String defenderCondition;
    }
}
