package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.npc.NPC;

/**
 * NPC suggestion with fit score for AI-assisted encounter design.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NPCSuggestion {

    /**
     * The suggested NPC
     */
    private NPC npc;

    /**
     * How well this NPC fits the requested environment/context (0-100)
     */
    private int fitScore;

    /**
     * Suggested role in the encounter
     */
    private String role;

    /**
     * Suggested quantity for this NPC type
     */
    @Builder.Default
    private int quantity = 1;

    /**
     * Optional reasoning for why this NPC was suggested
     */
    private String reasoning;

    /**
     * Source of the suggestion
     */
    @Builder.Default
    private String source = "database";

    /**
     * Constructor with NPC and fit score only
     */
    public NPCSuggestion(NPC npc, int fitScore) {
        this.npc = npc;
        this.fitScore = fitScore;
        this.quantity = 1;
        this.source = "database";
        this.role = determineRole(npc);
    }

    /**
     * Determine NPC role based on CR relative to typical party
     */
    private String determineRole(NPC npc) {
        if (npc == null) return "minion";

        int effectiveCR = npc.getEffectiveCR();
        if (effectiveCR >= 10 || npc.isUniqueMonster()) {
            return "boss";
        } else if (effectiveCR >= 5) {
            return "elite";
        } else {
            return "minion";
        }
    }
}
