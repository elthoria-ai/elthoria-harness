package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** GM adjudication request for a lore-vs-world constraint gap. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreConstraintResolutionRequest {

    public enum Action {
        /** Lore is correct: repair the simulation state to satisfy the constraint. */
        RETCON_SIM,
        /** The current simulation is correct: suppress this compiled lore constraint and annotate lore. */
        FLAG_LORE,
        /** Hide the current diagnostic without changing sim or lore; useful for unsupported aspirational claims. */
        DISMISS
    }

    /** Validation issue key, e.g. house.house_veyra or house.x|serves|faction.y. */
    private String constraintKey;

    /** Optional full atom key, e.g. LoreConstraintMISSING_ENTITY(house.house_veyra). */
    private String atomKey;

    @Builder.Default
    private Action action = Action.RETCON_SIM;

    /** Optional human note stored with lore flags or returned in the resolution audit. */
    private String note;

    /** Optional explicit lore entry to annotate when action=FLAG_LORE. */
    private Long loreEntryId;

    /** If true, FLAG_LORE also disables the lore entry after annotating it. */
    @Builder.Default
    private boolean disableLoreEntry = false;
}
