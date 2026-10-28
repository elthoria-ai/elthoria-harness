package ai.elthoria.models.dto;

import lombok.*;

/**
 * DTO representing a planned stealth move for an AI-controlled NPC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StealthMoveDTO {

    /**
     * Type of action: MOVE, HIDE, ATTACK, OBSERVE, DISTRACT, RETREAT, PREPARE_AMBUSH
     */
    private String actionType;

    /**
     * Target position for move actions (grid coordinates)
     */
    private PositionDTO targetPosition;

    /**
     * Target entity ID for attack/observe actions
     */
    private String targetId;

    /**
     * AI's reasoning for this action
     */
    private String reasoning;

    /**
     * Estimated stealth DC for this action
     */
    private int stealthDC;

    /**
     * Round number this action is planned for
     */
    private int roundNumber;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PositionDTO {
        private int x;
        private int y;
    }
}
