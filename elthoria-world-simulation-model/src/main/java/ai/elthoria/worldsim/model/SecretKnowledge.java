package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * One agent's knowledge of one secret. The subjective-logic opinion is authoritative;
 * awareness/certainty/suspicion scalars are derived projections kept for compatibility.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SecretKnowledge {

    @Builder.Default
    private SimOpinion opinion = SimOpinion.vacuous();

    /** Derived: opinion.expectation(). */
    @Builder.Default
    private double awareness = 0.0;

    /** Derived: 1 - opinion.uncertainty. */
    @Builder.Default
    private double certainty = 0.0;

    @Builder.Default
    private double suspicion = 0.0;

    /** Graph hops from a holder when the knowledge arrived. */
    @Builder.Default
    private int sourceDistance = 0;

    /** Node-id path along which knowledge propagated. */
    @Builder.Default
    private List<String> path = new ArrayList<>();

    @Builder.Default
    private int lastUpdatedWeek = 0;

    public void syncDerivedScalars() {
        if (opinion != null) {
            this.awareness = opinion.expectation();
            this.certainty = 1.0 - opinion.getUncertainty();
        }
    }
}
