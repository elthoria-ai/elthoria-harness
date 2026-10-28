package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.learning.FileWeightStore;
import ai.kompile.graph.reasoning.learning.StructuredPerceptronLearner;
import ai.kompile.graph.reasoning.psl.PslAtom;
import ai.kompile.graph.reasoning.psl.PslProgram;
import ai.kompile.graph.reasoning.psl.PslRule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ai.elthoria.worldsim.engine.SimMath.clamp;

/**
 * GM-in-the-loop weight learning: plausible/implausible feedback on weekly insights nudges
 * the PSL propagation rule weights (perceptron-style update on the affected rule family),
 * versioned through the kompile FileWeightStore so every campaign's tone is learned,
 * inspectable, and revertible.
 */
@Slf4j
@Component
public class RuleWeightLearningService {

    static final List<String> RULE_KEYS = List.of(
            "trustSpreadWeight", "fearSpreadWeight", "secretLeakWeight",
            "rumorSpreadWeight", "suspicionFromSecretWeight", "skepticPriorWeight");

    private static final List<String> PSL_RULE_KEYS = List.of(
            "trustSpreadWeight", "rumorSpreadWeight", "fearSpreadWeight",
            "secretLeakWeight", "suspicionFromSecretWeight",
            "skepticPriorWeight", "skepticPriorWeight");

    private static final double EPSILON = 1.0e-9;

    private FileWeightStore store;

    public RuleWeightLearningService() {
    }

    RuleWeightLearningService(FileWeightStore store) {
        this.store = store;
    }

    private synchronized FileWeightStore store() {
        if (store == null) {
            Path dir = Paths.get("data", "worldsim-weights");
            store = new FileWeightStore(dir);
        }
        return store;
    }

    private String programId(Long simulationId) {
        return "worldsim-" + simulationId;
    }

    /**
     * Apply GM feedback: each label names an insight kind (rumor|secret|trust|fear|suspicion)
     * and whether it felt plausible. Weights move by a small learning-rate step, are clamped
     * to the catalog range, saved as a new version, and written back into live settings.
     */
    public int applyFeedback(Long simulationId, WorldSimState state,
                             List<Map<String, Object>> labels) {
        if (!state.getGameSettings().getGraphReasoning().isWeightLearningEnabled()
                || labels == null || labels.isEmpty()) {
            return -1;
        }
        GameSettings.GraphReasoning graph = state.getGameSettings().getGraphReasoning();
        Map<String, Double> weights = currentWeights(graph);
        int epochs = Math.max(1, graph.getWeightLearnEpochs());
        double step = 0.12 * epochs / 5.0;
        List<FeedbackSignal> signals = labels.stream()
                .map(this::feedbackSignal)
                .toList();
        Map<String, Double> requestedDeltas = requestedDeltas(signals, step);
        Map<String, Double> learnedWeights = learnWeights(weights, signals, epochs, step);
        for (Map.Entry<String, Double> entry : requestedDeltas.entrySet()) {
            String key = entry.getKey();
            double requestedDelta = entry.getValue();
            double learnedDelta = learnedWeights.getOrDefault(key, weights.getOrDefault(key, 0.0))
                    - weights.getOrDefault(key, 0.0);
            weights.merge(key, safeLearnedDelta(learnedDelta, requestedDelta), Double::sum);
        }
        weights.replaceAll((key, value) -> clamp(value, 0.0, 6.0));
        applyWeights(graph, weights);
        int version = store().save(programId(simulationId), weights);
        log.info("World-sim weight learning: saved version {} for sim {}", version, simulationId);
        return version;
    }

    /** Load the latest learned weights into the live settings, if any exist. */
    public void loadLatest(Long simulationId, WorldSimState state) {
        Optional<Map<String, Double>> latest = store().latest(programId(simulationId));
        latest.ifPresent(weights -> applyWeights(
                state.getGameSettings().getGraphReasoning(), weights));
    }

    public Map<String, Object> describeVersions(Long simulationId) {
        Map<String, Object> result = new LinkedHashMap<>();
        String id = programId(simulationId);
        result.put("programId", id);
        result.put("versions", store().versions(id));
        result.put("latestVersion", store().latestVersion(id));
        result.put("latestWeights", store().latest(id).orElse(Map.of()));
        return result;
    }

