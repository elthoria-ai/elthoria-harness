package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One agent's belief in one rumor. The subjective-logic opinion is authoritative;
 * scalar belief/certainty are kept as derived projections for compatibility.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RumorBelief {

    public enum State {
        Ignorant, Spreader, BelieverSilent, Skeptic, Stifler
    }

    @Builder.Default
    private boolean heard = false;

    @Builder.Default
    private State state = State.Ignorant;

    @Builder.Default
    private SimOpinion opinion = SimOpinion.vacuous();

    /** Derived: opinion.expectation(). */
    @Builder.Default
    private double belief = 0.0;

    /** Derived: 1 - opinion.uncertainty. */
    @Builder.Default
    private double certainty = 0.0;

    @Builder.Default
    private double willingnessToSpread = 0.0;

    private Integer heardWeek;

    /** Last week any propagation path touched this belief; gates once-per-week accumulation. */
    private Integer lastUpdatedWeek;

    public void syncDerivedScalars() {
        if (opinion != null) {
            this.belief = opinion.expectation();
            this.certainty = 1.0 - opinion.getUncertainty();
        }
    }
}
