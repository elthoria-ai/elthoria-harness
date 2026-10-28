package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * App-owned projection of an OWL RL inconsistency detected by the typed reasoning pass.
 * Surfaces in WeekResult so the GM can investigate structural contradictions in world state.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldInconsistency {

    /** Constraint rule that fired (e.g. owl.disjoint.Dead_FactionHead). */
    private String code;

    /** Entity id that violated the constraint. */
    private String subjectId;

    /** Human-readable label for the subject. */
    private String subjectName;

    /** Detail message from the reasoner. */
    private String detail;
}
