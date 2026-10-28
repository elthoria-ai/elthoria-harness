package ai.elthoria.rules;

import ai.kompile.graph.reasoning.argument.ArgKind;
import ai.kompile.graph.reasoning.argument.DfQuadSemantics;
import ai.kompile.graph.reasoning.argument.Qbaf;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Explainable tactical chooser for combatants.
 *
 * Resolution services still enforce Pathfinder rules; this service decides which legal action
 * is best by letting expected impact, control, threat response, exposure, cost, and evidence
 * argue for/against each candidate under DF-QuAD semantics.
 */
@Service
public class CombatTacticalDecisionService {

    public Recommendation recommend(List<TacticalCandidate> candidates, TacticalContext context) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("at least one tactical candidate is required");
        }
        TacticalContext safeContext = context != null ? context : TacticalContext.neutral();
        return candidates.stream()
                .filter(Objects::nonNull)
                .map(candidate -> evaluate(candidate, safeContext))
                .max(Comparator.comparingDouble(Recommendation::score)
                        .thenComparing(result -> result.candidate().id(), Comparator.reverseOrder()))
                .orElseThrow(() -> new IllegalArgumentException("at least one non-null candidate is required"));
    }

    public Recommendation evaluate(TacticalCandidate candidate, TacticalContext context) {
        Objects.requireNonNull(candidate, "candidate");
        TacticalContext safeContext = context != null ? context : TacticalContext.neutral();
        String claim = "action";

        double confidence = clamp01(candidate.successProbability() * candidate.evidenceConfidence());
        double rawImpact = clamp01(candidate.expectedDamage() * 0.55
                + candidate.controlValue() * 0.30
                + candidate.allyProtection() * 0.15);
        double impact = clamp01(rawImpact * (0.25 + confidence * 0.75));
        double tacticalFit = clamp01(candidate.targetThreat() * safeContext.aggression()
                + candidate.allyProtection() * safeContext.protectiveness());
        double exposure = clamp01(candidate.exposureRisk()
                * (1.0 - safeContext.riskTolerance() * 0.65));
        double cost = clamp01(candidate.resourceCost()
                * (1.0 - safeContext.resourceAbundance() * 0.60));

        Qbaf qbaf = Qbaf.builder()
                .argument(claim, candidate.label(), 0.5, ArgKind.CLAIM)
                .argument("impact", "expected tactical impact", impact, ArgKind.PRO)
                .support("impact", claim)
                .argument("fit", "temperament and battlefield fit", tacticalFit, ArgKind.PRO)
                .support("fit", claim)
                .argument("exposure", "counterattack exposure", exposure, ArgKind.CON)
                .attack("exposure", claim)
                .argument("cost", "resource and opportunity cost", cost, ArgKind.CON)
                .attack("cost", claim)
                .build();

        DfQuadSemantics.Result result = DfQuadSemantics.evaluate(qbaf);
        return new Recommendation(candidate, result.claimStrength(qbaf), result.converged(),
                List.of(
                        "impact=" + rounded(impact),
                        "fit=" + rounded(tacticalFit),
                        "confidence=" + rounded(confidence),
                        "exposure=" + rounded(exposure),
                        "cost=" + rounded(cost)));
    }

    public record TacticalCandidate(
            String id,
            String label,
            double expectedDamage,
            double controlValue,
            double successProbability,
            double exposureRisk,
            double resourceCost,
            double targetThreat,
            double allyProtection,
            double evidenceConfidence
    ) {
        public TacticalCandidate {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("candidate id is required");
            label = label == null || label.isBlank() ? id : label;
        }
    }

    public record TacticalContext(
            double aggression,
            double protectiveness,
            double riskTolerance,
            double resourceAbundance
    ) {
        public static TacticalContext neutral() {
            return new TacticalContext(0.5, 0.5, 0.5, 0.5);
        }
    }

    public record Recommendation(
            TacticalCandidate candidate,
            double score,
            boolean converged,
            List<String> rationale
    ) {}

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String rounded(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value);
    }
}
