package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.confidence.InMemoryOpinionStore;
import ai.kompile.graph.reasoning.confidence.Opinion;
import ai.kompile.graph.reasoning.confidence.OpinionStore;
import ai.kompile.graph.reasoning.embedding.kge.KgeOpinionStoreBridge;
import ai.kompile.graph.reasoning.embedding.kge.KgeTripleScorer;
import ai.kompile.graph.reasoning.embedding.kge.LinkPredictorKgeScorer;
import ai.kompile.graph.reasoning.embedding.learn.LinkPredictor;
import ai.kompile.graph.reasoning.embedding.learn.RotatEConfig;
import ai.kompile.graph.reasoning.embedding.learn.RotatELearner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Emergent foreshadowing via knowledge-graph embeddings: every kgeCadenceWeeks a seeded
 * RotatE model is trained on the intrigue graph and LinkPredictor surfaces the most
 * plausible ABSENT relationship edges — "Emerging Threads" the GM can foreshadow.
 * Strictly advisory: results live outside the deterministic state hash, ranked with
 * entity-id tie-breaking, and never feed RNG-consuming logic.
 */
@Slf4j
@Component
public class ForesightService {

    static final double KGE_MIN_PLAUSIBILITY = 0.15;
    static final double KGE_BACKFEED_UNCERTAINTY = 0.25;

