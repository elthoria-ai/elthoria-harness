package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.reasoning.WorldOntology;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldInconsistency;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.elthoria.worldsim.spi.WorldKnowledgeSource;
import ai.kompile.graph.reasoning.argument.AdjudicatedVerdict;
import ai.kompile.graph.reasoning.argument.DossierAdjudicator;
import ai.kompile.graph.reasoning.attribution.TemporalAttributionQuery;
import ai.kompile.graph.reasoning.attribution.TemporalAttributionResult;
import ai.kompile.graph.reasoning.attribution.TemporalAttributionService;
import ai.kompile.graph.reasoning.attribution.TemporalDecayConfig;
import ai.kompile.graph.reasoning.claims.ClaimDossier;
import ai.kompile.graph.reasoning.claims.DossierBuilder;
import ai.kompile.graph.reasoning.claims.DossierItem;
import ai.kompile.graph.reasoning.community.CommunityAssignment;
import ai.kompile.graph.reasoning.community.LouvainDetector;
import ai.kompile.graph.reasoning.confidence.Opinion;
import ai.kompile.graph.reasoning.explain.ReasoningTrace;
import ai.kompile.graph.reasoning.explain.ReasoningTraceRenderer;
import ai.kompile.graph.reasoning.fol.Fact;
import ai.kompile.graph.reasoning.fol.FactStore;
import ai.kompile.graph.reasoning.fol.InMemoryInferredFactStore;
import ai.kompile.graph.reasoning.fol.InferredFact;
import ai.kompile.graph.reasoning.fol.grounding.ConjunctiveQueryEngine;
import ai.kompile.graph.reasoning.fol.grounding.QueryBinding;
import ai.kompile.graph.reasoning.hybrid.HybridReasoner;
import ai.kompile.graph.reasoning.maintenance.GraphPruner;
import ai.kompile.graph.reasoning.maintenance.PruneResult;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.model.ReasoningGraph;
import ai.kompile.graph.reasoning.psl.HlMrfMapInference;
import ai.kompile.graph.reasoning.psl.PslProgram;
import ai.kompile.graph.reasoning.psl.PslTraceAdapter;
import ai.kompile.graph.reasoning.pruning.OpinionPruner;
import ai.kompile.graph.reasoning.pruning.PrunePolicy;
import ai.kompile.graph.reasoning.tms.inconsistency.BelnapMarking;
import ai.kompile.graph.reasoning.tms.inconsistency.ClaimNeighborhoodInconsistency;
import ai.kompile.graph.reasoning.tms.inconsistency.InconsistencyMeasures;
import ai.kompile.graph.reasoning.tms.inconsistency.InconsistencyReport;
import ai.kompile.graph.reasoning.tms.inconsistency.Mark;
import ai.kompile.graph.reasoning.tms.inconsistency.MarkingResult;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * The intrigue graph is where the world lives: every tick this system rebuilds a
 * {@link UnifiedGraph} from sim state and runs the kompile reasoning stack over it —
 * PSL/HL-MRF MAP inference for belief/secret propagation, FOL-style pattern derivation for
 * structured facts, seeded Louvain communities, hybrid ranking, and temporal attribution.
 * Library types stay behind this service boundary; app/UI data is projected into {@link GraphSnapshot}.
 */
@Component
public class GraphReasoningSystem {

    /** Week 0 anchor for temporal reasoning; weeks map to epoch + 7d each. */
    private static final Instant WEEK_EPOCH = Instant.parse("2026-01-05T00:00:00Z");
    private static final int MAX_LORE_GRAPH_ENTRIES = 80;
    private static final int MAX_LORE_TARGETS_PER_ENTRY = 8;
    private static final int MAX_CLAIMS_PER_LORE_NODE = 6;
    private static final String HYBRID_LEXICAL_LAYER = "worldsim.lexical";
    private static final int HYBRID_LEXICAL_DIM = 32;

    @Autowired(required = false)
    private WorldKnowledgeSource knowledgeSource;

    @Autowired(required = false)
    private LoreConstraintCompiler loreConstraintCompiler;

    @Autowired(required = false)
    private LoreConstraintValidator loreConstraintValidator;

    public void updateIntrigueGraph(WorldSimState state) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        Build build = buildGraph(state);
        GraphSnapshot snapshot = GraphSnapshot.builder().week(state.getWeek()).build();

        projectStructure(build, snapshot);

        if (settings.isUsePslPropagation() && withinGroundBudget(state, build, settings)) {
            runPslPropagation(state, build, snapshot, settings);
            snapshot.setPslUsed(true);
        } else {
            runFallbackPropagation(state, snapshot);
            snapshot.setPslUsed(false);
        }

        if (settings.isFolRulesEnabled()) {
            deriveStructuredFacts(state, snapshot);
        }

        // Typed reasoning pass: TypeHierarchy-based derived facts + OWL consistency check.
        // typeAssignments is the authoritative source; TypeHierarchy is retained for future
        // query-path use but entitiesOfType() is NOT used directly (structural graph types
        // differ from our semantic OWL type names). All derivation uses typeAssignments.
        if (settings.isTypedReasoningEnabled()) {
            Map<String, Collection<String>> typeAssignments = WorldOntology.typeAssignments(state, snapshot);
            deriveTypedFacts(state, snapshot, typeAssignments);
            if (settings.isOwlConsistencyEnabled()) {
                runOwlConsistencyCheck(state, snapshot, typeAssignments);
            }
        }

        // Claim verification: Belnap marking + per-claim inconsistency + lore-claim dossiers.
        if (settings.isClaimVerificationEnabled()) {
            runClaimVerification(state, build, snapshot, settings);
        }

        if (settings.isCommunityDetectionEnabled()) {
            long seed = SimRng.xmur3(state.getSeed() + ":louvain:" + state.getWeek()) & 0xFFFFFFFFL;
            CommunityAssignment assignment = new LouvainDetector().detect(build.graph, seed);
            snapshot.setCommunities(new TreeMap<>(assignment.assignments()));
        }

        rankUnifiedGraph(state, build, snapshot);
        snapshot.setUnifiedGraphMeta(new LinkedHashMap<>(build.graph.meta()));
        snapshot.getUnifiedGraphMeta().put("entityCount", build.graph.entityCount());
        snapshot.getUnifiedGraphMeta().put("relationCount", build.graph.relationCount());

        attributePressure(state, build, snapshot, settings);

        pruneReasoningState(state, build, snapshot, settings);

