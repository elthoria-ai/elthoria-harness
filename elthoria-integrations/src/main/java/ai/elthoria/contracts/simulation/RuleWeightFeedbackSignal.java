package ai.elthoria.contracts.simulation;

/**
 * Provider-neutral plausibility feedback for one family of simulation rules.
 */
public record RuleWeightFeedbackSignal(
        String kind,
        boolean plausible
) {
    public RuleWeightFeedbackSignal {
        kind = kind == null ? "rumor" : kind;
    }
}