    public void forecastEmergingTies(WorldSimState state, GraphReasoningSystem graphSystem) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        if (!settings.isKgeEnabled()) {
            return;
        }
        if (state.getLastKgeWeek() >= 0
                && state.getWeek() - state.getLastKgeWeek() < settings.getKgeCadenceWeeks()) {
            return;
        }
        try {
            GraphReasoningSystem.Build build = graphSystem.buildGraph(state);
            long seed = SimRng.xmur3Seed(state.getSeed() + ":kge:" + state.getWeek());
            RotatEConfig defaults = RotatEConfig.defaults();
            RotatEConfig config = new RotatEConfig(
                    settings.getKgeDim(), defaults.margin(), defaults.negSamples(),
                    settings.getKgeEpochs(), defaults.learningRate(), defaults.initRange(),
                    seed, defaults.batchSize());
            RotatELearner learner = new RotatELearner(config);
            RotatELearner.TrainedRotatE model = learner.train(build.graph, config);
            LinkPredictor predictor = new LinkPredictor(model);
            KgeTripleScorer backfeedScorer = settings.isKgeBackfeedEnabled()
                    ? new LinkPredictorKgeScorer(model)
                    : null;

            List<ForecastCandidate> candidates = new ArrayList<>();
            List<String> planners = state.sortedAgentIds().stream()
                    .filter(id -> {
                        SimAgent agent = state.getAgents().get(id);
                        return agent.isActive() && agent.getTier() != ai.elthoria.worldsim.model.ActorTier.C;
                    })
                    .limit(12)
                    .toList();
            for (String relationType : List.of("relationship", "policy_target")) {
                if (!model.relTypes().contains(relationType)) {
                    continue;
                }
                for (String agentId : planners) {
                    if (!model.entityIds().contains(agentId)) {
                        continue;
                    }
                    for (LinkPredictor.ScoredPrediction prediction :
                            predictor.predictTails(agentId, relationType, settings.getKgeTopK())) {
                        SimAgent other = state.getAgents().get(prediction.entityId());
                        if (other == null || !other.isActive()
                                || prediction.entityId().equals(agentId)
                                || hasEdge(state, agentId, prediction.entityId())) {
                            continue;
                        }
                        double plausibility = clamp01(1.0 / (1.0 + prediction.distance()));
                        if (plausibility < KGE_MIN_PLAUSIBILITY) {
                            continue;
                        }
                        SimAgent from = state.getAgents().get(agentId);
                        double suspicionSignal = suspicionBetween(state, agentId, prediction.entityId());
                        candidates.add(new ForecastCandidate(
                                agentId,
                                from.getName(),
                                prediction.entityId(),
                                other.getName(),
                                suspicionSignal > 0.4 ? "BETRAYS"
                                        : relationType.equals("policy_target") ? "TARGETS" : "ALLIED_WITH",
                                relationType,
                                round3(plausibility)));
                    }
                }
            }
            candidates.sort(Comparator.comparingDouble((ForecastCandidate t) -> -t.plausibility())
                    .thenComparing(ForecastCandidate::fromId)
                    .thenComparing(ForecastCandidate::toId));
            List<ForecastCandidate> selected = new ArrayList<>(
                    candidates.subList(0, Math.min(settings.getKgeTopK(), candidates.size())));
            OpinionStore backfeedOpinions = settings.isKgeBackfeedEnabled()
                    ? buildKgeBackfeedOpinions(backfeedScorer, selected)
                    : null;
            List<WeekResult.EmergingTie> ties = selected.stream()
                    .map(candidate -> toEmergingTie(candidate, backfeedOpinions))
                    .toList();
            state.setEmergingTies(new ArrayList<>(ties));
            if (!state.getEmergingTies().isEmpty()) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.EMERGING_TIE_FORECAST)
                        .severity(state.getEmergingTies().get(0).getPlausibility())
                        .visibility(0.0)
                        .build());
            }
            state.setLastKgeWeek(state.getWeek());
        } catch (RuntimeException | Error e) {
            // Advisory subsystem: never fail the tick over embedding training.
            log.warn("KGE foresight pass skipped", e);
        }
    }

    OpinionStore buildKgeBackfeedOpinions(KgeTripleScorer scorer, List<ForecastCandidate> candidates) {
        OpinionStore store = new InMemoryOpinionStore();
        if (scorer == null || candidates == null || candidates.isEmpty()) {
            return store;
        }
        Set<String> entityIds = new LinkedHashSet<>();
        Set<String> relationTypes = new LinkedHashSet<>();
        for (ForecastCandidate candidate : candidates) {
            entityIds.add(candidate.fromId());
            entityIds.add(candidate.toId());
            relationTypes.add(candidate.kgeRelationType());
        }
        KgeOpinionStoreBridge.populateFrom(
                store,
                scorer,
                entityIds.stream().sorted().toList(),
                relationTypes.stream().sorted().toList(),
                KGE_MIN_PLAUSIBILITY,
                KGE_BACKFEED_UNCERTAINTY,
                ForesightService::kgeOpinionKey);
        return store;
    }

    WeekResult.EmergingTie toEmergingTie(ForecastCandidate candidate, OpinionStore backfeedOpinions) {
        WeekResult.EmergingTie.EmergingTieBuilder builder = WeekResult.EmergingTie.builder()
                .fromId(candidate.fromId())
                .fromLabel(candidate.fromLabel())
                .toId(candidate.toId())
                .toLabel(candidate.toLabel())
                .relationType(candidate.relationType())
                .plausibility(candidate.plausibility())
                .note("Latent-structure forecast; not yet an actual tie");
        if (backfeedOpinions == null) {
            return builder.build();
        }
        String opinionKey = kgeOpinionKey(candidate.fromId(), candidate.kgeRelationType(), candidate.toId());
        Opinion opinion = backfeedOpinions.get(opinionKey);
        if (opinion == null) {
            return builder
                    .kgeRelationType(candidate.kgeRelationType())
                    .kgeOpinionKey(opinionKey)
                    .note("Latent-structure forecast; KGE backfeed had no opinion above threshold")
                    .build();
        }
        return builder
                .kgeBackfeed(true)
                .kgeRelationType(candidate.kgeRelationType())
                .kgeOpinionKey(opinionKey)
                .kgeBelief(round3(opinion.belief()))
                .kgeUncertainty(round3(opinion.uncertainty()))
                .kgeExpectation(round3(opinion.expectation()))
                .note("Latent-structure forecast; KGE backfeed belief="
                        + round3(opinion.belief()) + ", uncertainty="
                        + round3(opinion.uncertainty()) + "; not yet an actual tie")
                .build();
    }

    static String kgeOpinionKey(String head, String relation, String tail) {
        return head + "|" + relation + "|" + tail;
    }

    private boolean hasEdge(WorldSimState state, String fromId, String toId) {
        var row = state.getRelationships().get(fromId);
        return row != null && row.containsKey(toId);
    }

    private double suspicionBetween(WorldSimState state, String fromId, String toId) {
        var vector = state.relationship(fromId, toId);
        var reverse = state.relationship(toId, fromId);
        return Math.max(vector != null ? vector.getSuspicion() : 0.0,
                reverse != null ? reverse.getSuspicion() : 0.0);
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    record ForecastCandidate(
            String fromId,
            String fromLabel,
            String toId,
            String toLabel,
            String relationType,
            String kgeRelationType,
            double plausibility) {
    }

    /** Local alias to keep the xmur3 usage obvious. */
    private static final class SimRng {
        static long xmur3Seed(String input) {
            return ai.elthoria.worldsim.engine.SimRng.xmur3(input) & 0xFFFFFFFFL;
        }
    }
}