        state.setGraphSnapshot(snapshot);
    }

    /**
     * Apply PSL/fallback influence results back into beliefs, secrets, and feedback.
     * Knowledge ACCUMULATES (saturating, once per week per belief) instead of being
     * overwritten, and a secret only reaches an agent when a concrete exposure channel
     * exists (holder/subject, prior knowledge, shared faction/house or location with a
     * holder/subject, visible pressure with overlapping tags, or institutional access to
     * a leaky secret). Feedback pressure reads the CURRENT flow (affectedness), not the
     * accumulated stock. Ported from the otome sim's propagation-coverage pass.
     */
    public void applyGraphInfluenceEffects(WorldSimState state) {
        GraphSnapshot snapshot = state.getGraphSnapshot();
        if (snapshot == null) {
            return;
        }
        double discoveryPeak = 0.0;
        for (GraphSnapshot.Influence info : snapshot.getInformationUpdates()) {
            if (info.getRumorId() == null || info.getKnowledge() < 0.25) {
                continue;
            }
            SimAgent agent = state.getAgents().get(info.getTargetAgentId());
            Rumor rumor = state.getRumors().get(info.getRumorId());
            if (agent == null || !agent.isActive() || rumor == null) {
                continue;
            }
            RumorBelief belief = state.rumorBeliefOrCreate(agent.getId(), rumor.getId());
            if (belief.getLastUpdatedWeek() != null && belief.getLastUpdatedWeek() == state.getWeek()) {
                // Word-of-mouth or an earlier graph path already moved this belief this week.
                discoveryPeak = Math.max(discoveryPeak, info.getAffectedness());
                continue;
            }
            if (!belief.isHeard()) {
                belief.setHeard(true);
                belief.setHeardWeek(state.getWeek());
                belief.setState(RumorBelief.State.BelieverSilent);
            }
            double disbelief = belief.getOpinion().getDisbelief();
            double accumulated = Math.min(
                    accumulateKnowledgeScore(belief.getOpinion().getBelief(), info.getKnowledge(), 0.8),
                    clamp01(1.0 - disbelief));
            belief.getOpinion().setBelief(accumulated);
            belief.getOpinion().setUncertainty(clamp01(1.0 - accumulated - disbelief));
            belief.setLastUpdatedWeek(state.getWeek());
            belief.syncDerivedScalars();
            discoveryPeak = Math.max(discoveryPeak, info.getAffectedness());
        }
        for (GraphSnapshot.Influence update : snapshot.getSecretUpdates()) {
            if (update.getSecretId() == null || update.getKnowledge() < 0.2) {
                continue;
            }
            IntrigueSecret secret = state.getIntrigueSecrets().get(update.getSecretId());
            SimAgent agent = state.getAgents().get(update.getTargetAgentId());
            if (secret == null || agent == null || !agent.isActive()
                    || secret.getHolderIds().contains(agent.getId())) {
                continue;
            }
            SecretExposure exposure = secretExposureForAgent(state, secret, agent);
            if (exposure == null) {
                continue;
            }
            List<String> tags = new ArrayList<>(update.getTags());
            tags.add("exposure." + exposure.kind());
            update.setTags(tags);

            List<String> path = new ArrayList<>();
            path.add(secret.getId());
            if (exposure.via() != null) {
                path.add(exposure.via());
            }
            path.add(agent.getId());

            SecretKnowledge previous = secret.getKnownBy().get(agent.getId());
            if (previous != null && previous.getLastUpdatedWeek() == state.getWeek()
                    && (previous.getOpinion().expectation() > 0.0 || previous.getSuspicion() > 0.0)) {
                // Already accumulated this week: refresh path bookkeeping only.
                previous.setPath(path);
                previous.setSourceDistance(Math.min(previous.getSourceDistance() <= 0
                        ? Integer.MAX_VALUE : previous.getSourceDistance(), Math.max(1, path.size() - 1)));
                discoveryPeak = Math.max(discoveryPeak, update.getAffectedness());
                continue;
            }
            SecretKnowledge knowledge = previous != null
                    ? previous : secret.getKnownBy().computeIfAbsent(agent.getId(), k -> new SecretKnowledge());
            boolean subject = secret.getSubjectIds().contains(agent.getId());
            double strength = exposure.strength();
            double disbelief = knowledge.getOpinion().getDisbelief();
            double accumulatedBelief = Math.min(
                    accumulateKnowledgeScore(knowledge.getOpinion().getBelief(),
                            update.getKnowledge() * 0.6, (subject ? 0.58 : 0.42) + strength * 0.42),
                    clamp01(1.0 - disbelief));
            knowledge.getOpinion().setBelief(accumulatedBelief);
            knowledge.getOpinion().setUncertainty(clamp01(1.0 - accumulatedBelief - disbelief));
            knowledge.setSuspicion(accumulateKnowledgeScore(knowledge.getSuspicion(),
                    update.getKnowledge() * 0.72, clamp01(0.45 + strength * 0.45)));
            knowledge.setPath(path);
            int incomingDistance = Math.max(1, path.size() - 1);
            knowledge.setSourceDistance(knowledge.getSourceDistance() <= 0
                    ? incomingDistance : Math.min(knowledge.getSourceDistance(), incomingDistance));
            knowledge.setLastUpdatedWeek(state.getWeek());
            knowledge.syncDerivedScalars();
            discoveryPeak = Math.max(discoveryPeak, update.getAffectedness());
        }
        if (discoveryPeak > 0.01) {
            state.getFeedback().add("informationDiscoveryPressure", discoveryPeak * 0.1);
        }
    }

    /** Saturating accumulation: repeated independent exposure builds knowledge without overshooting. */
    static double accumulateKnowledgeScore(double previous, double incoming, double gain) {
        double current = clamp01(previous);
        return clamp01(Math.max(current, current + clamp01(incoming) * clamp01(gain) * (1.0 - current)));
    }

    /** The concrete channel (if any) through which a secret can reach this agent this week. */
    private SecretExposure secretExposureForAgent(WorldSimState state, IntrigueSecret secret, SimAgent agent) {
        if (secret.getSubjectIds().contains(agent.getId())) {
            return new SecretExposure("subject", 0.7,
                    secret.getSubjectIds().isEmpty() ? secret.getId() : secret.getSubjectIds().get(0));
        }
        SecretKnowledge previous = secret.getKnownBy().get(agent.getId());
        if (previous != null && (previous.getOpinion().expectation() >= 0.18 || previous.getSuspicion() >= 0.18)) {
            String via = previous.getPath() != null && previous.getPath().size() > 1
                    ? previous.getPath().get(1) : secret.getId();
            return new SecretExposure("prior_knowledge", 0.55, via);
        }
        List<String> insiderIds = new ArrayList<>();
        insiderIds.addAll(secret.getHolderIds());
        insiderIds.addAll(secret.getSubjectIds());
        for (String insiderId : insiderIds) {
            SimAgent insider = state.getAgents().get(insiderId);
            if (insider == null) {
                continue;
            }
            boolean sharedFaction = agent.getFactionId() != null
                    && agent.getFactionId().equals(insider.getFactionId());
            boolean sharedHouse = agent.getHouseId() != null
                    && agent.getHouseId().equals(insider.getHouseId());
            if (sharedFaction || sharedHouse) {
                return new SecretExposure("faction_channel", 0.46,
                        sharedFaction ? agent.getFactionId() : agent.getHouseId());
            }
        }
        for (String insiderId : insiderIds) {
            SimAgent insider = state.getAgents().get(insiderId);
            if (insider != null && agent.getLocationId() != null
                    && agent.getLocationId().equals(insider.getLocationId())) {
                return new SecretExposure("location_channel", 0.38, agent.getLocationId());
            }
        }
        boolean pressureMatch = state.getPressurePackets().stream()
                .anyMatch(packet -> packet.getVisibility() >= 0.32
                        && packet.getAffectedAgents().contains(agent.getId())
                        && knowledgeTagsOverlap(packet.getTags(), secret.getTags()));
        boolean situationMatch = state.getActiveSituations().stream()
                .anyMatch(situation -> situation.getVisibility() >= 0.32
                        && situation.getAffectedCharacterIds().contains(agent.getId())
                        && knowledgeTagsOverlap(situation.getSourcePressureTags(), secret.getTags()));
        if (pressureMatch || situationMatch) {
            return new SecretExposure("active_pressure", 0.42, pressureMatch ? "pressure" : "situation");
        }
        if (agent.getFactionId() != null && secret.getLeakiness() >= 0.28 && secret.getSecrecy() <= 0.62) {
            return new SecretExposure("institutional_access", 0.34, agent.getFactionId());
        }
        return null;
    }

    private static boolean knowledgeTagsOverlap(List<String> left, List<String> right) {
        if (left == null || right == null || left.isEmpty() || right.isEmpty()) {
            return false;
        }
        Set<String> normalizedRight = new TreeSet<>();
        for (String tag : right) {
            normalizedRight.add(normalizeKnowledgeTag(tag));
        }
        return left.stream().map(GraphReasoningSystem::normalizeKnowledgeTag)
                .anyMatch(normalizedRight::contains);
    }

    private static String normalizeKnowledgeTag(String value) {
        return String.valueOf(value)
                .replaceAll("([a-z])([A-Z])", "$1_$2")
                .replaceAll("[^a-zA-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "")
                .toLowerCase(Locale.ROOT);
    }

    private record SecretExposure(String kind, double strength, String via) {
    }

    public void emitGraphEvents(WorldSimState state) {
        GraphSnapshot snapshot = state.getGraphSnapshot();
        if (snapshot == null) {
            return;
        }
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.GRAPH_INFLUENCE_UPDATED)
                .severity(clamp01(snapshot.getInformationUpdates().size() / 20.0))
                .visibility(0.05)
                .payload(Map.of(
                        "nodes", snapshot.getNodes().size(),
                        "edges", snapshot.getEdges().size(),
                        "informationUpdates", snapshot.getInformationUpdates().size(),
                        "secretUpdates", snapshot.getSecretUpdates().size(),
                        "psl", snapshot.isPslUsed()))
                .build());
        snapshot.getInformationUpdates().stream()
                .sorted(Comparator.comparingDouble((GraphSnapshot.Influence i) -> -i.getKnowledge())
                        .thenComparing(GraphSnapshot.Influence::getId))
                .limit(5)
                .forEach(info -> state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.GRAPH_INFORMATION_UPDATED)
                        .actorId(info.getTargetAgentId())
                        .sourceId(info.getRumorId())
                        .severity(info.getKnowledge())
                        .visibility(0.08)
                        .tags(info.getTags())
                        .build()));
        snapshot.getSecretUpdates().stream()
                .sorted(Comparator.comparingDouble((GraphSnapshot.Influence i) -> -i.getKnowledge())
                        .thenComparing(GraphSnapshot.Influence::getId))
                .limit(5)
                .forEach(update -> state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.SECRET_KNOWLEDGE_UPDATED)
                        .actorId(update.getTargetAgentId())
                        .sourceId(update.getSecretId())
                        .severity(update.getKnowledge())
                        .visibility(0.04)
                        .build()));
    }

    // ------------------------------------------------------------------
    // Graph construction
    // ------------------------------------------------------------------

    /** Holds the unified graph plus id-constant mappings for PSL. */
    public static final class Build {
        public final UnifiedGraph graph = new UnifiedGraph();
        public UnifiedGraph unifiedGraph() {
            return graph;
        }
        final Map<String, String> idToConstant = new LinkedHashMap<>();
        final Map<String, String> constantToId = new LinkedHashMap<>();
        final List<String[]> trustEdges = new ArrayList<>();
        final List<String[]> closeEdges = new ArrayList<>();
        final List<String[]> fearEdges = new ArrayList<>();
        final List<String[]> suspicionEdges = new ArrayList<>();
        final List<String[]> secretSubjectEdges = new ArrayList<>();
        int edgeCounter = 0;

        String constant(String id) {
            return idToConstant.computeIfAbsent(id, key -> {
                String c = "n" + idToConstant.size();
                constantToId.put(c, key);
                return c;
            });
        }
    }

    public UnifiedGraph buildUnifiedGraph(WorldSimState state) {
        return buildGraph(state).unifiedGraph();
    }

    public Build buildGraph(WorldSimState state) {
        Build build = new Build();
        Instant weekTime = WEEK_EPOCH.plus(Duration.ofDays(7L * state.getWeek()));
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        build.graph.graphId(state.getRunId() == null ? "worldsim" : state.getRunId())
                .meta("entryPoint", "worldsim.intrigue")
                .meta("simConfigVersion", state.getSimConfigVersion())
                .meta("week", state.getWeek())
                .meta("seed", state.getSeed())
                .putWeightMap("psl", pslWeightMap(settings));

        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            double weight = switch (agent.getTier()) {
                case A -> 1.0;
                case B -> 0.7;
                case C -> 0.4;
            };
            build.graph.addEntity(GraphEntity.builder(agentId)
                    .type("agent").label(agent.getName() == null ? agentId : agent.getName())
                    .weight(agent.isActive() ? weight : weight * 0.3)
                    .attribute("role", agent.getRole().name())
                    .attribute("status", agent.getStatus().name())
                    .timestamp(weekTime)
                    .build());
        }
        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            var fb = GraphEntity.builder(factionId)
                    .type("faction").label(faction.getName() == null ? factionId : faction.getName())
                    .weight(clamp01(faction.getPower()))
                    .timestamp(weekTime);
            if (faction.getType() != null) {
                fb.attribute("factionType", faction.getType());
            }
            build.graph.addEntity(fb.build());
        }
        for (String houseId : state.sortedHouseIds()) {
            SimHouse house = state.getHouses().get(houseId);
            build.graph.addEntity(GraphEntity.builder(houseId)
                    .type("house").label(house.getName() == null ? houseId : house.getName())
                    .weight(clamp01(house.getStatus()))
                    .timestamp(weekTime)
                    .build());
        }
        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            var rb = GraphEntity.builder(regionId)
                    .type("region").label(region.getName() == null ? regionId : region.getName())
                    .weight(clamp01(region.getPopulation()))
                    .timestamp(weekTime);
            if (region.getTerrainType() != null) {
                rb.attribute("terrainType", region.getTerrainType());
            }
            if (region.getClimate() != null) {
                rb.attribute("climate", region.getClimate());
            }
            build.graph.addEntity(rb.build());
        }
        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            var sb = GraphEntity.builder(settlementId)
                    .type("settlement").label(settlement.getName() == null ? settlementId : settlement.getName())
                    .weight(clamp01(Math.max(settlement.getDevelopmentLevel(), 1.0 - settlement.getUnrestRisk())))
                    .timestamp(weekTime);
            if (settlement.getType() != null) {
                sb.attribute("settlementType", settlement.getType().name());
            }
            if (settlement.getRegionId() != null) {
                sb.attribute("regionId", settlement.getRegionId());
            }
            if (settlement.getHexCoordinate() != null) {
                sb.attribute("hexCoordinate", settlement.getHexCoordinate());
            }
            build.graph.addEntity(sb.build());
        }
        for (String objectId : state.sortedLoreObjectIds()) {
            SimLoreObject object = state.getLoreObjects().get(objectId);
            if (object == null) {
                continue;
            }
            String ontologyType = object.getOntologyType() == null ? "lore_object" : object.getOntologyType();
            int claimantCount = object.getClaimantIds() == null ? 0 : object.getClaimantIds().size();
            var entityBuilder = GraphEntity.builder(objectId)
                    .type(ontologyType.toLowerCase(Locale.ROOT))
                    .label(object.getName() == null ? objectId : object.getName())
                    .weight(clamp01(0.45 + claimantCount * 0.05))
                    .tag("lore")
                    .tag("lore_object")
                    .attribute("ontologyType", ontologyType)
                    .timestamp(weekTime);
            if (!isBlank(object.getHolderId())) {
                entityBuilder.attribute("holderId", object.getHolderId());
            }
            if (!isBlank(object.getSourceKey())) {
                entityBuilder.attribute("sourceKey", object.getSourceKey());
            }
            build.graph.addEntity(entityBuilder.build());
        }
        state.getActiveSituations().stream()
                .sorted(Comparator.comparing(s -> s.getId()))
                .forEach(situation -> build.graph.addEntity(GraphEntity.builder(situation.getId())
                        .type("situation")
                        .label(situation.getTitle() == null ? situation.getId() : situation.getTitle())
                        .weight(clamp01(situation.getIntensity()))
                        .timestamp(WEEK_EPOCH.plus(Duration.ofDays(7L * situation.getCreatedWeek())))
                        .build()));
        for (String rumorId : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(rumorId);
            build.graph.addEntity(GraphEntity.builder(rumorId)
                    .type("rumor").label(rumor.getSummary() == null ? rumorId : rumor.getSummary())
                    .weight(clamp01(rumor.getVirality()))
                    .timestamp(WEEK_EPOCH.plus(Duration.ofDays(7L * rumor.getCreatedWeek())))
                    .build());
        }
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            build.graph.addEntity(GraphEntity.builder(secretId)
                    .type("secret").label(secret.getTitle() == null ? secretId : secret.getTitle())
                    .weight(clamp01(secret.getStakes()))
                    .timestamp(weekTime)
                    .build());
            if (secret.getSubjectIds() != null) {
                for (String subjectId : new TreeSet<>(secret.getSubjectIds())) {
                    if (subjectId != null && build.graph.containsEntity(subjectId)) {
                        build.secretSubjectEdges.add(new String[]{secretId, subjectId});
                    }
                }
            }
        }
        // Quest nodes (from synced campaign threads)
        for (String questId : new TreeSet<>(state.getQuests().keySet())) {
            QuestNode quest = state.getQuests().get(questId);
            build.graph.addEntity(GraphEntity.builder(questId)
                    .type("quest")
                    .label(quest.getName() == null ? questId : quest.getName())
                    .weight(clamp01(Math.max(0.5, quest.getStoryPressure())))
                    .attribute("status", quest.getStatus() == null ? "ongoing" : quest.getStatus())
                    .attribute("storyPressure", quest.getStoryPressure())
                    .attribute("rumorPressure", quest.getRumorPressure())
                    .attribute("informationPressure", quest.getInformationPressure())
                    .attribute("currentStoryBeat", quest.getCurrentStoryBeat() == null ? "" : quest.getCurrentStoryBeat())
                    .timestamp(weekTime)
                    .build());
            if (quest.getStorySignals() != null) {
                quest.getStorySignals().stream()
                        .filter(signal -> signal != null && signal.getId() != null)
                        .limit(6)
                        .forEach(signal -> build.graph.addEntity(GraphEntity.builder(signal.getId())
                                .type("quest_story_signal")
                                .label(signal.getTitle() == null ? signal.getId() : signal.getTitle())
                                .weight(clamp01(signal.getPressure()))
                                .attribute("questId", questId)
                                .attribute("kind", signal.getKind() == null ? "" : signal.getKind().name())
                                .attribute("description", signal.getDescription() == null ? "" : signal.getDescription())
                                .timestamp(WEEK_EPOCH.plus(Duration.ofDays(7L * signal.getWeek())))
                                .build()));
            }
        }

        // Relationship edges (directed, per row)
        for (String fromId : sortedKeys(state.getRelationships())) {
            if (!state.getAgents().containsKey(fromId)) {
                continue;
            }
            Map<String, RelationshipVector> row = state.getRelationships().get(fromId);
            for (String toId : sortedKeys(row)) {
                if (!state.getAgents().containsKey(toId)) {
                    continue;
                }
                RelationshipVector vector = row.get(toId);
                double strength = clamp01((vector.getTrust() + vector.getAffinity()) / 2.0);
                addEdge(build, fromId, toId, "relationship", strength, 1.0,
                        Map.of("suspicion", vector.getSuspicion(), "fear", vector.getFear()));
                if (vector.getTrust() > 0.5) {
                    build.trustEdges.add(new String[]{fromId, toId,
                            String.format(Locale.ROOT, "%.4f", vector.getTrust())});
                }
                if (vector.getFear() > 0.05) {
                    build.fearEdges.add(new String[]{fromId, toId,
                            String.format(Locale.ROOT, "%.4f", vector.getFear())});
                }
                if (vector.getSuspicion() > 0.05) {
                    build.suspicionEdges.add(new String[]{fromId, toId,
                            String.format(Locale.ROOT, "%.4f", vector.getSuspicion())});
                }
                if (strength > 0.55) {
                    build.closeEdges.add(new String[]{fromId, toId,
                            String.format(Locale.ROOT, "%.4f", strength)});
                }
            }
        }
        // Membership / household / location / policy-target edges
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent.getFactionId() != null && state.getFactions().containsKey(agent.getFactionId())) {
                addEdge(build, agentId, agent.getFactionId(), "faction_membership", 0.7, 1.0, Map.of());
            }
            if (agent.getHouseId() != null && state.getHouses().containsKey(agent.getHouseId())) {
                addEdge(build, agentId, agent.getHouseId(), "household", 0.8, 1.0, Map.of());
            }
            if (agent.getLocationId() != null && state.getRegions().containsKey(agent.getLocationId())) {
                addEdge(build, agentId, agent.getLocationId(), "location", 0.5, 1.0, Map.of());
            }
            if (agent.getLastArbitration() != null
                    && agent.getLastArbitration().getSelectedGoalId() != null) {
                String targetId = agent.getLastArbitration().getProposals().stream()
                        .filter(p -> p.getProposalId() != null
                                && p.getProposalId().equals(agent.getLastArbitration().getSelectedProposalId()))
                        .map(p -> p.getTargetId())
                        .filter(t -> t != null && build.graph.containsEntity(t))
                        .findFirst().orElse(null);
                if (targetId != null) {
                    addEdge(build, agentId, targetId, "policy_target", 0.6, 0.5, Map.of());
                }
            }
        }
        for (String objectId : state.sortedLoreObjectIds()) {
            SimLoreObject object = state.getLoreObjects().get(objectId);
            if (object == null || !build.graph.containsEntity(objectId)) {
                continue;
            }
            String relationType = switch (object.getOntologyType() == null ? "" : object.getOntologyType()) {
                case "Artifact" -> "owns_artifact";
                case "Deity" -> "worships";
                default -> "lore_object_link";
            };
            LinkedHashSet<String> linkedEntityIds = new LinkedHashSet<>();
            if (!isBlank(object.getHolderId())) {
                linkedEntityIds.add(object.getHolderId());
            }
            if (object.getClaimantIds() != null) {
                linkedEntityIds.addAll(object.getClaimantIds());
            }
            for (String entityId : linkedEntityIds) {
                if (build.graph.containsEntity(entityId)) {
                    addTaggedEdge(build, entityId, objectId, relationType, 0.72, 0.9,
                            Map.of("source", "state_lore_object"), List.of("lore", "state"));
                }
            }
        }
        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (settlement.getRegionId() != null && build.graph.containsEntity(settlement.getRegionId())) {
                addEdge(build, settlementId, settlement.getRegionId(), "settlement_region", 0.75, 1.0,
                        Map.of("security", settlement.getSecurity(), "unrest", settlement.getUnrestRisk()));
            }
        }
        // Faction relations
        for (String key : sortedKeys(state.getFactionRelations())) {
            var relation = state.getFactionRelations().get(key);
            if (build.graph.containsEntity(relation.getSourceFactionId())
                    && build.graph.containsEntity(relation.getTargetFactionId())) {
                addEdge(build, relation.getSourceFactionId(), relation.getTargetFactionId(),
                        "faction_relation", clamp01(relation.getCooperation()),
                        clamp01(relation.getVisibility()),
                        Map.of("tension", relation.getTension()));
            }
        }
        // Situation exposure edges
        state.getActiveSituations().stream()
                .sorted(Comparator.comparing(s -> s.getId()))
                .forEach(situation -> {
                    situation.getAffectedCharacterIds().stream().sorted().forEach(id -> {
                        if (build.graph.containsEntity(id)) {
                            addEdge(build, situation.getId(), id, "pressure_exposure",
                                    clamp01(situation.getIntensity()), clamp01(situation.getVisibility()), Map.of());
                        }
                    });
                    situation.getAffectedRegions().stream().sorted().forEach(id -> {
                        if (build.graph.containsEntity(id)) {
                            addEdge(build, situation.getId(), id, "pressure_exposure",
                                    clamp01(situation.getIntensity()), clamp01(situation.getVisibility()), Map.of());
                        }
                    });
                });
        // Rumor flow + secret ties
        for (String rumorId : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor.getSubject() != null && build.graph.containsEntity(rumor.getSubject())) {
                addEdge(build, rumorId, rumor.getSubject(), "rumor_flow",
                        clamp01(rumor.getScandalValue()), 0.6, Map.of());
            }
        }
        for (String agentId : sortedKeys(state.getRumorBeliefs())) {
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(agentId);
            for (String rumorId : sortedKeys(beliefs)) {
                RumorBelief belief = beliefs.get(rumorId);
                if (belief.isHeard() && build.graph.containsEntity(agentId)
                        && build.graph.containsEntity(rumorId)
                        && belief.getOpinion().expectation() > 0.4) {
                    addEdge(build, agentId, rumorId, "rumor_flow",
                            clamp01(belief.getOpinion().expectation()), 0.4, Map.of());
                }
            }
        }
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            secret.getHolderIds().stream().sorted().forEach(holder -> {
                if (build.graph.containsEntity(holder)) {
                    addEdge(build, secretId, holder, "secret_tie", 0.9,
                            1.0 - clamp01(secret.getSecrecy()), Map.of("holder", 1.0));
                }
            });
            secret.getSubjectIds().stream().sorted().forEach(subject -> {
                if (build.graph.containsEntity(subject)) {
                    addEdge(build, secretId, subject, "secret_tie",
                            clamp01(secret.getStakes()), 0.3, Map.of("subject", 1.0));
                }
            });
        }
        // Quest edges: questTargets, questGiver
        for (String questId : new TreeSet<>(state.getQuests().keySet())) {
            QuestNode quest = state.getQuests().get(questId);
            if (!build.graph.containsEntity(questId)) {
                continue;
            }
            if (quest.getTargetAgentId() != null
                    && build.graph.containsEntity(quest.getTargetAgentId())) {
                addEdge(build, questId, quest.getTargetAgentId(), "questTargets", 0.7, 0.8, Map.of());
            }
            if (quest.getGiverAgentId() != null
                    && build.graph.containsEntity(quest.getGiverAgentId())) {
                addEdge(build, questId, quest.getGiverAgentId(), "questGiver", 0.6, 0.7, Map.of());
            }
            if (quest.getLinkedRumorIds() != null) {
                for (String rumorId : quest.getLinkedRumorIds().stream().sorted().toList()) {
                    if (build.graph.containsEntity(rumorId)) {
                        addEdge(build, questId, rumorId, "questRumor", clamp01(quest.getRumorPressure()), 0.65, Map.of());
                    }
                }
            }
            if (quest.getStorySignals() != null) {
                for (QuestStorySignal signal : quest.getStorySignals().stream()
                        .filter(signal -> signal != null && signal.getId() != null)
                        .sorted(Comparator.comparing(QuestStorySignal::getId))
                        .limit(6)
                        .toList()) {
                    if (build.graph.containsEntity(signal.getId())) {
                        addEdge(build, questId, signal.getId(), "questStorySignal",
                                clamp01(signal.getPressure()), clamp01(signal.getVisibility()), Map.of());
                        if (signal.getSourceRumorId() != null && build.graph.containsEntity(signal.getSourceRumorId())) {
                            addEdge(build, signal.getId(), signal.getSourceRumorId(), "storySource",
                                    clamp01(signal.getPressure()), clamp01(signal.getVisibility()), Map.of());
                        }
                    }
                }
            }
        }
        addLoreGraphContext(state, build, weekTime);
        return build;
    }

    private Map<String, Double> pslWeightMap(GameSettings.GraphReasoning settings) {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("trustSpreadWeight", settings.getTrustSpreadWeight());
        weights.put("fearSpreadWeight", settings.getFearSpreadWeight());
        weights.put("secretLeakWeight", settings.getSecretLeakWeight());
        weights.put("rumorSpreadWeight", settings.getRumorSpreadWeight());
        weights.put("suspicionFromSecretWeight", settings.getSuspicionFromSecretWeight());
        weights.put("skepticPriorWeight", settings.getSkepticPriorWeight());
        return weights;
    }

    private void addEdge(Build build, String from, String to, String type,
                         double weight, double confidence, Map<String, Double> numericAttrs) {
        var builder = GraphRelation.builder("e" + (build.edgeCounter++), from, to)
                .type(type)
                .weight(clamp01(weight))
                .confidence(clamp01(confidence))
                .directed(true);
        for (Map.Entry<String, Double> entry : new TreeMap<>(numericAttrs).entrySet()) {
            builder.attribute(entry.getKey(), entry.getValue());
        }
        build.graph.addRelation(builder.build());
    }

    private void addTaggedEdge(Build build, String from, String to, String type,
                               double weight, double confidence, Map<String, Object> attrs,
                               Collection<String> tags) {
        var builder = GraphRelation.builder("e" + (build.edgeCounter++), from, to)
                .type(type)
                .weight(clamp01(weight))
                .confidence(clamp01(confidence))
                .directed(true)
                .tags(tags);
        for (Map.Entry<String, Object> entry : new TreeMap<>(attrs).entrySet()) {
            builder.attribute(entry.getKey(), entry.getValue());
        }
        build.graph.addRelation(builder.build());
    }

    private void addLoreGraphContext(WorldSimState state, Build build, Instant weekTime) {
        int beforeNodes = build.graph.entityCount();
        int beforeEdges = build.graph.relationCount();
        Map<String, LinkedHashSet<String>> mentionIndex = buildLoreMentionIndex(state);
        addCampaignLoreNodes(state, build, weekTime, mentionIndex);
        addNpcLoreNodes(state, build, weekTime, mentionIndex);
        int loreNodes = build.graph.entityCount() - beforeNodes;
        int loreEdges = build.graph.relationCount() - beforeEdges;
        build.graph.meta("loreNodeCount", loreNodes)
                .meta("loreEdgeCount", loreEdges)
                .meta("loreBridge", "campaign_lorebooks+npc_source_lore");
    }

    private void addCampaignLoreNodes(WorldSimState state, Build build, Instant weekTime,
                                      Map<String, LinkedHashSet<String>> mentionIndex) {
        if (state.getGameId() == null || knowledgeSource == null) {
            return;
        }
        List<Lorebook> books = knowledgeSource.loadEnabledLorebooks(state.getGameId()).stream()
                .filter(book -> book.getDescription() == null || !book.getDescription().contains("[world-sim:"))
                .filter(book -> book.getName() == null || !"Living World".equalsIgnoreCase(book.getName().trim()))
                .sorted(Comparator.comparingInt(Lorebook::getPriority).reversed()
                        .thenComparing(Lorebook::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        if (books.isEmpty()) {
            return;
        }
        List<Long> bookIds = books.stream().map(Lorebook::getId).filter(Objects::nonNull).toList();
        if (bookIds.isEmpty()) {
            return;
        }
        Map<Long, Lorebook> byId = new LinkedHashMap<>();
        for (Lorebook book : books) {
            byId.put(book.getId(), book);
        }
        List<LorebookEntry> entries = knowledgeSource.loadEnabledLorebookEntries(bookIds).stream()
                .filter(entry -> !isBlank(entry.getContent()) || !isBlank(entry.getKeys()))
                .sorted(Comparator.comparingInt(LorebookEntry::getPriority).reversed()
                        .thenComparingInt(LorebookEntry::getInsertionOrder)
                        .thenComparing(entry -> entry.getId() == null ? Long.MAX_VALUE : entry.getId()))
                .limit(MAX_LORE_GRAPH_ENTRIES)
                .toList();
        addLoreConstraintDiagnostics(state, build, weekTime, entries);
        for (LorebookEntry entry : entries) {
            List<LoreTarget> targets = matchLoreTargets(mentionIndex, searchableLoreText(entry));
            if (targets.isEmpty()) {
                continue;
            }
            Lorebook book = byId.get(entry.getLorebookId());
            String nodeId = "lore.entry." + entry.getId();
            if (build.graph.containsEntity(nodeId)) {
                continue;
            }
            String label = loreLabel(entry, book);
            build.graph.addEntity(GraphEntity.builder(nodeId)
                    .type("lore")
                    .label(label)
                    .weight(clamp01(0.25 + targets.size() * 0.08 + entry.getPriority() * 0.05))
                    .tag("lore")
                    .tag("campaign_lore")
                    .attribute("source", "lorebook")
                    .attribute("lorebookId", String.valueOf(entry.getLorebookId()))
                    .attribute("lorebookName", book == null ? null : book.getName())
                    .attribute("entryId", String.valueOf(entry.getId()))
                    .attribute("keys", entry.getKeys())
                    .attribute("summary", compact(entry.getContent(), 360))
                    .timestamp(weekTime)
                    .build());
            for (LoreTarget target : targets.stream().limit(MAX_LORE_TARGETS_PER_ENTRY).toList()) {
                addTaggedEdge(build, nodeId, target.entityId(), "lore_relevance",
                        target.score(), 0.75,
                        Map.of("matchedLabel", target.label(), "source", "lorebook"),
                        List.of("lore", "context"));
            }
            addLoreClaimNodes(state, build, weekTime, nodeId, searchableLoreText(entry), targets, "lorebook");
        }
    }

    private void addLoreConstraintDiagnostics(WorldSimState state, Build build, Instant weekTime,
                                              List<LorebookEntry> entries) {
        if (loreConstraintCompiler == null || loreConstraintValidator == null
                || entries == null || entries.isEmpty()) {
            return;
        }
        LoreConstraintManifest manifest = loreConstraintCompiler.compile(entries);
        LoreConstraintManifest.ValidationReport report = loreConstraintValidator.validate(manifest, state);
        LoreConstraintManifest.RecoveryScore recovery = report.recoveryScore();
        build.graph.meta("loreConstraintEntityCount", manifest.requiredEntities().size())
                .meta("loreConstraintRelationCount", manifest.requiredRelations().size())
                .meta("loreConstraintIssueCount", report.issues().size())
                .meta("loreConstraintRecoveryMacroF1", recovery.macroF1())
                .meta("loreConstraintRecoveryF1", recovery.inferredF1())
                .meta("loreConstraintRecoveredRelations", recovery.recoveredRelationCount());
        for (LoreConstraintManifest.ValidationIssue issue : report.issues()) {
            String nodeId = "lore.constraint." + safeId(issue.type().name() + "." + issue.key());
            if (!build.graph.containsEntity(nodeId)) {
                build.graph.addEntity(GraphEntity.builder(nodeId)
                        .type("lore_constraint_gap")
                        .label(issue.type().name().toLowerCase(Locale.ROOT) + ": " + issue.key())
                        .weight(clamp01(issue.confidence()))
                        .confidence(clamp01(issue.confidence()))
                        .tag("lore")
                        .tag("constraint")
                        .tag("validation")
                        .attribute("issueType", issue.type().name())
                        .attribute("constraintKey", issue.key())
                        .attribute("sourceKey", issue.sourceKey())
                        .attribute("message", issue.message())
                        .timestamp(weekTime)
                        .build());
            }
            recordLoreConstraintFact(state, issue);
        }
    }

    private void recordLoreConstraintFact(WorldSimState state, LoreConstraintManifest.ValidationIssue issue) {
        String atom = "LoreConstraint" + issue.type().name() + "(" + safeAtomArg(issue.key()) + ")";
        boolean exists = state.getWorldFacts().stream().anyMatch(fact -> atom.equals(fact.getAtomKey()));
        if (exists) {
            return;
        }
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey(atom)
                .confidence(clamp01(issue.confidence()))
                .observed(true)
                .week(state.getWeek())
                .runId(state.getSeed() + ":" + state.getWeek())
                .supportingFactKeys(List.of(issue.sourceKey()))
                .supportingRuleIds(List.of("lore.constraint.runtime"))
                .build());
    }

    private void addNpcLoreNodes(WorldSimState state, Build build, Instant weekTime,
                                 Map<String, LinkedHashSet<String>> mentionIndex) {
        if (knowledgeSource == null) {
            return;
        }
        Set<Long> sourceNpcIds = new TreeSet<>();
        for (SimAgent agent : state.getAgents().values()) {
            if (agent.getSourceNpcId() != null) {
                sourceNpcIds.add(agent.getSourceNpcId());
            }
        }
        if (sourceNpcIds.isEmpty()) {
            return;
        }
        Map<Long, NPC> npcs = new HashMap<>();
        for (NPC npc : knowledgeSource.loadNpcs(sourceNpcIds)) {
            npcs.put(npc.getId(), npc);
        }
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent.getSourceNpcId() == null || !build.graph.containsEntity(agentId)) {
                continue;
            }
            NPC npc = npcs.get(agent.getSourceNpcId());
            String npcLore = npcLoreText(npc);
            if (npc == null || isBlank(npcLore)) {
                continue;
            }
            String nodeId = "lore.npc." + npc.getId();
            if (!build.graph.containsEntity(nodeId)) {
                build.graph.addEntity(GraphEntity.builder(nodeId)
                        .type("npc_lore")
                        .label(isBlank(npc.getName()) ? agent.getName() : npc.getName())
                        .weight(clamp01(0.35 + agent.getImportance() * 0.4 + (agent.isPersistent() ? 0.2 : 0.0)))
                        .tag("lore")
                        .tag("npc_lore")
                        .attribute("source", "npc_library")
                        .attribute("sourceNpcId", String.valueOf(npc.getId()))
                        .attribute("creatureType", npc.getCreatureType())
                        .attribute("alignment", npc.getAlignment())
                        .attribute("environment", npc.getEnvironment())
                        .attribute("worldStatus", npc.getWorldStatus())
                        .attribute("summary", compact(npcLore, 420))
                        .timestamp(weekTime)
                        .build());
            }
            addTaggedEdge(build, nodeId, agentId, "source_lore", 0.9, 0.95,
                    Map.of("sourceNpcId", String.valueOf(npc.getId()), "source", "npc_library"),
                    List.of("lore", "npc"));
            List<LoreTarget> npcTargets = matchLoreTargets(mentionIndex, npcLore);
            for (LoreTarget target : npcTargets.stream()
                    .filter(target -> !target.entityId().equals(agentId))
                    .limit(4).toList()) {
                addTaggedEdge(build, nodeId, target.entityId(), "lore_relevance",
                        Math.max(0.35, target.score() * 0.75), 0.65,
                        Map.of("matchedLabel", target.label(), "source", "npc_library"),
                        List.of("lore", "npc"));
            }
            addLoreClaimNodes(state, build, weekTime, nodeId, npcLore, npcTargets, "npc_library");
        }
    }

    private void addLoreClaimNodes(WorldSimState state, Build build, Instant weekTime, String sourceNodeId,
                                   String rawText, List<LoreTarget> rawTargets, String source) {
        if (isBlank(rawText) || rawTargets == null || rawTargets.isEmpty()) {
            return;
        }
        List<LoreTarget> targets = rawTargets.stream()
                .filter(target -> build.graph.containsEntity(target.entityId()))
                .limit(MAX_LORE_TARGETS_PER_ENTRY)
                .toList();
        if (targets.isEmpty()) {
            return;
        }
        String normalized = normalizeLoreText(rawText);
        int claimCounter = 0;
        claimCounter = addStatusContradictionClaims(state, build, weekTime, sourceNodeId, rawText,
                normalized, targets, source, claimCounter);

        List<ClaimRule> rules = List.of(
                new ClaimRule("historical_claim", "historical", "claims_about",
                        List.of("ancient", "legend", "myth", "founding", "once", "lost", "ruined", "old", "before the"),
                        0.55, false, false),
                new ClaimRule("location_claim", "location", "located_in",
                        List.of("located in", "based in", "hidden in", "buried in", "dwells in", "lair in"),
                        0.72, true, false),
                new ClaimRule("allegiance_claim", "allegiance", "serves",
                        List.of("serves", "sworn to", "loyal to", "ally of", "allied with", "agent of"),
                        0.68, true, false),
                new ClaimRule("relationship_claim", "opposition", "opposes",
                        List.of("opposes", "enemy of", "rival of", "at war with", "hates", "betrayed"),
                        0.66, true, false),
                new ClaimRule("relationship_claim", "lineage", "descended_from",
                        List.of("descended from", "heir of", "bloodline of", "child of", "son of", "daughter of"),
                        0.7, true, false),
                new ClaimRule("relationship_claim", "worship", "worships",
                        List.of("worships", "worship", "cult of", "priest of", "devoted to"),
                        0.62, true, true),
                new ClaimRule("relationship_claim", "artifact", "owns_artifact",
                        List.of("owns", "wields", "carries", "possesses", "bears"),
                        0.58, true, true)
        );

        for (ClaimRule rule : rules) {
            if (claimCounter >= MAX_CLAIMS_PER_LORE_NODE || !containsAny(normalized, rule.phrases())) {
                continue;
            }
            LoreTarget subject = chooseClaimSubject(build, targets, rule);
            if (subject == null) {
                continue;
            }
            LoreTarget object = rule.requiresObject()
                    ? chooseClaimObject(build, targets, subject, rule, rawText, sourceNodeId, weekTime)
                    : null;
            if (rule.requiresObject() && object == null) {
                continue;
            }
            String claimId = sourceNodeId + ".claim." + claimCounter + "." + safeId(rule.claimKind());
            if (build.graph.containsEntity(claimId)) {
                claimCounter++;
                continue;
            }
            addClaimNode(build, weekTime, sourceNodeId, claimId, rule, subject, object,
                    compact(rawText, 240), source);
            claimCounter++;
        }
    }

    private int addStatusContradictionClaims(WorldSimState state, Build build, Instant weekTime,
                                             String sourceNodeId, String rawText, String normalized,
                                             List<LoreTarget> targets, String source, int claimCounter) {
        boolean saysDead = containsAny(normalized, List.of("dead", "slain", "killed", "murdered", "deceased", "executed"));
        boolean saysAlive = containsAny(normalized, List.of("alive", "living", "survived", "still lives", "not dead"));
        if (!saysDead && !saysAlive) {
            return claimCounter;
        }
        for (LoreTarget target : targets) {
            if (claimCounter >= MAX_CLAIMS_PER_LORE_NODE) {
                return claimCounter;
            }
            SimAgent agent = state.getAgents().get(target.entityId());
            if (agent == null) {
                continue;
            }
            boolean contradiction = (saysDead && agent.isActive())
                    || (saysAlive && agent.getStatus() == AgentStatus.DEAD);
            if (!contradiction) {
                continue;
            }
            ClaimRule rule = new ClaimRule("contradiction_claim", "status_contradiction", "contradicts",
                    List.of(), 0.82, true, false);
            String claimId = sourceNodeId + ".claim." + claimCounter + ".contradiction";
            if (build.graph.containsEntity(claimId)) {
                claimCounter++;
                continue;
            }
            addClaimNode(build, weekTime, sourceNodeId, claimId, rule, target, target,
                    compact(rawText, 240), source);
            claimCounter++;
        }
        return claimCounter;
    }

    private void addClaimNode(Build build, Instant weekTime, String sourceNodeId, String claimId,
                              ClaimRule rule, LoreTarget subject, LoreTarget object,
                              String summary, String source) {
        String label = object == null
                ? rule.claimKind() + " claim about " + subject.label()
                : rule.claimKind() + " claim: " + subject.label() + " -> " + object.label();
        build.graph.addEntity(GraphEntity.builder(claimId)
                .type(rule.nodeType())
                .label(label)
                .weight(clamp01(rule.confidence()))
                .confidence(clamp01(rule.confidence()))
                .tag("lore")
                .tag("claim")
                .tag(rule.claimKind())
                .attribute("source", source)
                .attribute("sourceNodeId", sourceNodeId)
                .attribute("subjectId", subject.entityId())
                .attribute("subjectLabel", subject.label())
                .attribute("objectId", object == null ? null : object.entityId())
                .attribute("objectLabel", object == null ? null : object.label())
                .attribute("claimKind", rule.claimKind())
                .attribute("relationType", rule.relationType())
                .attribute("summary", summary)
                .timestamp(weekTime)
                .build());
        addTaggedEdge(build, sourceNodeId, claimId, "asserts_claim", rule.confidence(), 0.85,
                Map.of("claimKind", rule.claimKind(), "source", source), List.of("lore", "claim"));
        addTaggedEdge(build, claimId, subject.entityId(), "claims_about", rule.confidence(), 0.85,
                Map.of("claimKind", rule.claimKind(), "source", source), List.of("lore", "claim"));
        if (object != null) {
            Map<String, Object> relationAttrs = new LinkedHashMap<>();
            relationAttrs.put("claimId", claimId);
            relationAttrs.put("claimKind", rule.claimKind());
            relationAttrs.put("source", source);
            relationAttrs.put("sourceNodeId", sourceNodeId);
            addTaggedEdge(build, subject.entityId(), object.entityId(), rule.relationType(),
                    rule.confidence(), Math.max(0.5, rule.confidence() - 0.1), relationAttrs,
                    List.of("lore", "claim", rule.claimKind()));
        }
    }

    private LoreTarget chooseClaimSubject(Build build, List<LoreTarget> targets, ClaimRule rule) {
        if ("location".equals(rule.claimKind())) {
            return targets.stream().filter(target -> !isPlaceNode(build, target.entityId())).findFirst()
                    .orElse(targets.get(0));
        }
        return targets.stream().filter(target -> !isPlaceNode(build, target.entityId())).findFirst()
                .orElse(targets.get(0));
    }

    private LoreTarget chooseClaimObject(Build build, List<LoreTarget> targets, LoreTarget subject,
                                         ClaimRule rule, String rawText, String sourceNodeId, Instant weekTime) {
        if ("located_in".equals(rule.relationType())) {
            return targets.stream()
                    .filter(target -> !target.entityId().equals(subject.entityId()))
                    .filter(target -> isPlaceNode(build, target.entityId()))
                    .findFirst().orElse(null);
        }
        if ("serves".equals(rule.relationType())) {
            return targets.stream()
                    .filter(target -> !target.entityId().equals(subject.entityId()))
                    .filter(target -> isOrganizationNode(build, target.entityId()))
                    .findFirst()
                    .orElse(firstOtherTarget(targets, subject));
        }
        if ("worships".equals(rule.relationType())) {
            LoreTarget existing = firstOtherTarget(targets, subject);
            return existing != null ? existing : extractConceptTarget(build, rawText, "deity", sourceNodeId, weekTime);
        }
        if ("owns_artifact".equals(rule.relationType())) {
            LoreTarget existing = firstOtherTarget(targets, subject);
            return existing != null ? existing : extractConceptTarget(build, rawText, "artifact", sourceNodeId, weekTime);
        }
        return firstOtherTarget(targets, subject);
    }

    private LoreTarget firstOtherTarget(List<LoreTarget> targets, LoreTarget subject) {
        return targets.stream().filter(target -> !target.entityId().equals(subject.entityId()))
                .findFirst().orElse(null);
    }

    private LoreTarget extractConceptTarget(Build build, String rawText, String conceptType,
                                            String sourceNodeId, Instant weekTime) {
        Pattern pattern = "deity".equals(conceptType)
                ? Pattern.compile("(?i)(?:worships|worship|cult of|priest of|devoted to)\\s+(?:the\\s+)?([A-Z][A-Za-z0-9' -]{2,48})")
                : Pattern.compile("(?i)(?:owns|wields|carries|possesses|bears)\\s+(?:the\\s+)?([A-Z][A-Za-z0-9' -]{2,56})");
        Matcher matcher = pattern.matcher(rawText == null ? "" : rawText);
        if (!matcher.find()) {
            return null;
        }
        String label = compact(matcher.group(1), 60)
                .replaceAll("\\b(in|of|and|with|that|who|which)\\b.*$", "")
                .trim();
        if (label.length() < 3) {
            return null;
        }
        String nodeId = "concept." + conceptType + "." + safeId(label);
        if (!build.graph.containsEntity(nodeId)) {
            build.graph.addEntity(GraphEntity.builder(nodeId)
                    .type(conceptType)
                    .label(label)
                    .weight(0.45)
                    .confidence(0.55)
                    .tag("lore")
                    .tag("concept")
                    .attribute("sourceNodeId", sourceNodeId)
                    .attribute("conceptType", conceptType)
                    .timestamp(weekTime)
                    .build());
        }
        return new LoreTarget(nodeId, label, 0.55);
    }

    private boolean isPlaceNode(Build build, String entityId) {
        String type = build.graph.entity(entityId).map(GraphEntity::type).orElse("");
        return "region".equals(type) || "settlement".equals(type);
    }

    private boolean isOrganizationNode(Build build, String entityId) {
        String type = build.graph.entity(entityId).map(GraphEntity::type).orElse("");
        return "faction".equals(type) || "house".equals(type);
    }

    private boolean containsAny(String normalizedText, List<String> phrases) {
        String text = " " + normalizedText + " ";
        for (String phrase : phrases) {
            String normalizedPhrase = normalizeLoreText(phrase);
            if (!normalizedPhrase.isEmpty() && text.contains(" " + normalizedPhrase + " ")) {
                return true;
            }
        }
        return false;
    }

    private String safeId(String raw) {
        String safe = normalizeLoreText(raw).replace(' ', '_');
        return safe.isEmpty() ? "unknown" : safe;
    }

    private String safeAtomArg(String raw) {
        String safe = raw == null ? "unknown" : raw.replaceAll("[^A-Za-z0-9_.|:-]", "_");
        return safe.isBlank() ? "unknown" : safe;
    }

    private record ClaimRule(String nodeType, String claimKind, String relationType,
                             List<String> phrases, double confidence,
                             boolean requiresObject, boolean allowsConceptObject) {}

    private Map<String, LinkedHashSet<String>> buildLoreMentionIndex(WorldSimState state) {
        Map<String, LinkedHashSet<String>> mentions = new LinkedHashMap<>();
        for (String id : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(id);
            addMention(mentions, id, agent.getName());
            addMention(mentions, id, agent.getId());
        }
        for (String id : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(id);
            addMention(mentions, id, faction.getName());
            addMention(mentions, id, faction.getId());
        }
        for (String id : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(id);
            addMention(mentions, id, region.getName());
            addMention(mentions, id, region.getId());
        }
        for (String id : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(id);
            addMention(mentions, id, settlement.getName());
            addMention(mentions, id, settlement.getId());
        }
        for (String id : state.sortedLoreObjectIds()) {
            SimLoreObject object = state.getLoreObjects().get(id);
            if (object != null) {
                addMention(mentions, id, object.getName());
                addMention(mentions, id, object.getId());
            }
        }
        for (String id : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(id);
            addMention(mentions, id, rumor.getSummary());
        }
        for (String id : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(id);
            addMention(mentions, id, secret.getTitle());
        }
        return mentions;
    }

    private void addMention(Map<String, LinkedHashSet<String>> mentions, String entityId, String rawLabel) {
        if (isBlank(entityId) || isBlank(rawLabel)) {
            return;
        }
        String normalized = normalizeLoreText(rawLabel);
        if (normalized.length() < 4) {
            return;
        }
        mentions.computeIfAbsent(entityId, ignored -> new LinkedHashSet<>()).add(rawLabel.trim());
    }

    private List<LoreTarget> matchLoreTargets(Map<String, LinkedHashSet<String>> mentionIndex, String rawText) {
        if (isBlank(rawText)) {
            return List.of();
        }
        String text = " " + normalizeLoreText(rawText) + " ";
        List<LoreTarget> matches = new ArrayList<>();
        for (Map.Entry<String, LinkedHashSet<String>> entry : mentionIndex.entrySet()) {
            LoreTarget best = null;
            for (String label : entry.getValue()) {
                String normalized = normalizeLoreText(label);
                if (normalized.length() < 4) {
                    continue;
                }
                if (text.contains(" " + normalized + " ")) {
                    double score = Math.min(1.0, 0.45 + normalized.length() / 80.0);
                    if (best == null || score > best.score()) {
                        best = new LoreTarget(entry.getKey(), label, score);
                    }
                }
            }
            if (best != null) {
                matches.add(best);
            }
        }
        matches.sort(Comparator.comparingDouble(LoreTarget::score).reversed()
                .thenComparing(LoreTarget::entityId));
        return matches;
    }

    private String searchableLoreText(LorebookEntry entry) {
        return String.join(" ",
                entry.getKeys() == null ? "" : entry.getKeys().replace(',', ' '),
                entry.getSecondaryKeys() == null ? "" : entry.getSecondaryKeys().replace(',', ' '),
                entry.getContent() == null ? "" : entry.getContent(),
                entry.getComment() == null ? "" : entry.getComment());
    }

    private String npcLoreText(NPC npc) {
        if (npc == null) {
            return "";
        }
        return String.join(" ",
                nullToEmpty(npc.getName()),
                nullToEmpty(npc.getDescription()),
                nullToEmpty(npc.getDescriptionVisual()),
                nullToEmpty(npc.getBeforeCombat()),
                nullToEmpty(npc.getDuringCombat()),
                nullToEmpty(npc.getMorale()),
                nullToEmpty(npc.getOrganization()),
                nullToEmpty(npc.getEnvironment()),
                nullToEmpty(npc.getNote()));
    }

    private String loreLabel(LorebookEntry entry, Lorebook book) {
        if (!isBlank(entry.getKeys())) {
            return entry.getKeys().split(",")[0].trim();
        }
        if (book != null && !isBlank(book.getName())) {
            return book.getName() + " entry " + entry.getId();
        }
        return "Lore entry " + entry.getId();
    }

    private String normalizeLoreText(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String compact(String text, int maxLen) {
        if (isBlank(text)) {
            return "";
        }
        String compacted = text.replaceAll("\\s+", " ").trim();
        return compacted.length() <= maxLen ? compacted : compacted.substring(0, maxLen - 3) + "...";
    }

    private String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record LoreTarget(String entityId, String label, double score) {}

    private record PruneCounts(int graphEntities, int graphRelations, int worldFacts,
                               int rumorBeliefs, int secretOpinions) {
        int totalStatePruned() {
            return worldFacts + rumorBeliefs + secretOpinions;
        }
    }

    // ------------------------------------------------------------------
    // Pruning
    // ------------------------------------------------------------------

    private void pruneReasoningState(WorldSimState state, Build build, GraphSnapshot snapshot,
                                     GameSettings.GraphReasoning settings) {
        double floor = clamp01(settings.getPruneConfidenceFloor());
        double staleWeeks = Math.max(0.0, settings.getPruneStalenessWeeks());
        Instant cutoff = WEEK_EPOCH.plus(Duration.ofDays(
                (long) Math.floor((state.getWeek() - staleWeeks) * 7.0)));

        PruneResult graphSelection = GraphPruner.builder()
                .confidence(floor)
                .staleness(cutoff)
                .build()
                .evaluate(build.graph);
        int worldFactsPruned = pruneWorldFacts(state, snapshot, floor, staleWeeks);
        OpinionPruner opinionPruner = new OpinionPruner(new PrunePolicy(
                floor, Math.max(0.0, 1.0 - floor), floor, true));
        int rumorBeliefsPruned = pruneRumorBeliefs(state, opinionPruner, floor, staleWeeks);
        int secretOpinionsPruned = pruneSecretOpinions(state, opinionPruner, floor, staleWeeks);

        PruneCounts counts = new PruneCounts(graphSelection.entityIds().size(),
                graphSelection.relationIds().size(), worldFactsPruned,
                rumorBeliefsPruned, secretOpinionsPruned);
        snapshot.getUnifiedGraphMeta().put("pruneConfidenceFloor", floor);
        snapshot.getUnifiedGraphMeta().put("pruneStalenessWeeks", staleWeeks);
        snapshot.getUnifiedGraphMeta().put("graphPruneEntityCount", counts.graphEntities());
        snapshot.getUnifiedGraphMeta().put("graphPruneRelationCount", counts.graphRelations());
        snapshot.getUnifiedGraphMeta().put("worldFactsPruned", counts.worldFacts());
        snapshot.getUnifiedGraphMeta().put("rumorBeliefsPruned", counts.rumorBeliefs());
        snapshot.getUnifiedGraphMeta().put("secretOpinionsPruned", counts.secretOpinions());
        if (!graphSelection.isEmpty()) {
            snapshot.getUnifiedGraphMeta().put("graphPruneEntityIds",
                    graphSelection.entityIds().stream().sorted().limit(24).toList());
            snapshot.getUnifiedGraphMeta().put("graphPruneRelationIds",
                    graphSelection.relationIds().stream().sorted().limit(24).toList());
        }
        if (counts.totalStatePruned() > 0) {
            state.getFeedback().add("reasoningPrunePressure", counts.totalStatePruned() * 0.01);
        }
    }

    private int pruneWorldFacts(WorldSimState state, GraphSnapshot snapshot,
                                double floor, double staleWeeks) {
        List<WorldFact> facts = state.getWorldFacts();
        if (facts == null || facts.isEmpty()) {
            return 0;
        }
        Set<String> removedAtoms = new LinkedHashSet<>();
        List<WorldFact> kept = new ArrayList<>();
        for (WorldFact fact : facts) {
            if (shouldPruneWorldFact(state, fact, floor, staleWeeks)) {
                if (fact != null && fact.getAtomKey() != null) {
                    removedAtoms.add(fact.getAtomKey());
                }
            } else {
                kept.add(fact);
            }
        }
        if (!removedAtoms.isEmpty()) {
            state.setWorldFacts(kept);
            snapshot.getDerivedFacts().removeIf(fact -> fact != null
                    && removedAtoms.contains(fact.getAtomKey()));
        }
        return removedAtoms.size();
    }

    private boolean shouldPruneWorldFact(WorldSimState state, WorldFact fact,
                                         double floor, double staleWeeks) {
        if (fact == null || isBlank(fact.getAtomKey())) {
            return true;
        }
        if (clamp01(fact.getConfidence()) < floor) {
            return true;
        }
        return state.getWeek() - fact.getWeek() > staleWeeks;
    }

    private int pruneRumorBeliefs(WorldSimState state, OpinionPruner pruner,
                                  double floor, double staleWeeks) {
        int removed = 0;
        List<String> emptyAgentRows = new ArrayList<>();
        for (String agentId : sortedKeys(state.getRumorBeliefs())) {
            Map<String, RumorBelief> row = state.getRumorBeliefs().get(agentId);
            if (row == null || row.isEmpty()) {
                emptyAgentRows.add(agentId);
                continue;
            }
            int before = row.size();
            row.entrySet().removeIf(entry -> shouldPruneRumorBelief(
                    state, pruner, floor, staleWeeks, agentId, entry.getKey(), entry.getValue()));
            removed += before - row.size();
            if (row.isEmpty()) {
                emptyAgentRows.add(agentId);
            }
        }
        emptyAgentRows.forEach(state.getRumorBeliefs()::remove);
        return removed;
    }

    private boolean shouldPruneRumorBelief(WorldSimState state, OpinionPruner pruner,
                                           double floor, double staleWeeks, String agentId,
                                           String rumorId, RumorBelief belief) {
        if (belief == null) {
            return true;
        }
        OpinionPruner.Decision decision = pruner.decide(
                "rumor:" + agentId + ":" + rumorId, toLibraryOpinion(belief.getOpinion()));
        if (!decision.shouldPrune() || hasMeaningfulDisbelief(belief.getOpinion(), floor)
                || belief.getState() == RumorBelief.State.Spreader) {
            return false;
        }
        if (!belief.isHeard()) {
            return true;
        }
        int heardWeek = belief.getHeardWeek() == null ? 0 : belief.getHeardWeek();
        return state.getWeek() - heardWeek > staleWeeks;
    }

    private int pruneSecretOpinions(WorldSimState state, OpinionPruner pruner,
                                    double floor, double staleWeeks) {
        int removed = 0;
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            if (secret == null || secret.getKnownBy() == null || secret.getKnownBy().isEmpty()) {
                continue;
            }
            int before = secret.getKnownBy().size();
            secret.getKnownBy().entrySet().removeIf(entry -> shouldPruneSecretOpinion(
                    state, pruner, floor, staleWeeks, secretId, entry.getKey(), entry.getValue()));
            removed += before - secret.getKnownBy().size();
        }
        return removed;
    }

    private boolean shouldPruneSecretOpinion(WorldSimState state, OpinionPruner pruner,
                                             double floor, double staleWeeks, String secretId,
                                             String agentId, SecretKnowledge knowledge) {
        if (knowledge == null) {
            return true;
        }
        OpinionPruner.Decision decision = pruner.decide(
                "secret:" + agentId + ":" + secretId, toLibraryOpinion(knowledge.getOpinion()));
        if (!decision.shouldPrune() || hasMeaningfulDisbelief(knowledge.getOpinion(), floor)
                || knowledge.getSuspicion() >= floor) {
            return false;
        }
        return state.getWeek() - knowledge.getLastUpdatedWeek() > staleWeeks;
    }

    private Opinion toLibraryOpinion(SimOpinion opinion) {
        if (opinion == null) {
            return Opinion.vacuous();
        }
        double belief = clamp01(opinion.getBelief());
        double disbelief = clamp01(opinion.getDisbelief());
        double uncertainty = clamp01(1.0 - belief - disbelief);
        return new Opinion(belief, disbelief, uncertainty, clamp01(opinion.getBaseRate()));
    }

    private boolean hasMeaningfulDisbelief(SimOpinion opinion, double floor) {
        return opinion != null && clamp01(opinion.getDisbelief()) >= floor;
    }

    // ------------------------------------------------------------------
    // PSL propagation
    // ------------------------------------------------------------------

    private boolean withinGroundBudget(WorldSimState state, Build build, GameSettings.GraphReasoning settings) {
        int activeRumors = state.getRumors().size();
        int secrets = state.getIntrigueSecrets().size();
        long estimate = (long) build.trustEdges.size() * Math.max(1, activeRumors)
                + (long) build.fearEdges.size() * Math.max(1, activeRumors)
                + (long) build.closeEdges.size() * Math.max(1, secrets)
                + (long) build.suspicionEdges.size() * Math.max(1, build.secretSubjectEdges.size())
                + (long) state.getAgents().size() * (activeRumors + secrets);
        return estimate <= settings.getPslMaxGroundRules();
    }

    private void runPslPropagation(WorldSimState state, Build build, GraphSnapshot snapshot,
                                   GameSettings.GraphReasoning settings) {
        PslProgram program = new PslProgram();
        program.addRule(String.format(Locale.ROOT,
                "%.3f: Trusts(X, Y) & Believes(X, R) -> Believes(Y, R) ^2", settings.getTrustSpreadWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: Gossips(X, Y) & Believes(X, R) -> Believes(Y, R) ^2", settings.getRumorSpreadWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: Fears(X, Y) & Believes(Y, R) -> Believes(X, R) ^2", settings.getFearSpreadWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: Knows(X, S) & Close(X, Y) -> Suspects(Y, S) ^2", settings.getSecretLeakWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: SuspiciousOf(X, Y) & SecretAbout(S, Y) -> Suspects(X, S) ^2",
                settings.getSuspicionFromSecretWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: !Believes(X, R) ^2", settings.getSkepticPriorWeight()));
        program.addRule(String.format(Locale.ROOT,
                "%.3f: !Suspects(X, S) ^2", settings.getSkepticPriorWeight()));
        program.declareClosed("Trusts", 2);
        program.declareClosed("Gossips", 2);
        program.declareClosed("Fears", 2);
        program.declareClosed("Close", 2);
        program.declareClosed("Knows", 2);
        program.declareClosed("SuspiciousOf", 2);
        program.declareClosed("SecretAbout", 2);

        for (String[] edge : build.trustEdges) {
            program.observe("Trusts", Double.parseDouble(edge[2]),
                    build.constant(edge[0]), build.constant(edge[1]));
        }
        for (String[] edge : build.closeEdges) {
            program.observe("Close", Double.parseDouble(edge[2]),
                    build.constant(edge[0]), build.constant(edge[1]));
        }
        for (String[] edge : build.fearEdges) {
            program.observe("Fears", Double.parseDouble(edge[2]),
                    build.constant(edge[0]), build.constant(edge[1]));
        }
        for (String[] edge : build.suspicionEdges) {
            program.observe("SuspiciousOf", Double.parseDouble(edge[2]),
                    build.constant(edge[0]), build.constant(edge[1]));
        }
        for (String[] edge : build.secretSubjectEdges) {
            program.observe("SecretAbout", 1.0, build.constant(edge[0]), build.constant(edge[1]));
        }
        // Gossip channel: co-located agents in gossip-heavy regions.
        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            if (region.getLocalGossipHeat() < 0.3) {
                continue;
            }
            List<String> locals = state.sortedAgentIds().stream()
                    .filter(id -> state.getAgents().get(id).isActive()
                            && regionId.equals(state.getAgents().get(id).getLocationId()))
                    .limit(8)
                    .toList();
            for (int i = 0; i < locals.size(); i++) {
                for (int j = 0; j < locals.size(); j++) {
                    if (i != j) {
                        program.observe("Gossips", clamp01(region.getLocalGossipHeat()),
                                build.constant(locals.get(i)), build.constant(locals.get(j)));
                    }
                }
            }
        }

        List<String> activeAgents = state.sortedAgentIds().stream()
                .filter(id -> state.getAgents().get(id).isActive()).toList();
        for (String rumorId : state.sortedRumorIds()) {
            String rumorConstant = build.constant(rumorId);
            for (String agentId : activeAgents) {
                RumorBelief belief = state.getRumorBeliefs()
                        .getOrDefault(agentId, Map.of()).get(rumorId);
                if (belief != null && belief.isHeard()) {
                    program.observe("Believes", clamp01(belief.getOpinion().expectation()),
                            build.constant(agentId), rumorConstant);
                } else {
                    program.target("Believes", build.constant(agentId), rumorConstant);
                }
            }
        }
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            String secretConstant = build.constant(secretId);
            for (String agentId : activeAgents) {
                if (secret.getHolderIds().contains(agentId)) {
                    program.observe("Knows", 1.0, build.constant(agentId), secretConstant);
                } else {
                    SecretKnowledge knowledge = secret.getKnownBy().get(agentId);
                    if (knowledge != null && knowledge.getOpinion().expectation() > 0.3) {
                        program.observe("Knows", clamp01(knowledge.getOpinion().expectation()),
                                build.constant(agentId), secretConstant);
                    } else {
                        program.target("Suspects", build.constant(agentId), secretConstant);
                    }
                }
            }
        }

        HlMrfMapInference.Result result = HlMrfMapInference.solve(program);
        snapshot.setGroundRuleCount(result.groundRules().size());

        int counter = 0;
        List<GraphSnapshot.Influence> traceCandidates = new ArrayList<>();
        Map<String, String> pslKeysByInfluenceId = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : new TreeMap<>(result.values()).entrySet()) {
            String key = entry.getKey();
            double value = entry.getValue();
            if (value < 0.15) {
                continue;
            }
            boolean believes = key.startsWith("Believes(");
            boolean suspects = key.startsWith("Suspects(");
            if (!believes && !suspects) {
                continue;
            }
            String[] args = key.substring(key.indexOf('(') + 1, key.length() - 1).split(",\\s*");
            if (args.length != 2) {
                continue;
            }
            String agentId = build.constantToId.get(args[0]);
            String subjectId = build.constantToId.get(args[1]);
            if (agentId == null || subjectId == null) {
                continue;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            GraphSnapshot.Influence influence = GraphSnapshot.Influence.builder()
                    .id("inf." + state.getWeek() + "." + (counter++))
                    .sourceNodeId(subjectId)
                    .targetAgentId(agentId)
                    .targetAgentName(agent.getName())
                    .informationKind(believes ? "rumor" : "secret")
                    .rumorId(believes ? subjectId : null)
                    .secretId(suspects ? subjectId : null)
                    .knowledge(value)
                    .affectedness(value)
                    .rationale(List.of(believes ? "psl belief propagation" : "psl secret leakage"))
                    .tags(List.of("psl"))
                    .build();
            if (believes) {
                RumorBelief existing = state.getRumorBeliefs()
                        .getOrDefault(agentId, Map.of()).get(subjectId);
                if (existing == null || !existing.isHeard()) {
                    snapshot.getInformationUpdates().add(influence);
                }
            } else {
                snapshot.getSecretUpdates().add(influence);
            }
            snapshot.getInfluenceResults().add(influence);
            traceCandidates.add(influence);
            pslKeysByInfluenceId.put(influence.getId(), key);
        }
        attachPslTraces(result, build, settings, traceCandidates, pslKeysByInfluenceId);
    }

    /**
     * Attach rendered PSL MAP → KKT reasoning traces to the strongest influences of the week
     * (kompile-graph-reasoning reasoning-trace port): which ground rules pushed this belief,
     * from which observed atoms, in LLM-ready text with sim entity ids restored.
     */
    private void attachPslTraces(HlMrfMapInference.Result result, Build build,
                                 GameSettings.GraphReasoning settings,
                                 List<GraphSnapshot.Influence> influences,
                                 Map<String, String> pslKeysByInfluenceId) {
        int traceCount = Math.min(Math.max(0, settings.getPslTraceCount()), influences.size());
        if (traceCount == 0) {
            return;
        }
        List<GraphSnapshot.Influence> strongest = influences.stream()
                .sorted(Comparator.comparingDouble((GraphSnapshot.Influence i) -> -i.getKnowledge())
                        .thenComparing(GraphSnapshot.Influence::getId))
                .limit(traceCount)
                .toList();
        for (GraphSnapshot.Influence influence : strongest) {
            String pslKey = pslKeysByInfluenceId.get(influence.getId());
            if (pslKey == null) {
                continue;
            }
            ReasoningTrace trace = PslTraceAdapter.toTrace(result, pslKey, 10.0);
            String rendered = ReasoningTraceRenderer.toLlmContext(trace, 10);
            influence.setTraceContext(compact(translatePslConstants(rendered, build), 700));
        }
    }

    /** Replace PSL constants (n0, n1, …) with the sim entity ids they stand for. */
    private String translatePslConstants(String rendered, Build build) {
        Matcher matcher = Pattern.compile("\\bn[0-9]+\\b").matcher(rendered);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb, Matcher.quoteReplacement(
                    build.constantToId.getOrDefault(matcher.group(), matcher.group())));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Deterministic non-PSL fallback: trust-weighted spread that keeps walking outward,
     * losing a fixed share at every relationship it crosses. There is no hop limit —
     * news stops where it gets too faint to be worth repeating, which is nearer for a
     * half-believed rumour than for one its first hearer is certain of.
     */
    private void runFallbackPropagation(WorldSimState state, GraphSnapshot snapshot) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        double hopDecay = settings.getPropagationHopDecay();
        double knowledgeFloor = settings.getPropagationKnowledgeFloor();
        int hopBudget = SimMath.hopBudget(hopDecay, knowledgeFloor, state.getAgents().size());
        int counter = 0;
        for (String rumorId : state.sortedRumorIds()) {
            for (String spreaderId : sortedKeys(state.getRumorBeliefs())) {
                RumorBelief spreaderBelief = state.getRumorBeliefs().get(spreaderId).get(rumorId);
                if (spreaderBelief == null || spreaderBelief.getState() != RumorBelief.State.Spreader) {
                    continue;
                }
                // Breadth-first over relationships, sorted at every level so the walk —
                // and the influence ids it hands out — replay identically from the seed.
                Set<String> reached = new LinkedHashSet<>();
                reached.add(spreaderId);
                List<Carrier> frontier = new ArrayList<>();
                frontier.add(new Carrier(spreaderId, spreaderBelief.getOpinion().expectation(),
                        List.of(spreaderId)));
                for (int hop = 0; hop < hopBudget && !frontier.isEmpty(); hop++) {
                    List<Carrier> next = new ArrayList<>();
                    for (Carrier carrier : frontier) {
                        Map<String, RelationshipVector> row = state.getRelationships().get(carrier.id());
                        if (row == null) {
                            continue;
                        }
                        for (String listenerId : sortedKeys(row)) {
                            if (reached.contains(listenerId)) {
                                continue;
                            }
                            SimAgent listener = state.getAgents().get(listenerId);
                            if (listener == null || !listener.isActive()) {
                                continue;
                            }
                            double trust = row.get(listenerId).getTrust();
                            if (trust <= settings.getPropagationTrustGate()) {
                                continue;
                            }
                            double knowledge = clamp01(carrier.strength() * trust
                                    * settings.getPropagationUptakeShare());
                            if (knowledge < knowledgeFloor) {
                                continue;
                            }
                            reached.add(listenerId);
                            List<String> path = new ArrayList<>(carrier.path());
                            path.add(listenerId);
                            // Passing it on costs the same share again, so the next hop
                            // starts from what this listener actually took away.
                            next.add(new Carrier(listenerId, knowledge * hopDecay, path));

                            RumorBelief listenerBelief = state.getRumorBeliefs()
                                    .getOrDefault(listenerId, Map.of()).get(rumorId);
                            if (listenerBelief != null && listenerBelief.isHeard()) {
                                continue;
                            }
                            snapshot.getInformationUpdates().add(GraphSnapshot.Influence.builder()
                                    .id("inf." + state.getWeek() + "." + (counter++))
                                    .sourceNodeId(carrier.id())
                                    .targetAgentId(listenerId)
                                    .targetAgentName(listener.getName())
                                    .informationKind("rumor")
                                    .rumorId(rumorId)
                                    .knowledge(knowledge)
                                    .affectedness(knowledge)
                                    .graphDistance(hop + 1)
                                    .path(List.copyOf(path))
                                    .rationale(List.of("fallback trust spread"))
                                    .tags(List.of("fallback"))
                                    .build());
                        }
                    }
                    frontier = next;
                }
            }
        }
    }

    /** One agent mid-walk in the fallback spread: who holds it, how much of it survived, how it got there. */
    private record Carrier(String id, double strength, List<String> path) {
    }

    // ------------------------------------------------------------------
    // Claim verification: Belnap marking, per-claim inconsistency, lore-claim dossiers
    // (kompile-graph-reasoning reasoning-trace & claim-verification port)
    // ------------------------------------------------------------------

    /**
     * Grade how contradictory the world-fact store is (Belnap T/F/B/U marking → contension),
     * report the most conflicted atoms with blame and minimal-repair hints, and weigh graph
     * evidence for and against contested lore claims via {@link DossierBuilder}. Pure and
     * deterministic: everything derives from the sorted fact store and the built graph.
     */
    private void runClaimVerification(WorldSimState state, Build build, GraphSnapshot snapshot,
                                      GameSettings.GraphReasoning settings) {
        Instant weekTime = WEEK_EPOCH.plus(Duration.ofDays(7L * state.getWeek()));
        List<Fact> facts = new ArrayList<>();
        FactStore factStore = new FactStore();
        state.getWorldFacts().stream()
                .filter(fact -> fact.getAtomKey() != null && !fact.getAtomKey().isBlank())
                .sorted(Comparator.comparing(WorldFact::getAtomKey))
                .forEach(worldFact -> {
                    Fact fact = Fact.soft(worldFact.getAtomKey(), clamp01(worldFact.getValue()),
                            worldFact.getRunId() == null ? "worldsim" : worldFact.getRunId(), weekTime);
                    facts.add(fact);
                    factStore.assertFact(fact);
                });

        MarkingResult marking = BelnapMarking.mark(facts, settings.getBeliefEvidenceThreshold());
        snapshot.setBeliefContension(round3(InconsistencyMeasures.contensionLike(marking)));
        snapshot.setBeliefConflictCount(marking.bCount());

        int cap = Math.max(0, settings.getMaxClaimReportsPerWeek());
        List<GraphSnapshot.ClaimInconsistencyReport> reports = new ArrayList<>();
        marking.byCanonicalAtom().entrySet().stream()
                .filter(entry -> entry.getValue() == Mark.B)
                .map(Map.Entry::getKey)
                .sorted()
                .limit(cap)
                .forEach(claimAtom -> {
                    String rawClaimAtom = facts.stream()
                            .map(Fact::atomKey)
                            .filter(atomKey -> BelnapMarking.ParsedAtom.parse(atomKey)
                                    .canonicalKey().equals(claimAtom))
                            .findFirst()
                            .orElse(claimAtom);
                    InconsistencyReport report = ClaimNeighborhoodInconsistency.assess(
                            rawClaimAtom, facts, Math.max(1, settings.getClaimReportRadius()));
                    reports.add(GraphSnapshot.ClaimInconsistencyReport.builder()
                            .claimAtom(claimAtom)
                            .contension(round3(report.contension()))
                            .blame(report.blameOfClaim())
                            .conflicts(report.conflictPairDescriptions().stream().limit(4).toList())
                            .minRepair(report.minRepair().stream().limit(4).toList())
                            .build());
                });
        snapshot.setClaimReports(reports);

        snapshot.setClaimDossiers(buildLoreClaimDossiers(build, snapshot, factStore, cap));
    }

    /** Evidence dossiers for the week's lore-claim edges: graph corroboration for and against. */
    private List<GraphSnapshot.ClaimDossierInsight> buildLoreClaimDossiers(Build build,
                                                                           GraphSnapshot snapshot,
                                                                           FactStore factStore,
                                                                           int cap) {
        Set<String> loreRelations = Set.of("located_in", "serves", "opposes", "descended_from",
                "worships", "owns_artifact", "contradicts");
        DossierBuilder dossierBuilder = new DossierBuilder();
        DossierAdjudicator dossierAdjudicator = new DossierAdjudicator();
        InMemoryInferredFactStore inferred = new InMemoryInferredFactStore();
        List<GraphSnapshot.ClaimDossierInsight> dossiers = new ArrayList<>();
        List<GraphSnapshot.Edge> claimEdges = snapshot.getEdges().stream()
                .filter(edge -> loreRelations.contains(edge.getType()))
                .filter(edge -> edge.getAttributes().get("claimId") != null
                        || edge.getTags().contains("claim"))
                .sorted(Comparator.comparing(edge -> edge.getId() == null ? "" : edge.getId()))
                .limit(cap)
                .toList();
        for (GraphSnapshot.Edge edge : claimEdges) {
            ClaimDossier dossier = dossierBuilder.assess(build.graph, edge.getFrom(), edge.getType(),
                    edge.getTo(), factStore, inferred, null, null);
            AdjudicatedVerdict adjudicated = dossierAdjudicator.adjudicate(dossier, 0.5);
            double blendedScore = clamp01(dossier.fusedScore() * 0.6 + adjudicated.strength() * 0.4);
            dossiers.add(GraphSnapshot.ClaimDossierInsight.builder()
                    .subjectId(edge.getFrom())
                    .predicate(edge.getType())
                    .objectId(edge.getTo())
                    .fusedScore(round3(blendedScore))
                    .supporting(dossier.supporting().stream().limit(3)
                            .map(DossierItem::description).toList())
                    .refuting(dossier.refuting().stream().limit(3)
                            .map(DossierItem::description).toList())
                    .build());
        }
        return dossiers;
    }

    // ------------------------------------------------------------------
    // FOL-style structured fact derivation
    // ------------------------------------------------------------------

    private void deriveStructuredFacts(WorldSimState state, GraphSnapshot snapshot) {
        List<WorldFact> derived = new ArrayList<>();
        String runId = state.getSeed() + ":" + state.getWeek();

        deriveLeverageChainFacts(state, derived, runId);
        // DoubleAgentRisk(x): multi-faction membership across tense factions.
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getFactionIds().size() < 2) {
                continue;
            }
            List<String> factionIds = agent.getFactionIds().stream().sorted().toList();
            outer:
            for (int i = 0; i < factionIds.size(); i++) {
                for (int j = i + 1; j < factionIds.size(); j++) {
                    var relation = state.getFactionRelations()
                            .get(factionIds.get(i) + "->" + factionIds.get(j));
                    var reverse = state.getFactionRelations()
                            .get(factionIds.get(j) + "->" + factionIds.get(i));
                    double tension = Math.max(relation != null ? relation.getTension() : 0.0,
                            reverse != null ? reverse.getTension() : 0.0);
                    if (tension > 0.5) {
                        derived.add(WorldFact.builder()
                                .atomKey("DoubleAgentRisk(" + agentId + ")")
                                .value(clamp01(tension))
                                .confidence(0.7)
                                .supportingFactKeys(List.of(
                                        "Member(" + agentId + "," + factionIds.get(i) + ")",
                                        "Member(" + agentId + "," + factionIds.get(j) + ")"))
                                .supportingRuleIds(List.of("fol.doubleAgentRisk"))
                                .runId(runId)
                                .week(state.getWeek())
                                .build());
                        break outer;
                    }
                }
            }
        }
        // ConflictOfInterest(x): faction allegiance vs household allegiance under tension.
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getFactionId() == null || agent.getHouseId() == null) {
                continue;
            }
            SimHouse house = state.getHouses().get(agent.getHouseId());
            if (house == null || house.getFactionId() == null
                    || house.getFactionId().equals(agent.getFactionId())) {
                continue;
            }
            var relation = state.getFactionRelations()
                    .get(agent.getFactionId() + "->" + house.getFactionId());
            if (relation != null && relation.getTension() > 0.4) {
                derived.add(WorldFact.builder()
                        .atomKey("ConflictOfInterest(" + agentId + ")")
                        .value(clamp01(relation.getTension()))
                        .confidence(0.75)
                        .supportingFactKeys(List.of(
                                "Member(" + agentId + "," + agent.getFactionId() + ")",
                                "Household(" + agentId + "," + agent.getHouseId() + ")"))
                        .supportingRuleIds(List.of("fol.conflictOfInterest"))
                        .runId(runId)
                        .week(state.getWeek())
                        .build());
            }
        }

        deriveLoreClaimFacts(state, snapshot, derived, runId);

        // Replace previous derived facts; keep observed evidence facts.
        List<WorldFact> kept = new ArrayList<>(state.getWorldFacts().stream()
                .filter(WorldFact::isObserved).toList());
        kept.addAll(derived);
        state.setWorldFacts(kept);
        snapshot.setDerivedFacts(new ArrayList<>(derived));
    }

    private void deriveLeverageChainFacts(WorldSimState state, List<WorldFact> derived, String runId) {
        InMemoryInferredFactStore store = new InMemoryInferredFactStore();
        Map<String, Double> obligationValues = new LinkedHashMap<>();
        for (String source : sortedKeys(state.getRelationships())) {
            Map<String, RelationshipVector> row = state.getRelationships().get(source);
            for (String target : sortedKeys(row)) {
                double obligation = row.get(target).getObligation();
                if (obligation < 0.55) {
                    continue;
                }
                String atomKey = "Obligation(" + source + "," + target + ")";
                obligationValues.put(atomKey, clamp01(obligation));
                store.store(InferredFact.of(atomKey, clamp01(obligation), List.of(),
                        List.of("observed.relationship.obligation"), runId, state.getWeek()));
            }
        }
        if (store.isEmpty()) {
            return;
        }
        List<QueryBinding> chains = ConjunctiveQueryEngine.query(List.of(
                new ConjunctiveQueryEngine.AtomPattern("Obligation", List.of("?a", "?b")),
                new ConjunctiveQueryEngine.AtomPattern("Obligation", List.of("?b", "?c"))),
                store, 5000);
        Set<String> emitted = new LinkedHashSet<>();
        for (QueryBinding chain : chains.stream()
                .sorted(Comparator.comparing(binding -> binding.get("a") + "|" + binding.get("b")
                        + "|" + binding.get("c")))
                .toList()) {
            String a = chain.get("a");
            String b = chain.get("b");
            String c = chain.get("c");
            if (isBlank(a) || isBlank(b) || isBlank(c) || c.equals(a)) {
                continue;
            }
            String atomKey = "LeverageChain(" + a + "," + c + ")";
            if (!emitted.add(atomKey)) {
                continue;
            }
            String first = "Obligation(" + a + "," + b + ")";
            String second = "Obligation(" + b + "," + c + ")";
            double firstValue = obligationValues.getOrDefault(first, chain.confidence());
            double secondValue = obligationValues.getOrDefault(second, chain.confidence());
            derived.add(WorldFact.builder()
                    .atomKey(atomKey)
                    .value(clamp01((firstValue + secondValue) / 2.0))
                    .confidence(clamp01(Math.max(0.8, chain.confidence())))
                    .supportingFactKeys(List.of(first, second))
                    .supportingRuleIds(List.of("fol.query.leverageChain"))
                    .runId(runId)
                    .week(state.getWeek())
                    .build());
        }
    }

    private void deriveLoreClaimFacts(WorldSimState state, GraphSnapshot snapshot,
                                      List<WorldFact> derived, String runId) {
        Map<String, GraphSnapshot.Node> nodes = new LinkedHashMap<>();
        for (GraphSnapshot.Node node : snapshot.getNodes()) {
            nodes.put(node.getId(), node);
        }
        Set<String> existing = new LinkedHashSet<>(derived.stream().map(WorldFact::getAtomKey).toList());
        Set<String> loreRelations = Set.of("located_in", "serves", "opposes", "descended_from",
                "worships", "owns_artifact", "contradicts");
        for (GraphSnapshot.Edge edge : snapshot.getEdges()) {
            if (!loreRelations.contains(edge.getType())) {
                continue;
            }
            String claimId = edge.getAttributes().get("claimId");
            if (claimId == null && !edge.getTags().contains("claim")) {
                continue;
            }
            String atom = "LoreClaim(" + edge.getType() + "," + edge.getFrom() + "," + edge.getTo() + ")";
            if (existing.add(atom)) {
                derived.add(WorldFact.builder()
                        .atomKey(atom)
                        .value(clamp01(edge.getWeight()))
                        .confidence(clamp01(edge.getVisibility()))
                        .supportingFactKeys(List.of(claimId == null ? edge.getId() : claimId))
                        .supportingRuleIds(List.of("fol.loreClaim." + edge.getType()))
                        .runId(runId)
                        .week(state.getWeek())
                        .build());
            }
        }
        for (GraphSnapshot.Node node : snapshot.getNodes()) {
            if (!"contradiction_claim".equals(node.getType())) {
                continue;
            }
            String subjectId = node.getAttributes().get("subjectId");
            if (isBlank(subjectId)) {
                continue;
            }
            String atom = "LoreContradiction(" + subjectId + ")";
            if (existing.add(atom)) {
                derived.add(WorldFact.builder()
                        .atomKey(atom)
                        .value(clamp01(node.getWeight()))
                        .confidence(0.82)
                        .supportingFactKeys(List.of(node.getId()))
                        .supportingRuleIds(List.of("fol.loreContradiction.status"))
                        .runId(runId)
                        .week(state.getWeek())
                        .build());
            }
            emitLoreContradictionSignals(state, nodes, node);
        }
    }

    private void emitLoreContradictionSignals(WorldSimState state, Map<String, GraphSnapshot.Node> nodes,
                                              GraphSnapshot.Node claim) {
        String subjectId = claim.getAttributes().get("subjectId");
        if (isBlank(subjectId)) {
            return;
        }
        String suffix = state.getWeek() + "." + safeId(subjectId) + "." + safeId(claim.getId());
        String rumorId = "rumor.lore_contradiction." + suffix;
        if (!state.getRumors().containsKey(rumorId)) {
            state.getRumors().put(rumorId, Rumor.builder()
                    .id(rumorId)
                    .claimType(Rumor.ClaimType.partial_truth)
                    .subject(subjectId)
                    .summary("Conflicting lore about " + labelForNode(state, nodes, subjectId) + ": "
                            + claim.getAttributes().getOrDefault("summary", claim.getLabel()))
                    .sourceEventId(claim.getId())
                    .truthValue(0.5)
                    .virality(0.38)
                    .distortion(0.22)
                    .emotionality(0.5)
                    .evidenceQuality(0.35)
                    .politicalUtility(0.35)
                    .scandalValue(0.45)
                    .createdWeek(state.getWeek())
                    .build());
        }
        String incidentId = "incident.lore_contradiction." + suffix;
        boolean incidentExists = state.getActiveIncidents().stream()
                .anyMatch(incident -> incidentId.equals(incident.getId()));
        if (!incidentExists) {
            state.getActiveIncidents().add(ObservableIncident.builder()
                    .id(incidentId)
                    .type("LoreContradiction")
                    .sourceSituationId(claim.getId())
                    .locationId(locationForSubject(state, subjectId))
                    .participants(participantsForSubject(state, subjectId))
                    .severity(0.35)
                    .urgency(0.32)
                    .visibility(0.45)
                    .volatility(0.42)
                    .emotionalHeat(0.46)
                    .politicalWeight(0.35)
                    .presentationMode(ObservableIncident.PresentationMode.SecondhandRumor)
                    .sourcePressureTags(List.of("lore", "contradiction"))
                    .week(state.getWeek())
                    .build());
        }
    }

    private String labelForNode(WorldSimState state, Map<String, GraphSnapshot.Node> nodes, String id) {
        GraphSnapshot.Node node = nodes.get(id);
        if (node != null && !isBlank(node.getLabel())) {
            return node.getLabel();
        }
        return labelOf(state, id);
    }

    private String locationForSubject(WorldSimState state, String subjectId) {
        SimAgent agent = state.getAgents().get(subjectId);
        if (agent != null) {
            return agent.getLocationId();
        }
        SimSettlement settlement = state.getSettlements().get(subjectId);
        if (settlement != null) {
            return settlement.getRegionId();
        }
        return state.getRegions().containsKey(subjectId) ? subjectId : null;
    }

    private List<String> participantsForSubject(WorldSimState state, String subjectId) {
        return state.getAgents().containsKey(subjectId) ? List.of(subjectId) : List.of();
    }

    // ------------------------------------------------------------------
    // Temporal attribution + projection
    // ------------------------------------------------------------------

    private void attributePressure(WorldSimState state, Build build, GraphSnapshot snapshot,
                                   GameSettings.GraphReasoning settings) {
        List<PressurePacket> top = state.getPressurePackets().stream()
                .sorted(Comparator.comparingDouble((PressurePacket p) -> -p.getMagnitude())
                        .thenComparing(PressurePacket::getId))
                .limit(3)
                .toList();
        Duration halfLife = Duration.ofDays(Math.max(1, (long) (settings.getTemporalDecayHalfLifeWeeks() * 7)));
        // How far back a cause can still be felt is the same question as how far news
        // travels: keep following the chain while confidence survives the per-hop decay,
        // rather than cutting it off at an arbitrary number of steps.
        double confidenceFloor = settings.getAttributionConfidenceFloor();
        int maxDepth = SimMath.hopBudget(settings.getPropagationHopDecay(), confidenceFloor,
                build.graph.entityCount());
        for (PressurePacket packet : top) {
            String targetId = packet.getAffectedAgents().stream().sorted().findFirst()
                    .orElse(packet.getAffectedFactions().stream().sorted().findFirst().orElse(null));
            if (targetId == null || !build.graph.containsEntity(targetId)) {
                continue;
            }
            try {
                TemporalAttributionQuery query = TemporalAttributionQuery.forTarget(targetId)
                        .maxDepth(maxDepth)
                        .minConfidence(confidenceFloor)
                        .decayConfig(TemporalDecayConfig.exponential(halfLife))
                        .build();
                TemporalAttributionResult result =
                        TemporalAttributionService.INSTANCE.attribute(build.graph, query);
                result.getTemporalInfluenceScores().entrySet().stream()
                        .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                                .thenComparing(Map.Entry::getKey))
                        .limit(3)
                        .forEach(entry -> snapshot.getAttributions().add(GraphSnapshot.Attribution.builder()
                                .targetNodeId(targetId)
                                .targetLabel(labelOf(state, targetId))
                                .causeEventId(entry.getKey())
                                .causeLabel(labelOf(state, entry.getKey()))
                                .influenceScore(entry.getValue())
                                .decayedScore(entry.getValue())
                                .causeWeek(state.getWeek())
                                .build()));
            } catch (RuntimeException e) {
                // Attribution is advisory; never fail the tick over it.
            }
        }
    }

    private void rankUnifiedGraph(WorldSimState state, Build build, GraphSnapshot snapshot) {
        try {
            int semanticVectorCount = attachLexicalSemanticLayer(state, build);
            boolean semanticEnabled = semanticVectorCount > 0;
            ReasoningGraph rankingGraph = semanticEnabled ? build.graph.withEmbeddingLayer(HYBRID_LEXICAL_LAYER) : build.graph;
            double[] queryEmbedding = semanticEnabled ? lexicalEmbedding(worldSemanticQueryText(state)) : null;
            HybridReasoner reasoner = new HybridReasoner()
                    .structural(HybridReasoner.Structural.PSL)
                    .structuralWeight(semanticEnabled ? 0.8 : 1.0)
                    .semanticWeight(semanticEnabled ? 0.2 : 0.0);
            List<HybridReasoner.ScoredEntity> ranked = (semanticEnabled
                    ? reasoner.rank(rankingGraph, queryEmbedding)
                    : reasoner.rank(rankingGraph))
                    .stream()
                    .filter(score -> state.getAgents().containsKey(score.entityId())
                            || state.getFactions().containsKey(score.entityId())
                            || state.getSettlements().containsKey(score.entityId())
                            || state.getActiveSituations().stream().anyMatch(s -> score.entityId().equals(s.getId()))
                            || state.getQuests().containsKey(score.entityId())
                            || state.getQuests().values().stream().anyMatch(q -> q.getStorySignals() != null
                            && q.getStorySignals().stream().anyMatch(signal -> score.entityId().equals(signal.getId())))
                            || state.getRumors().containsKey(score.entityId())
                            || state.getIntrigueSecrets().containsKey(score.entityId())
                            || state.getLoreObjects().containsKey(score.entityId())
                            || score.entityId().startsWith("lore.")
                            || score.entityId().startsWith("concept."))
                    .limit(12)
                    .toList();
            build.graph.meta("hybridSemanticEnabled", semanticEnabled)
                    .meta("hybridSemanticLayer", semanticEnabled ? HYBRID_LEXICAL_LAYER : "none")
                    .meta("hybridSemanticEntityVectors", semanticVectorCount);
            String rationale = semanticEnabled
                    ? "hybrid structural+lexical semantic rank over UnifiedGraph"
                    : "hybrid structural rank over UnifiedGraph";
            for (HybridReasoner.ScoredEntity score : ranked) {
                GraphEntity entity = build.graph.entity(score.entityId()).orElse(null);
                snapshot.getRankedNodes().add(GraphSnapshot.RankedNode.builder()
                        .id(score.entityId())
                        .label(entity != null ? entity.label() : labelOf(state, score.entityId()))
                        .type(entity != null ? entity.type() : null)
                        .score(round3(score.score()))
                        .structuralScore(round3(score.structuralScore()))
                        .semanticScore(round3(score.semanticScore()))
                        .rationale(List.of(rationale))
                        .build());
            }
        } catch (RuntimeException e) {
            // Hybrid ranking is advisory; never fail the tick over graph ranking.
        }
    }

    private int attachLexicalSemanticLayer(WorldSimState state, Build build) {
        int count = 0;
        for (GraphEntity entity : build.graph.entities()) {
            String text = String.join(" ",
                    nullToEmpty(entity.type()),
                    nullToEmpty(entity.label()),
                    String.join(" ", entity.tags()),
                    nullToEmpty(labelOf(state, entity.id())));
            double[] embedding = lexicalEmbedding(text);
            if (hasVectorSignal(embedding)) {
                build.graph.putEntityVector(HYBRID_LEXICAL_LAYER, entity.id(), embedding);
                count++;
            }
        }
        return count;
    }

    private String worldSemanticQueryText(WorldSimState state) {
        List<String> parts = new ArrayList<>();
        parts.add("world intrigue lore pressure faction rumor secret quest");
        state.getActiveSituations().stream()
                .sorted(Comparator.comparing(s -> s.getId()))
                .limit(8)
                .forEach(situation -> parts.add(situation.getTitle() + " " + situation.getSummary()));
        state.sortedRumorIds().stream().limit(8)
                .map(id -> nullToEmpty(state.getRumors().get(id).getSummary()))
                .forEach(parts::add);
        state.sortedSecretIds().stream().limit(8)
                .map(id -> nullToEmpty(state.getIntrigueSecrets().get(id).getTitle()))
                .forEach(parts::add);
        state.sortedLoreObjectIds().stream().limit(8)
                .map(id -> state.getLoreObjects().get(id))
                .filter(Objects::nonNull)
                .map(object -> nullToEmpty(object.getName()))
                .forEach(parts::add);
        return String.join(" ", parts);
    }

    private double[] lexicalEmbedding(String text) {
        double[] vector = new double[HYBRID_LEXICAL_DIM];
        if (text == null || text.isBlank()) {
            return vector;
        }
        for (String token : text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim().split("\\s+")) {
            if (token.length() < 3) {
                continue;
            }
            int hash = token.hashCode();
            int index = Math.floorMod(hash, HYBRID_LEXICAL_DIM);
            vector[index] += (hash & 1) == 0 ? 1.0 : -1.0;
        }
        double norm = 0.0;
        for (double value : vector) {
            norm += value * value;
        }
        if (norm == 0.0) {
            return vector;
        }
        double scale = 1.0 / Math.sqrt(norm);
        for (int i = 0; i < vector.length; i++) {
            vector[i] *= scale;
        }
        return vector;
    }

    private boolean hasVectorSignal(double[] vector) {
        if (vector == null) {
            return false;
        }
        for (double value : vector) {
            if (value != 0.0) {
                return true;
            }
        }
        return false;
    }

    private void projectStructure(Build build, GraphSnapshot snapshot) {
        build.graph.entities().forEach(entity -> snapshot.getNodes().add(GraphSnapshot.Node.builder()
                .id(entity.id())
                .type(entity.type())
                .label(entity.label())
                .weight(entity.weight())
                .tags(entity.tags().stream().sorted().toList())
                .attributes(stringAttributes(entity.attributes()))
                .build()));
        build.graph.relations().forEach(relation -> snapshot.getEdges().add(GraphSnapshot.Edge.builder()
                .id(relation.id())
                .from(relation.sourceId())
                .to(relation.targetId())
                .type(relation.type())
                .weight(relation.weight())
                .visibility(relation.confidence())
                .tags(relation.tags().stream().sorted().toList())
                .attributes(stringAttributes(relation.attributes()))
                .build()));
    }

    private Map<String, String> stringAttributes(Map<String, Object> raw) {
        Map<String, String> projected = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return projected;
        }
        for (Map.Entry<String, Object> entry : new TreeMap<>(raw).entrySet()) {
            if (entry.getValue() != null) {
                projected.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return projected;
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private String labelOf(WorldSimState state, String id) {
        SimAgent agent = state.getAgents().get(id);
        if (agent != null) {
            return agent.getName();
        }
        SimFaction faction = state.getFactions().get(id);
        if (faction != null) {
            return faction.getName();
        }
        SimRegion region = state.getRegions().get(id);
        if (region != null) {
            return region.getName();
        }
        SimSettlement settlement = state.getSettlements().get(id);
        if (settlement != null) {
            return settlement.getName();
        }
        Rumor rumor = state.getRumors().get(id);
        if (rumor != null) {
            return rumor.getSummary();
        }
        IntrigueSecret secret = state.getIntrigueSecrets().get(id);
        if (secret != null) {
            return secret.getTitle();
        }
        SimLoreObject loreObject = state.getLoreObjects().get(id);
        if (loreObject != null) {
            return loreObject.getName();
        }
        QuestNode quest = state.getQuests().get(id);
        if (quest != null) {
            return quest.getName();
        }
        return id;
    }

    // ------------------------------------------------------------------
    // Typed inference (TypeHierarchy-based derived facts + pressure)
    // ------------------------------------------------------------------

    /**
     * Derive typed world facts from the TypeHierarchy:
     * <ul>
     *   <li>LeadershipVacuum(F): FactionHead(X) ∧ Dead(X) ∧ heads(X,F)</li>
     *   <li>QuestJeopardized(Q): QuestTarget(X) ∧ Dead(X) ∧ questTargets(Q,X)</li>
     * </ul>
     * Derived facts are appended to state.worldFacts and pressure packets are emitted.
     */
    /**
     * Derive typed facts (LeadershipVacuum, QuestJeopardized) from the entity type
     * assignments map. Entity sets are computed directly from typeAssignments because
     * the graph's structural types ("agent", "faction", etc.) differ from our semantic
     * OWL type names ("Dead", "FactionHead", etc.) and TypeHierarchy's reverse-index
     * is not populated for assignments provided via buildFor().
     */
    private void deriveTypedFacts(WorldSimState state, GraphSnapshot snapshot,
                                  Map<String, Collection<String>> typeAssignments) {
        String runId = state.getSeed() + ":" + state.getWeek();
        List<WorldFact> typedDerived = new ArrayList<>();

        // Compute entity sets for the semantic types we care about
        Set<String> deadEntities = new TreeSet<>();
        Set<String> factionHeadEntities = new TreeSet<>();
        Set<String> questTargetEntities = new TreeSet<>();
        for (Map.Entry<String, Collection<String>> entry : typeAssignments.entrySet()) {
            if (entry.getValue().contains("Dead")) deadEntities.add(entry.getKey());
            if (entry.getValue().contains("FactionHead")) factionHeadEntities.add(entry.getKey());
            if (entry.getValue().contains("QuestTarget")) questTargetEntities.add(entry.getKey());
        }

        // LeadershipVacuum: dead faction heads still registered as headAgentId
        for (String agentId : deadEntities.stream().sorted().toList()) {
            if (!factionHeadEntities.contains(agentId)) {
                continue;
            }
            // Find which factions/houses this dead agent still heads
            for (String fid : state.sortedFactionIds()) {
                if (agentId.equals(state.getFactions().get(fid).getHeadAgentId())) {
                    String atomKey = "LeadershipVacuum(" + fid + ")";
                    typedDerived.add(WorldFact.builder()
                            .atomKey(atomKey)
                            .value(0.9)
                            .confidence(0.85)
                            .supportingFactKeys(List.of(
                                    "FactionHead(" + agentId + ")",
                                    "Dead(" + agentId + ")"))
                            .supportingRuleIds(List.of("typed.leadershipVacuum"))
                            .runId(runId)
                            .week(state.getWeek())
                            .build());
                    // Emit pressure packet only if no existing succession packet targets this faction
                    boolean alreadyHasSuccessionPressure = state.getPressurePackets().stream()
                            .anyMatch(p -> p.getSource() == PressurePacket.Source.succession
                                    && p.getAffectedFactions().contains(fid));
                    if (!alreadyHasSuccessionPressure) {
                        String packetId = "pp.typed.vacuum." + state.getWeek() + "." + fid;
                        state.getPressurePackets().add(PressurePacket.builder()
                                .id(packetId)
                                .source(PressurePacket.Source.succession)
                                .magnitude(0.55)
                                .urgency(0.6)
                                .visibility(0.5)
                                .volatility(0.4)
                                .emotionalCharge(0.4)
                                .tags(List.of("leadership_vacuum_derived", fid))
                                .affectedFactions(List.of(fid))
                                .createdWeek(state.getWeek())
                                .build());
                    }
                }
            }
            for (String hid : state.sortedHouseIds()) {
                if (agentId.equals(state.getHouses().get(hid).getHeadAgentId())) {
                    String atomKey = "LeadershipVacuum(" + hid + ")";
                    typedDerived.add(WorldFact.builder()
                            .atomKey(atomKey)
                            .value(0.85)
                            .confidence(0.8)
                            .supportingFactKeys(List.of(
                                    "FactionHead(" + agentId + ")",
                                    "Dead(" + agentId + ")"))
                            .supportingRuleIds(List.of("typed.leadershipVacuum"))
                            .runId(runId)
                            .week(state.getWeek())
                            .build());
                }
            }
        }

        // QuestJeopardized: dead quest targets
        for (String agentId : deadEntities.stream().sorted().toList()) {
            if (!questTargetEntities.contains(agentId)) {
                continue;
            }
            for (String qid : new TreeSet<>(state.getQuests().keySet())) {
                QuestNode quest = state.getQuests().get(qid);
                if (agentId.equals(quest.getTargetAgentId())) {
                    String atomKey = "QuestJeopardized(" + qid + ")";
                    typedDerived.add(WorldFact.builder()
                            .atomKey(atomKey)
                            .value(0.9)
                            .confidence(0.85)
                            .supportingFactKeys(List.of(
                                    "QuestTarget(" + agentId + ")",
                                    "Dead(" + agentId + ")"))
                            .supportingRuleIds(List.of("typed.questJeopardized"))
                            .runId(runId)
                            .week(state.getWeek())
                            .build());
                    // Emit a situation for quest jeopardy
                    String situationId = "sit.quest_jeopardy." + state.getWeek() + "." + qid;
                    boolean alreadyExists = state.getActiveSituations().stream()
                            .anyMatch(s -> situationId.equals(s.getId()));
                    if (!alreadyExists) {
                        SimAgent agent = state.getAgents().get(agentId);
                        state.getActiveSituations().add(CharacterSituation.builder()
                                .id(situationId)
                                .source(CharacterSituation.Source.succession)
                                .title("Quest Jeopardized: " + (quest.getName() != null ? quest.getName() : qid))
                                .summary("The quest target " + (agent != null ? agent.getName() : agentId)
                                        + " has died, jeopardizing the quest.")
                                .stakes("Quest may be uncompletable or require a new approach")
                                .intensity(0.65)
                                .urgency(0.6)
                                .visibility(0.6)
                                .volatility(0.4)
                                .sourcePressureTags(List.of("quest_jeopardy", qid))
                                .affectedCharacterIds(List.of(agentId))
                                .createdWeek(state.getWeek())
                                .build());
                    }
                }
            }
        }

        if (!typedDerived.isEmpty()) {
            // Merge typed derived facts into world facts alongside existing derived facts
            List<WorldFact> kept = new ArrayList<>(state.getWorldFacts());
            Set<String> existingKeys = new java.util.LinkedHashSet<>();
            kept.forEach(f -> existingKeys.add(f.getAtomKey()));
            for (WorldFact fact : typedDerived) {
                if (!existingKeys.contains(fact.getAtomKey())) {
                    kept.add(fact);
                    existingKeys.add(fact.getAtomKey());
                }
            }
            state.setWorldFacts(kept);
            snapshot.getDerivedFacts().addAll(typedDerived);
        }
    }

    /**
     * Manual OWL disjointness check using the typeAssignments map.
     * OwlRlReasoner.reason(graph, ontology) matches on graph entity `type` fields
     * (structural types: "agent", "faction", …) which differ from our semantic OWL
     * class names ("Dead", "FactionHead", …), so OwlRlReasoner cannot detect violations.
     * Instead we check the known disjoint pairs from WorldOntology directly against
     * the typeAssignments we already computed. Advisory — never fails the tick.
     */
    private void runOwlConsistencyCheck(WorldSimState state, GraphSnapshot snapshot,
                                        Map<String, Collection<String>> typeAssignments) {
        try {
            // Disjoint pairs declared in WorldOntology.buildOwlOntology()
            // Each pair (A, B) means: no entity may be both A and B.
            // Ordered so we always emit code "owl.disjoint.A_B" with A < B lexicographically.
            List<String[]> disjointPairs = List.of(
                    new String[]{"ActiveLeader", "Dead"},
                    new String[]{"Dead", "FactionHead"},
                    new String[]{"Person", "Place"}
            );
            for (Map.Entry<String, Collection<String>> entry
                    : new TreeMap<>(typeAssignments).entrySet()) {
                String entityId = entry.getKey();
                Collection<String> types = entry.getValue();
                for (String[] pair : disjointPairs) {
                    if (types.contains(pair[0]) && types.contains(pair[1])) {
                        snapshot.getWorldInconsistencies().add(WorldInconsistency.builder()
                                .code("owl.disjoint." + pair[0] + "_" + pair[1])
                                .subjectId(entityId)
                                .subjectName(labelOf(state, entityId))
                                .detail(entityId + " is classified as both " + pair[0]
                                        + " and " + pair[1]
                                        + ", which are declared disjoint in the world ontology")
                                .build());
                        break; // one violation report per entity is sufficient
                    }
                }
            }
        } catch (RuntimeException e) {
            // OWL consistency check is advisory; never fail the tick.
        }
    }

    private static <T> List<String> sortedKeys(Map<String, T> map) {
        return map == null ? List.of() : map.keySet().stream().sorted().toList();
    }
}
