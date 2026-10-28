package ai.elthoria.worldsim.engine.lore;

import ai.kompile.graph.reasoning.simulation.GroundTruthManifest;
import ai.kompile.graph.reasoning.simulation.PatternRecoveryScorer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic projection of lorebook text into world-generation constraints.
 * This is richer than the graph-reasoning GroundTruthManifest because creation-time
 * repair needs required entity diagnostics, not only expected graph edges.
 */
public record LoreConstraintManifest(
        List<RequiredEntity> requiredEntities,
        List<RequiredRelation> requiredRelations) {

    public LoreConstraintManifest {
        requiredEntities = List.copyOf(requiredEntities == null ? List.of() : requiredEntities);
        requiredRelations = List.copyOf(requiredRelations == null ? List.of() : requiredRelations);
    }

    public static LoreConstraintManifest empty() {
        return new LoreConstraintManifest(List.of(), List.of());
    }

    public GroundTruthManifest toGroundTruthManifest() {
        List<GroundTruthManifest.ExpectedEdge> edges = new ArrayList<>();
        for (RequiredRelation relation : requiredRelations) {
            edges.add(new GroundTruthManifest.ExpectedEdge(
                    relation.subjectKey(),
                    relation.relationType(),
                    relation.objectKey(),
                    relation.sourceKey()));
        }
        return new GroundTruthManifest(
                edges,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                Set.of());
    }

    Map<String, RequiredEntity> byKey() {
        Map<String, RequiredEntity> byKey = new LinkedHashMap<>();
        for (RequiredEntity entity : requiredEntities) {
            byKey.put(entity.key(), entity);
        }
        return byKey;
    }

    public record RequiredEntity(
            String key,
            String displayName,
            String ontologyType,
            String sourceKey,
            double confidence) {
    }

    public record RequiredRelation(
            String relationType,
            String subjectKey,
            String objectKey,
            String sourceKey,
            double confidence) {

        public String key() {
            return subjectKey + "|" + relationType + "|" + objectKey;
        }
    }

    public record ValidationReport(List<ValidationIssue> issues, RecoveryScore recoveryScore) {

        public ValidationReport(List<ValidationIssue> issues) {
            this(issues, RecoveryScore.empty());
        }

        public ValidationReport {
            issues = List.copyOf(issues == null ? List.of() : issues);
            recoveryScore = recoveryScore == null ? RecoveryScore.empty() : recoveryScore;
        }

        public boolean consistent() {
            return issues.isEmpty();
        }

        public List<ValidationIssue> missingEntities() {
            return issues.stream()
                    .filter(issue -> issue.type() == ValidationIssueType.MISSING_ENTITY)
                    .toList();
        }

        public List<ValidationIssue> missingRelations() {
            return issues.stream()
                    .filter(issue -> issue.type() == ValidationIssueType.MISSING_RELATION)
                    .toList();
        }
    }

    public record RecoveryScore(
            double macroF1,
            double inferredPrecision,
            double inferredRecall,
            double inferredF1,
            int expectedRelationCount,
            int recoveredRelationCount,
            int truePositiveRelationCount,
            int hallucinatedRelationCount,
            int forbiddenViolationCount) {

        public static RecoveryScore empty() {
            return new RecoveryScore(0.0, 0.0, 0.0, 0.0, 0, 0, 0, 0, 0);
        }

        public static RecoveryScore from(PatternRecoveryScorer.ScoreReport report) {
            if (report == null) {
                return empty();
            }
            PatternRecoveryScorer.FamilyScore inferred = report.families().stream()
                    .filter(family -> PatternRecoveryScorer.FAMILY_INFERRED_EDGES.equals(family.family()))
                    .findFirst().orElse(null);
            return new RecoveryScore(
                    report.macroF1(),
                    inferred == null ? 0.0 : inferred.precision(),
                    inferred == null ? 0.0 : inferred.recall(),
                    inferred == null ? 0.0 : inferred.f1(),
                    inferred == null ? 0 : inferred.truthCount(),
                    inferred == null ? 0 : inferred.recoveredCount(),
                    inferred == null ? 0 : inferred.truePositives(),
                    report.hallucinatedEdges().size(),
                    report.forbiddenViolations());
        }
    }

    public enum ValidationIssueType {
        MISSING_ENTITY,
        MISSING_RELATION,
        UNVERIFIED_RELATION
    }

    public record ValidationIssue(
            ValidationIssueType type,
            String key,
            String sourceKey,
            String message,
            double confidence) {
    }
}
