package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jackson-friendly projection of a subjective-logic opinion (Jøsang):
 * belief + disbelief + uncertainty = 1, baseRate is the prior.
 * Mirrors ai.kompile.graph.reasoning.confidence.Opinion, which stays confined
 * to the reasoning services; this POJO is what lives in persisted sim state.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimOpinion {

    @Builder.Default
    private double belief = 0.0;

    @Builder.Default
    private double disbelief = 0.0;

    @Builder.Default
    private double uncertainty = 1.0;

    @Builder.Default
    private double baseRate = 0.5;

    public static SimOpinion vacuous() {
        return SimOpinion.builder().build();
    }

    public static SimOpinion of(double belief, double disbelief, double uncertainty, double baseRate) {
        return SimOpinion.builder()
                .belief(belief).disbelief(disbelief).uncertainty(uncertainty).baseRate(baseRate)
                .build();
    }

    /** Projected probability: belief + baseRate * uncertainty. */
    public double expectation() {
        return belief + baseRate * uncertainty;
    }
}