    public Map<String, Double> revertTo(Long simulationId, int version, WorldSimState state) {
        Map<String, Double> weights = store().get(programId(simulationId), version)
                .orElseThrow(() -> new IllegalArgumentException("Unknown weight version " + version));
        applyWeights(state.getGameSettings().getGraphReasoning(), weights);
        store().save(programId(simulationId), weights);
        return weights;
    }

    public void reset(Long simulationId, WorldSimState state) {
        GameSettings.GraphReasoning defaults = new GameSettings().getGraphReasoning();
        Map<String, Double> weights = currentWeights(defaults);
        applyWeights(state.getGameSettings().getGraphReasoning(), weights);
        store().save(programId(simulationId), weights);
    }

    // ------------------------------------------------------------------

    private FeedbackSignal feedbackSignal(Map<String, Object> label) {
        String kind = String.valueOf(label.getOrDefault("kind", "rumor"));
        boolean plausible = Boolean.parseBoolean(String.valueOf(
                label.getOrDefault("plausible", "true")));
        String key = switch (kind) {
            case "secret" -> "secretLeakWeight";
            case "trust" -> "trustSpreadWeight";
            case "fear" -> "fearSpreadWeight";
            case "suspicion" -> "suspicionFromSecretWeight";
            default -> "rumorSpreadWeight";
        };
        return new FeedbackSignal(kind, key, plausible);
    }

    private Map<String, Double> requestedDeltas(List<FeedbackSignal> signals, double step) {
        Map<String, Double> deltas = new LinkedHashMap<>();
        for (FeedbackSignal signal : signals) {
            deltas.merge(signal.weightKey(), signal.plausible() ? step : -step, Double::sum);
            if (!signal.plausible()) {
                // Implausible spread implies the world should doubt more readily.
                deltas.merge("skepticPriorWeight", step * 0.5, Double::sum);
            }
        }
        return deltas;
    }

    private Map<String, Double> learnWeights(Map<String, Double> weights,
                                             List<FeedbackSignal> signals,
                                             int epochs,
                                             double step) {
        TrainingBatch batch = trainingBatch(weights, signals);
        if (batch.labels().isEmpty()) {
            return weights;
        }
        try {
            List<PslRule> learnedRules = new StructuredPerceptronLearner(
                    Math.max(0.01, step / Math.max(1, epochs)), 1.0e-5, 0, 1234L)
                    .learn(batch.program(), batch.labels(), epochs);
            return weightsFromRules(weights, learnedRules);
        } catch (RuntimeException e) {
            log.warn("World-sim weight learning: PSL learner failed; using direct feedback update", e);
            return weights;
        }
    }

