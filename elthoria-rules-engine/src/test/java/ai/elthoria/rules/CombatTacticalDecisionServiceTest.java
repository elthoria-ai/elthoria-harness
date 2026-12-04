package ai.elthoria.rules;

import ai.kompile.graph.reasoning.argument.AdjudicatedVerdict;
import ai.kompile.graph.reasoning.argument.EvidenceItem;
import ai.kompile.graph.reasoning.argument.QbafWeightLearner;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatTacticalDecisionServiceTest {

    private final CombatTacticalDecisionService service = new CombatTacticalDecisionService();

    @Test
    void nestedQeQbafWeakensImpactWhenConfidenceIsLowAndMitigatesExposureWithRiskTolerance() {
        CombatTacticalDecisionService.TacticalCandidate riskyHighDamage =
                new CombatTacticalDecisionService.TacticalCandidate(
                        "power_cleave", "Power Cleave",
                        0.95, 0.2, 0.30, 0.85, 0.3, 0.8, 0.1, 0.40);
        CombatTacticalDecisionService.TacticalCandidate reliableStrike =
                new CombatTacticalDecisionService.TacticalCandidate(
                        "steady_strike", "Steady Strike",
                        0.70, 0.3, 0.90, 0.25, 0.1, 0.8, 0.2, 0.95);

        CombatTacticalDecisionService.Recommendation cautious = service.recommend(
                List.of(riskyHighDamage, reliableStrike),
                new CombatTacticalDecisionService.TacticalContext(0.6, 0.5, 0.1, 0.5));
        assertEquals("steady_strike", cautious.candidate().id());
        assertTrue(cautious.converged());
        assertTrue(cautious.rationale().contains("semantics=qe"));

        CombatTacticalDecisionService.Recommendation recklessEval = service.evaluate(
                riskyHighDamage,
                new CombatTacticalDecisionService.TacticalContext(0.9, 0.2, 0.95, 0.9));
        CombatTacticalDecisionService.Recommendation timidEval = service.evaluate(
                riskyHighDamage,
                new CombatTacticalDecisionService.TacticalContext(0.9, 0.2, 0.05, 0.1));
        assertTrue(recklessEval.score() > timidEval.score(),
                "Risk tolerance and resource abundance must mitigate exposure and cost via nested rebuttals");
    }

    @Test
    void qbafWeightLearnerTunesTacticalEvidenceKindsUnderQeSemantics() {
        List<QbafWeightLearner.LabeledClaim> training = List.of(
                QbafWeightLearner.LabeledClaim.of("strike_1", 0.5, List.of(
                        EvidenceItem.pro("high damage", 0.8, "impact", List.of("a1")),
                        EvidenceItem.con("exposure", 0.6, "exposure", List.of("a1"))),
                        AdjudicatedVerdict.Status.SUPPORTED),
                QbafWeightLearner.LabeledClaim.of("strike_2", 0.5, List.of(
                        EvidenceItem.pro("low damage", 0.2, "impact", List.of("a2")),
                        EvidenceItem.con("high exposure", 0.9, "exposure", List.of("a2"))),
                        AdjudicatedVerdict.Status.REFUTED)
        );
        QbafWeightLearner.LearnResult learned = service.learnWeights(training);
        Map<String, Double> weights = learned.effectiveWeights();
        assertTrue(weights.containsKey("impact"));
        assertTrue(weights.containsKey("exposure"));
        assertTrue(learned.trainLossCurveLast() <= learned.trainLossCurveFirst() + 1e-6);

        CombatTacticalDecisionService.TacticalCandidate candidate =
                new CombatTacticalDecisionService.TacticalCandidate(
                        "t1", "Shield Bash", 0.65, 0.60, 0.80, 0.35, 0.20, 0.70, 0.50, 0.90);
        CombatTacticalDecisionService.Recommendation weighted =
                service.evaluate(candidate, CombatTacticalDecisionService.TacticalContext.neutral(), weights);
        assertTrue(weighted.score() > 0.0 && weighted.score() < 1.0);
    }
}
