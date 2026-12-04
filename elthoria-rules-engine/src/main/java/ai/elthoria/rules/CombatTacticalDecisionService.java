package ai.elthoria.rules;

import ai.kompile.graph.reasoning.argument.ArgKind;
import ai.kompile.graph.reasoning.argument.Qbaf;
import ai.kompile.graph.reasoning.argument.QbafWeightLearner;
import ai.kompile.graph.reasoning.argument.QeSemantics;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Explainable tactical chooser for combatants.
 *
 * Resolution services still enforce Pathfinder rules; this service decides which legal action
 * is best by letting expected impact, battlefield fit, exposure, cost, and nested premise
 * rebuttals (low hit confidence, weak evidence, risk tolerance, resource abundance) argue
 * for/against each candidate under smooth Quadratic-Energy (QE) gradual argumentation semantics.
 */
@Service
public class CombatTacticalDecisionService {

    public Recommendation recommend(List<TacticalCandidate> candidates, TacticalContext context) {
        return recommend(candidates, context, Map.of());
    }

    public Recommendation recommend(List<TacticalCandidate> candidates, TacticalContext context,
                                    Map<String, Double> learnedKindWeights) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("at least one tactical candidate is required");
        }
        TacticalContext safeContext = context != null ? context : TacticalContext.neutral();
        Map<String, Double> weights = learnedKindWeights != null ? learnedKindWeights : Map.of();
        return candidates.stream()
                .filter(Objects::nonNull)
                .map(candidate -> evaluate(candidate, safeContext, weights))
                .max(Comparator.comparingDouble(Recommendation::score)
                        .thenComparing(result -> result.candidate().id(), Comparator.reverseOrder()))
                .orElseThrow(() -> new IllegalArgumentException("at least one non-null candidate is required"));
    }

    public Recommendation evaluate(TacticalCandidate candidate, TacticalContext context) {
        return evaluate(candidate, context, Map.of());
    }

    public Recommendation evaluate(TacticalCandidate candidate, TacticalContext context,
                                   Map<String, Double> learnedKindWeights) {
        Objects.requireNonNull(candidate, "candidate");
        TacticalContext safeContext = context != null ? context : TacticalContext.neutral();
        Map<String, Double> weights = learnedKindWeights != null ? learnedKindWeights : Map.of();
        String claim = "action";

        double confidence = clamp01(candidate.successProbability() * candidate.evidenceConfidence());
        double rawImpact = clamp01(candidate.expectedDamage() * 0.55
                + candidate.controlValue() * 0.30
                + candidate.allyProtection() * 0.15);
        double weightedImpact = clamp01(rawImpact * weightFor(weights, "impact"));
        double lowConfidenceRebuttal = clamp01((1.0 - confidence) * weightFor(weights, "confidence"));
        double tacticalFit = clamp01((candidate.targetThreat() * safeContext.aggression()
                + candidate.allyProtection() * safeContext.protectiveness()) * weightFor(weights, "fit"));
        double weakEvidenceRebuttal = clamp01((1.0 - candidate.evidenceConfidence()) * 0.5);
        double exposure = clamp01(candidate.exposureRisk() * weightFor(weights, "exposure"));
        double riskMitigation = clamp01(safeContext.riskTolerance() * 0.65);
        double cost = clamp01(candidate.resourceCost() * weightFor(weights, "cost"));
        double resourceMitigation = clamp01(safeContext.resourceAbundance() * 0.60);

        // Nested QBAF: premise rebuttals attack/mitigate specific PRO/CON arguments instead of
        // collapsing everything into flat scalars.
        Qbaf qbaf = Qbaf.builder()
                .argument(claim, candidate.label(), 0.5, ArgKind.CLAIM)
                .argument("impact", "expected tactical impact", weightedImpact, ArgKind.PRO)
                .support("impact", claim)
                .argument("lowConfidence", "hit and evidence uncertainty", lowConfidenceRebuttal, ArgKind.CON)
                .attack("lowConfidence", "impact")
                .argument("fit", "temperament and battlefield fit", tacticalFit, ArgKind.PRO)
                .support("fit", claim)
                .argument("weakEvidence", "incomplete tactical intel", weakEvidenceRebuttal, ArgKind.CON)
                .attack("weakEvidence", "fit")
                .argument("exposure", "counterattack exposure", exposure, ArgKind.CON)
                .attack("exposure", claim)
                .argument("riskMitigation", "combatant risk tolerance", riskMitigation, ArgKind.PRO)
                .attack("riskMitigation", "exposure")
                .argument("cost", "resource and opportunity cost", cost, ArgKind.CON)
                .attack("cost", claim)
                .argument("resourceMitigation", "available resource reserves", resourceMitigation, ArgKind.PRO)
                .attack("resourceMitigation", "cost")
                .build();

        QeSemantics.Result result = QeSemantics.evaluate(qbaf);
        return new Recommendation(candidate, result.claimStrength(qbaf), result.converged(),
                List.of(
                        "semantics=qe",
                        "impact=" + rounded(result.strengths().getOrDefault("impact", weightedImpact)),
                        "fit=" + rounded(result.strengths().getOrDefault("fit", tacticalFit)),
                        "confidence=" + rounded(confidence),
                        "exposure=" + rounded(result.strengths().getOrDefault("exposure", exposure)),
                        "cost=" + rounded(result.strengths().getOrDefault("cost", cost))));
    }

    /** Learn per-evidence-kind tactical QBAF weights from labeled GM/combat outcomes. */
    public QbafWeightLearner.LearnResult learnWeights(List<QbafWeightLearner.LabeledClaim> labeledOutcomes) {
        QbafWeightLearner learner = new QbafWeightLearner(
                QbafWeightLearner.LearnerConfig.defaults(),
                QbafWeightLearner.SemanticsStrategy.QE);
        return learner.learn(labeledOutcomes);
    }

    private static double weightFor(Map<String, Double> weights, String kind) {
        double raw = weights.getOrDefault(kind, 1.0);
        return Double.isFinite(raw) ? Math.max(QbafWeightLearner.W_MIN, Math.min(QbafWeightLearner.W_MAX, raw)) : 1.0;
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