    private TrainingBatch trainingBatch(Map<String, Double> weights, List<FeedbackSignal> signals) {
        PslProgram program = new PslProgram();
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: Trusts(X, Y) & Believes(X, R) -> Believes(Y, R) ^2",
                weights.getOrDefault("trustSpreadWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: Gossips(X, Y) & Believes(X, R) -> Believes(Y, R) ^2",
                weights.getOrDefault("rumorSpreadWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: Fears(X, Y) & Believes(Y, R) -> Believes(X, R) ^2",
                weights.getOrDefault("fearSpreadWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: Knows(X, S) & Close(X, Y) -> Suspects(Y, S) ^2",
                weights.getOrDefault("secretLeakWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: SuspiciousOf(X, Y) & SecretAbout(S, Y) -> Suspects(X, S) ^2",
                weights.getOrDefault("suspicionFromSecretWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: !Believes(X, R) ^2", weights.getOrDefault("skepticPriorWeight", 0.0)));
        program.addRule(String.format(java.util.Locale.ROOT,
                "%.6f: !Suspects(X, S) ^2", weights.getOrDefault("skepticPriorWeight", 0.0)));
        program.declareClosed("Trusts", 2);
        program.declareClosed("Gossips", 2);
        program.declareClosed("Fears", 2);
        program.declareClosed("Close", 2);
        program.declareClosed("Knows", 2);
        program.declareClosed("SuspiciousOf", 2);
        program.declareClosed("SecretAbout", 2);

        Map<String, Double> labels = new LinkedHashMap<>();
        for (int i = 0; i < signals.size(); i++) {
            addTrainingExample(program, labels, signals.get(i), i);
        }
        return new TrainingBatch(program, labels);
    }

    private void addTrainingExample(PslProgram program, Map<String, Double> labels,
                                    FeedbackSignal signal, int index) {
        String source = "agent_source_" + index;
        String target = "agent_target_" + index;
        String rumor = "rumor_" + index;
        String secret = "secret_" + index;
        double expected = signal.plausible() ? 1.0 : 0.0;
        String supervisedKey;
        switch (signal.weightKey()) {
            case "trustSpreadWeight" -> {
                program.observe("Trusts", 1.0, source, target);
                program.observe("Believes", 1.0, source, rumor);
                program.target("Believes", target, rumor);
                supervisedKey = PslAtom.ground("Believes", target, rumor).key();
            }
            case "fearSpreadWeight" -> {
                program.observe("Fears", 1.0, source, target);
                program.observe("Believes", 1.0, target, rumor);
                program.target("Believes", source, rumor);
                supervisedKey = PslAtom.ground("Believes", source, rumor).key();
            }
            case "secretLeakWeight" -> {
                program.observe("Knows", 1.0, source, secret);
                program.observe("Close", 1.0, source, target);
                program.target("Suspects", target, secret);
                supervisedKey = PslAtom.ground("Suspects", target, secret).key();
            }
            case "suspicionFromSecretWeight" -> {
                program.observe("SuspiciousOf", 1.0, source, target);
                program.observe("SecretAbout", 1.0, secret, target);
                program.target("Suspects", source, secret);
                supervisedKey = PslAtom.ground("Suspects", source, secret).key();
            }
            default -> {
                program.observe("Gossips", 1.0, source, target);
                program.observe("Believes", 1.0, source, rumor);
                program.target("Believes", target, rumor);
                supervisedKey = PslAtom.ground("Believes", target, rumor).key();
            }
        }
        labels.put(supervisedKey, expected);
    }

    private Map<String, Double> weightsFromRules(Map<String, Double> fallback, List<PslRule> rules) {
        Map<String, Double> result = new LinkedHashMap<>(fallback);
        Map<String, Double> skepticValues = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(rules.size(), PSL_RULE_KEYS.size()); i++) {
            String key = PSL_RULE_KEYS.get(i);
            if ("skepticPriorWeight".equals(key)) {
                skepticValues.put("rule" + i, rules.get(i).weight());
            } else {
                result.put(key, rules.get(i).weight());
            }
        }
        if (!skepticValues.isEmpty()) {
            result.put("skepticPriorWeight", skepticValues.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(fallback.getOrDefault("skepticPriorWeight", 0.0)));
        }
        return result;
    }

    private double safeLearnedDelta(double learnedDelta, double requestedDelta) {
        if (Math.abs(learnedDelta) > EPSILON
                && Math.signum(learnedDelta) == Math.signum(requestedDelta)) {
            return Math.signum(requestedDelta)
                    * Math.min(Math.abs(learnedDelta), Math.abs(requestedDelta));
        }
        return requestedDelta;
    }

    private Map<String, Double> currentWeights(GameSettings.GraphReasoning graph) {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("trustSpreadWeight", graph.getTrustSpreadWeight());
        weights.put("fearSpreadWeight", graph.getFearSpreadWeight());
        weights.put("secretLeakWeight", graph.getSecretLeakWeight());
        weights.put("rumorSpreadWeight", graph.getRumorSpreadWeight());
        weights.put("suspicionFromSecretWeight", graph.getSuspicionFromSecretWeight());
        weights.put("skepticPriorWeight", graph.getSkepticPriorWeight());
        return weights;
    }

    private void applyWeights(GameSettings.GraphReasoning graph, Map<String, Double> weights) {
        graph.setTrustSpreadWeight(weights.getOrDefault("trustSpreadWeight",
                graph.getTrustSpreadWeight()));
        graph.setFearSpreadWeight(weights.getOrDefault("fearSpreadWeight",
                graph.getFearSpreadWeight()));
        graph.setSecretLeakWeight(weights.getOrDefault("secretLeakWeight",
                graph.getSecretLeakWeight()));
        graph.setRumorSpreadWeight(weights.getOrDefault("rumorSpreadWeight",
                graph.getRumorSpreadWeight()));
        graph.setSuspicionFromSecretWeight(weights.getOrDefault("suspicionFromSecretWeight",
                graph.getSuspicionFromSecretWeight()));
        graph.setSkepticPriorWeight(weights.getOrDefault("skepticPriorWeight",
                graph.getSkepticPriorWeight()));
    }

    private record FeedbackSignal(String kind, String weightKey, boolean plausible) {
    }

    private record TrainingBatch(PslProgram program, Map<String, Double> labels) {
    }
}
