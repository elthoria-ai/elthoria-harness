package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * One open-schema state dimension, used for both character profiles and the global
 * world state (EvolvingWorld, arXiv:2607.17250 §3.1).
 *
 * <p>The schema is deliberately not fixed: dimension keys are created by whatever seeded the
 * agent or location, so a spymaster can carry {@code cover_identity} while a farmer carries
 * {@code harvest_debt}. What the framework does fix is <em>changeability</em>: dimensions evolve
 * on different timescales, so mood may flip in a single scene while personality needs evidence
 * accumulated across many. {@link #evidenceThreshold()} is the hidden-tracker weight a dimension
 * must accumulate before {@code character_update} is allowed to commit a rewrite.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OpenSchemaDimension {

    /** How much accumulated evidence a dimension needs before the profile may be rewritten. */
    public enum Changeability {
        /** Mood, immediate intent — one scene is enough. */
        Fast,
        /** Attitudes, working relationships — a couple of reinforcing scenes. */
        Moderate,
        /** Personality, loyalty, worldview — needs a sustained pattern. */
        Slow,
        /** Name, bloodline, species — never rewritten by simulation. */
        Anchor
    }

    private String key;

    /** Current prose value of the dimension. */
    private String value;

    @Builder.Default
    private Changeability changeability = Changeability.Moderate;

    /** Confidence in the current value, [0,1]. Rises with corroboration, falls under contradiction. */
    @Builder.Default
    private double confidence = 0.5;

    @Builder.Default
    private int lastChangedWeek = -1;

    /** Number of times this dimension has been rewritten; drives evolution-smoothness scoring. */
    @Builder.Default
    private int revisions = 0;

    /** Scene/incident/pressure ids that justified the current value. */
    @Builder.Default
    private List<String> provenance = new ArrayList<>();

    /** Evidence weight the hidden tracker must reach before this dimension may be rewritten. */
    public double evidenceThreshold() {
        return thresholdFor(changeability);
    }

    public static double thresholdFor(Changeability changeability) {
        if (changeability == null) {
            return 1.6;
        }
        return switch (changeability) {
            case Fast -> 0.6;
            case Moderate -> 1.6;
            case Slow -> 3.2;
            case Anchor -> Double.POSITIVE_INFINITY;
        };
    }

    /** Anchors are structural facts; simulation never rewrites them. */
    public boolean isEvolvable() {
        return changeability != Changeability.Anchor;
    }
}
