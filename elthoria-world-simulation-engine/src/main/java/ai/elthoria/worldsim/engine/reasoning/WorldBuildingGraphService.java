package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.admission.AdmissionCandidate;
import ai.kompile.graph.reasoning.admission.AdmissionRequest;
import ai.kompile.graph.reasoning.admission.GraphAdmissionResult;
import ai.kompile.graph.reasoning.admission.HybridGraphAdmissionEvaluator;
import ai.kompile.graph.reasoning.community.CommunityAssignment;
import ai.kompile.graph.reasoning.community.LouvainDetector;
import ai.kompile.graph.reasoning.discovery.RelationCandidateDiscovery;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlInconsistency;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlRlResult;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.resolution.UnifiedGraphEntityResolver;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Graph-powered world-building diagnostics, relation discovery, entity resolution/admission,
 * and edit-impact preview over {@link WorldSimState}.
 *
 * <p>Brings Kompile's {@link OwlRlReasoner}, {@link LouvainDetector},
 * {@link RelationCandidateDiscovery}, {@link UnifiedGraphEntityResolver}, and
 * {@link HybridGraphAdmissionEvaluator} directly into world authoring, seeding, and
 * automated world-builder bot workflows.</p>
 */
@Component
public class WorldBuildingGraphService {

    private final GraphReasoningSystem graphReasoningSystem;
    private final WorldInsightService worldInsightService;
    private final WorldQuantitativeScenarioService quantitativeScenarioService;
    private final UnifiedGraphEntityResolver entityResolver;
    private final HybridGraphAdmissionEvaluator admissionEvaluator;

    @Autowired
    public WorldBuildingGraphService(
            GraphReasoningSystem graphReasoningSystem,
            WorldInsightService worldInsightService,
            WorldQuantitativeScenarioService quantitativeScenarioService) {
        this.graphReasoningSystem = graphReasoningSystem;
        this.worldInsightService = worldInsightService;
        this.quantitativeScenarioService = quantitativeScenarioService;
        this.entityResolver = new UnifiedGraphEntityResolver();
        this.admissionEvaluator = new HybridGraphAdmissionEvaluator();
    }

    public WorldBuildingGraphService() {
        this(new GraphReasoningSystem(), new WorldInsightService(), new WorldQuantitativeScenarioService());
    }

    /**
     * Compute a deterministic World Health report for world builders and world-builder bots:
     * community modularity, disconnected islands, isolated entities, top Brandes power brokers,
     * native OWL-RL consistency &amp; entailments, crisis sensitivity, and dangling references.
     */
    public Map<String, Object> analyzeWorldHealth(WorldSimState state) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        UnifiedGraph graph = graphReasoningSystem.buildUnifiedGraph(state);

        // 1. Louvain community structure & Newman-Girvan modularity
        long seed = SimRng.xmur3((state.getSeed() == null ? "world" : state.getSeed())
                + ":health:" + state.getWeek()) & 0xFFFFFFFFL;
        CommunityAssignment communityAssignment = new LouvainDetector().detect(graph, seed);
        Map<Integer, List<String>> communityMembers = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : new TreeMap<>(communityAssignment.assignments()).entrySet()) {
            communityMembers.computeIfAbsent(entry.getValue(), ignored -> new ArrayList<>())
                    .add(entry.getKey());
        }

        // 2. Undirected connected components & isolated entities
        List<List<String>> components = connectedComponents(graph);
        List<Map<String, Object>> isolatedEntities = new ArrayList<>();
        for (GraphEntity entity : sortedEntities(graph)) {
            if (graph.relationsOf(entity.id()).isEmpty()) {
                isolatedEntities.add(Map.of(
                        "id", entity.id(),
                        "label", entity.label(),
                        "type", entity.type()));
            }
        }

        // 3. Deterministic Brandes betweenness centrality (power brokers / single points of failure)
        Map<String, Double> betweenness = brandesBetweenness(graph);
        List<Map<String, Object>> topBrokers = betweenness.entrySet().stream()
                .filter(e -> e.getValue() > 0.0)
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(8)
                .map(e -> {
                    GraphEntity ent = graph.entity(e.getKey()).orElse(null);
                    Map<String, Object> broker = new LinkedHashMap<>();
                    broker.put("entityId", e.getKey());
                    broker.put("label", ent != null ? ent.label() : e.getKey());
                    broker.put("type", ent != null ? ent.type() : "unknown");
                    broker.put("betweenness", round4(e.getValue()));
                    return broker;
                })
                .toList();

        // 4. Native OWL-RL consistency checking & inferred types/relations
        OwlRlResult owlResult = WorldOntology.runOwlRlReasoner(state, state.getGraphSnapshot());
        List<Map<String, Object>> owlViolations = new ArrayList<>();
        for (OwlInconsistency inc : owlResult.inconsistencies()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("ruleId", inc.ruleId());
            item.put("entityId", inc.entityId());
            item.put("message", inc.message());
            item.put("violationDegree", round4(inc.violationDegree()));
            owlViolations.add(item);
        }

        // 5. Referential integrity checks on authoring structures
        List<Map<String, Object>> referentialIssues = collectReferentialIssues(state);

        // 6. Crisis sensitivity (what single macro driver the world hinges on)
        WeekResult.WorldSensitivity sensitivity = worldInsightService.computeSensitivity(state);

        // 7. Overall structural health summary
        List<String> recommendations = new ArrayList<>();
        if (!isolatedEntities.isEmpty()) {
            recommendations.add("Connect " + isolatedEntities.size()
                    + " isolated entity/entities into faction, settlement, or rumor ties.");
        }
        if (components.size() > 2) {
            recommendations.add("World graph has " + components.size()
                    + " disconnected components; add cross-regional trade, diplomacy, or rivalry links.");
        }
        if (!owlViolations.isEmpty()) {
            recommendations.add("Resolve " + owlViolations.size()
                    + " OWL-RL ontology inconsistency/inconsistencies (e.g. dead faction head).");
        }
        if (!referentialIssues.isEmpty()) {
            recommendations.add("Repair " + referentialIssues.size()
                    + " dangling world reference(s) before advancing or opening to bots.");
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("schemaVersion", "elthoria.world-health-report.v1");
        report.put("week", state.getWeek());
        report.put("entityCount", graph.entityCount());
        report.put("relationCount", graph.relationCount());
        report.put("communityCount", communityAssignment.communityCount());
        report.put("modularity", round4(communityAssignment.modularity()));
        report.put("connectedComponentCount", components.size());
        report.put("isolatedEntities", isolatedEntities);
        report.put("topBrokers", topBrokers);
        report.put("owlInferredRelationCount", owlResult.inferredRelations().size());
        report.put("owlInferredTypeCount", owlResult.inferredTypeCandidates().size());
        report.put("owlInconsistencies", owlViolations);
        report.put("referentialIssues", referentialIssues);
        report.put("worldSensitivity", sensitivity);
        report.put("recommendations", recommendations);
        report.put("healthy", owlViolations.isEmpty() && referentialIssues.isEmpty()
                && isolatedEntities.size() <= Math.max(2, graph.entityCount() / 5));
        return report;
    }

    /**
     * Propose plausible missing typed relations across the current world graph using Kompile's
     * {@link RelationCandidateDiscovery}. Useful for world-building suggestions and world-builder bots.
     */
    public Map<String, Object> discoverMissingRelations(WorldSimState state, int limit) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        int cap = Math.max(1, Math.min(50, limit <= 0 ? 15 : limit));
        UnifiedGraph graph = graphReasoningSystem.buildUnifiedGraph(state);

        List<RelationCandidateDiscovery.RelationProfile> profiles = List.of(
                RelationCandidateDiscovery.RelationProfile.builder("potential_rivalry")
                        .sourceTypes("faction", "house", "agent")
                        .targetTypes("faction", "house", "agent")
                        .relationTerms("rival", "enemy", "feud", "war", "ambition", "hostile", "betray", "claim")
                        .boost("hostile-intent", 0.30,
                                Set.of("ambition", "war", "military", "hawk", "rival", "conspiracy"),
                                Set.of("crown", "trade", "guild", "house", "faction", "throne"))
                        .weights(0.15, 0.35, 0.35, 0.15)
                        .minScore(0.12)
                        .topKPerSource(3)
                        .excludeExistingPairs(true)
                        .build(),
                RelationCandidateDiscovery.RelationProfile.builder("likely_allegiance")
                        .sourceTypes("agent", "house")
                        .targetTypes("faction", "house")
                        .relationTerms("ally", "loyal", "vassal", "oath", "guild", "order", "patron")
                        .boost("shared-order", 0.30,
                                Set.of("noble", "knight", "merchant", "priest", "mage", "agent"),
                                Set.of("guild", "order", "house", "crown", "council", "faction"))
                        .weights(0.15, 0.35, 0.35, 0.15)
                        .minScore(0.12)
                        .topKPerSource(3)
                        .excludeExistingPairs(true)
                        .build(),
                RelationCandidateDiscovery.RelationProfile.builder("trade_corridor")
                        .sourceTypes("settlement", "region")
                        .targetTypes("settlement", "region")
                        .relationTerms("trade", "market", "port", "road", "caravan", "grain", "iron", "gold")
                        .boost("economic-link", 0.30,
                                Set.of("market", "port", "town", "village", "valley", "coast"),
                                Set.of("market", "fortress", "city", "town", "mine", "capital"))
                        .weights(0.15, 0.35, 0.35, 0.15)
                        .minScore(0.12)
                        .topKPerSource(2)
                        .excludeExistingPairs(true)
                        .build(),
                RelationCandidateDiscovery.RelationProfile.builder("artifact_claim")
                        .sourceTypes("agent", "faction", "house")
                        .targetTypes("artifact", "deity")
                        .relationTerms("relic", "blade", "crown", "seal", "tome", "shrine", "ancient", "sacred")
                        .boost("relic-seeker", 0.30,
                                Set.of("noble", "priest", "order", "cult", "mage", "house"),
                                Set.of("artifact", "relic", "deity", "sacred", "crown", "blade"))
                        .weights(0.15, 0.35, 0.35, 0.15)
                        .minScore(0.10)
                        .topKPerSource(2)
                        .excludeExistingPairs(true)
                        .build()
        );

        List<RelationCandidateDiscovery.Candidate> all = new ArrayList<>();
        for (RelationCandidateDiscovery.RelationProfile profile : profiles) {
            all.addAll(RelationCandidateDiscovery.discover(graph, profile));
        }

        // Deduplicate unordered pairs for symmetric profiles & sort deterministically
        all.sort(Comparator.comparingDouble(RelationCandidateDiscovery.Candidate::score).reversed()
                .thenComparing(RelationCandidateDiscovery.Candidate::relationType)
                .thenComparing(RelationCandidateDiscovery.Candidate::sourceId)
                .thenComparing(RelationCandidateDiscovery.Candidate::targetId));

        List<Map<String, Object>> suggestions = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (RelationCandidateDiscovery.Candidate c : all) {
            if (c.sourceId().equals(c.targetId())) {
                continue;
            }
            String dedupKey = c.relationType() + ":" + (c.sourceId().compareTo(c.targetId()) <= 0
                    ? c.sourceId() + "|" + c.targetId() : c.targetId() + "|" + c.sourceId());
            if (!seen.add(dedupKey)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("relationType", c.relationType());
            item.put("sourceId", c.sourceId());
            item.put("sourceLabel", c.sourceLabel());
            item.put("targetId", c.targetId());
            item.put("targetLabel", c.targetLabel());
            item.put("score", round4(c.score()));
            item.put("lexicalScore", round4(c.lexicalScore()));
            item.put("termScore", round4(c.termScore()));
            item.put("matchedRules", c.matchedRules());
            suggestions.add(item);
            if (suggestions.size() >= cap) {
                break;
            }
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-relation-discovery.v1");
        response.put("week", state.getWeek());
        response.put("candidateCount", suggestions.size());
        response.put("suggestions", suggestions);
        return response;
    }

    /**
     * Evaluate whether a proposed entity (from manual authoring, lore intake, or a hooked bot)
     * should REUSE an existing canonical entity or be created as a new provisional entity,
     * combining Kompile's {@link UnifiedGraphEntityResolver} and {@link HybridGraphAdmissionEvaluator}.
     */
    public Map<String, Object> checkEntityAdmission(
            WorldSimState state,
            String candidateName,
            String entityKind,
            List<String> aliases,
            String description) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        if (candidateName == null || candidateName.isBlank()) {
            throw new IllegalArgumentException("candidateName is required");
        }
        String trimmedName = candidateName.trim();
        String kind = (entityKind == null || entityKind.isBlank())
                ? "agent" : entityKind.trim().toLowerCase(Locale.ROOT);
        UnifiedGraph live = graphReasoningSystem.buildUnifiedGraph(state);

        // 1. Run collective PSL entity resolution with a semantic-tagged copy + temporary probe node
        UnifiedGraph resolutionGraph = new UnifiedGraph();
        for (GraphEntity existing : sortedEntities(live)) {
            var copy = GraphEntity.builder(existing.id())
                    .label(existing.label())
                    .type(existing.type())
                    .weight(existing.weight())
                    .confidence(Math.max(0.85, existing.confidence()))
                    .tag("semantic");
            for (String tag : existing.tags()) {
                copy.tag(tag);
            }
            existing.attributes().forEach((k, v) -> {
                if (k != null && v != null) {
                    copy.attribute(k, v);
                }
            });
            resolutionGraph.addEntity(copy.build());
        }
        for (GraphRelation rel : live.relations()) {
            resolutionGraph.addRelation(rel);
        }

        String probeId = "zzz_probe:" + kind + ":" + trimmedName.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_");
        var probeBuilder = GraphEntity.builder(probeId)
                .label(trimmedName)
                .type(kind)
                .confidence(0.10)
                .tag("semantic");
        if (aliases != null && !aliases.isEmpty()) {
            probeBuilder.attribute("aliases", String.join(", ", aliases));
        }
        if (description != null && !description.isBlank()) {
            probeBuilder.attribute("description", description.trim());
        }
        resolutionGraph.addEntity(probeBuilder.build());

        UnifiedGraphEntityResolver.Config resolverConfig = new UnifiedGraphEntityResolver.Config(
                0.80, 0.72, false, 0.90, 5_000, 20.0, 4.0, 1.0);
        UnifiedGraphEntityResolver.Result resolved = entityResolver.resolve(resolutionGraph, resolverConfig);
        String resolvedCanonical = resolved.canonicalIds().getOrDefault(probeId, probeId);
        boolean resolvedToExisting = !probeId.equals(resolvedCanonical);

        // 2. Run HybridGraphAdmissionEvaluator on the frozen live graph (without probe node)
        UnifiedGraph frozen = graphReasoningSystem.buildUnifiedGraph(state);
        List<AdmissionCandidate> ballot = new ArrayList<>();
        String targetCanonicalKey = normalizeKey(trimmedName);
        AdmissionCandidate selectedCandidate = new AdmissionCandidate(
                resolvedToExisting ? resolvedCanonical : trimmedName,
                targetCanonicalKey);
        ballot.add(selectedCandidate);
        for (GraphEntity existing : sortedEntities(frozen)) {
            if (normalizeKey(existing.label()).equals(targetCanonicalKey)
                    || existing.id().equals(resolvedCanonical)) {
                if (ballot.stream().noneMatch(c -> c.candidateId().equals(existing.id()))) {
                    ballot.add(new AdmissionCandidate(existing.id(), normalizeKey(existing.label())));
                }
            }
        }

        AdmissionRequest admissionRequest = new AdmissionRequest(
                "worldsim-admission-week-" + state.getWeek(),
                selectedCandidate,
                ballot,
                "worldsim-week-" + state.getWeek(),
                "elthoria.admission.v1",
                frozen);
        GraphAdmissionResult admissionResult = admissionEvaluator.evaluate(admissionRequest);

        String recommendedAction;
        String matchedEntityId = null;
        if (resolvedToExisting) {
            recommendedAction = "REUSE";
            matchedEntityId = resolvedCanonical;
        } else if (admissionResult.reuseTargetId() != null) {
            recommendedAction = admissionResult.decision().name();
            matchedEntityId = admissionResult.reuseTargetId();
        } else {
            recommendedAction = "CREATE_PROVISIONAL";
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-entity-admission.v1");
        response.put("candidateName", trimmedName);
        response.put("entityKind", kind);
        response.put("recommendedAction", recommendedAction);
        response.put("matchedEntityId", matchedEntityId);
        response.put("resolvedByEntityResolver", resolvedToExisting);
        response.put("entitiesMergedInProbe", resolved.entitiesMerged());
        response.put("admissionDecision", admissionResult.decision().name());
        response.put("admissionScore", round4(admissionResult.score()));
        response.put("admissionMargin", round4(admissionResult.margin()));
        response.put("admissionReason", admissionResult.reason());
        response.put("evidenceTrace", admissionResult.evidenceTrace());
        return response;
    }

    /**
     * Preview the graph and world-state blast radius of modifying or removing an entity
     * without mutating {@link WorldSimState}.
     */
    public Map<String, Object> previewEntityImpact(WorldSimState state, String entityId) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        if (entityId == null || entityId.isBlank()) {
            throw new IllegalArgumentException("entityId is required");
        }
        String target = entityId.trim();
        UnifiedGraph graph = graphReasoningSystem.buildUnifiedGraph(state);
        GraphEntity entity = graph.entity(target).orElse(null);

        Set<String> directNeighbors = new TreeSet<>();
        List<Map<String, Object>> incidentRelations = new ArrayList<>();
        for (GraphRelation rel : graph.relationsOf(target)) {
            String other = rel.sourceId().equals(target) ? rel.targetId() : rel.sourceId();
            directNeighbors.add(other);
            Map<String, Object> edge = new LinkedHashMap<>();
            edge.put("sourceId", rel.sourceId());
            edge.put("targetId", rel.targetId());
            edge.put("type", rel.type());
            edge.put("weight", round4(rel.weight()));
            incidentRelations.add(edge);
        }

        // 2-hop blast radius
        Set<String> twoHop = new TreeSet<>(directNeighbors);
        for (String neighbor : directNeighbors) {
            for (GraphRelation rel : graph.relationsOf(neighbor)) {
                String hop = rel.sourceId().equals(neighbor) ? rel.targetId() : rel.sourceId();
                if (!hop.equals(target)) {
                    twoHop.add(hop);
                }
            }
        }

        List<String> affectedQuests = new ArrayList<>();
        for (Map.Entry<String, QuestNode> entry : new TreeMap<>(state.getQuests()).entrySet()) {
            QuestNode q = entry.getValue();
            if (target.equals(q.getTargetAgentId())
                    || target.equals(q.getGiverAgentId())
                    || target.equals(q.getLocationSettlementId())
                    || target.equals(q.getObjectiveLoreObjectId())) {
                affectedQuests.add(entry.getKey());
            }
        }
        List<String> affectedRumors = new ArrayList<>();
        for (String rid : state.sortedRumorIds()) {
            Rumor r = state.getRumors().get(rid);
            if (target.equals(r.getSubject()) || target.equals(r.getTarget())) {
                affectedRumors.add(rid);
            }
        }
        List<String> affectedSecrets = new ArrayList<>();
        for (String sid : state.sortedSecretIds()) {
            IntrigueSecret s = state.getIntrigueSecrets().get(sid);
            if (s.getSubjectIds().contains(target) || s.getHolderIds().contains(target)) {
                affectedSecrets.add(sid);
            }
        }
        List<String> leadershipVacancies = new ArrayList<>();
        for (String fid : state.sortedFactionIds()) {
            if (target.equals(state.getFactions().get(fid).getHeadAgentId())) {
                leadershipVacancies.add(fid);
            }
        }
        for (String hid : state.sortedHouseIds()) {
            if (target.equals(state.getHouses().get(hid).getHeadAgentId())) {
                leadershipVacancies.add(hid);
            }
        }

        Map<String, Object> stabilityBaseline = quantitativeScenarioService.evaluateMetric(
                state, "Realm stability index", "metric.realm.stability_index");

        Map<String, Object> preview = new LinkedHashMap<>();
        preview.put("schemaVersion", "elthoria.world-entity-impact-preview.v1");
        preview.put("entityId", target);
        preview.put("existsInGraph", entity != null);
        preview.put("label", entity != null ? entity.label() : target);
        preview.put("type", entity != null ? entity.type() : "unknown");
        preview.put("directNeighborCount", directNeighbors.size());
        preview.put("directNeighbors", new ArrayList<>(directNeighbors));
        preview.put("twoHopImpactCount", twoHop.size());
        preview.put("incidentRelations", incidentRelations);
        preview.put("affectedQuests", affectedQuests);
        preview.put("affectedRumors", affectedRumors);
        preview.put("affectedSecrets", affectedSecrets);
        preview.put("leadershipVacancies", leadershipVacancies);
        preview.put("realmStabilityBaseline", stabilityBaseline);
        preview.put("mutatedLiveState", false);
        return preview;
    }

    private static List<Map<String, Object>> collectReferentialIssues(WorldSimState state) {
        List<Map<String, Object>> issues = new ArrayList<>();
        for (String sid : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(sid);
            if (settlement.getRegionId() != null && !state.getRegions().containsKey(settlement.getRegionId())) {
                issues.add(Map.of("code", "dangling.settlement_region", "entityId", sid,
                        "detail", "Settlement references missing region " + settlement.getRegionId()));
            }
        }
        for (String aid : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(aid);
            if (agent.getFactionId() != null && !state.getFactions().containsKey(agent.getFactionId())) {
                issues.add(Map.of("code", "dangling.agent_faction", "entityId", aid,
                        "detail", "Agent references missing faction " + agent.getFactionId()));
            }
            if (agent.getHouseId() != null && !state.getHouses().containsKey(agent.getHouseId())) {
                issues.add(Map.of("code", "dangling.agent_house", "entityId", aid,
                        "detail", "Agent references missing house " + agent.getHouseId()));
            }
        }
        for (String fid : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(fid);
            String headId = faction.getHeadAgentId();
            if (headId != null) {
                SimAgent head = state.getAgents().get(headId);
                if (head == null) {
                    issues.add(Map.of("code", "dangling.faction_head", "entityId", fid,
                            "detail", "Faction head " + headId + " does not exist"));
                } else if (head.getStatus() == AgentStatus.DEAD) {
                    issues.add(Map.of("code", "dead.faction_head", "entityId", fid,
                            "detail", "Faction head " + headId + " is DEAD"));
                }
            }
        }
        for (String hid : state.sortedHouseIds()) {
            SimHouse house = state.getHouses().get(hid);
            String headId = house.getHeadAgentId();
            if (headId != null) {
                SimAgent head = state.getAgents().get(headId);
                if (head == null) {
                    issues.add(Map.of("code", "dangling.house_head", "entityId", hid,
                            "detail", "House head " + headId + " does not exist"));
                } else if (head.getStatus() == AgentStatus.DEAD) {
                    issues.add(Map.of("code", "dead.house_head", "entityId", hid,
                            "detail", "House head " + headId + " is DEAD"));
                }
            }
        }
        return issues;
    }

    private static List<List<String>> connectedComponents(UnifiedGraph graph) {
        Map<String, Set<String>> adj = undirectedAdjacency(graph);
        Set<String> visited = new LinkedHashSet<>();
        List<List<String>> components = new ArrayList<>();
        for (String id : adj.keySet()) {
            if (!visited.add(id)) {
                continue;
            }
            List<String> comp = new ArrayList<>();
            Deque<String> queue = new ArrayDeque<>();
            queue.add(id);
            while (!queue.isEmpty()) {
                String cur = queue.poll();
                comp.add(cur);
                for (String nxt : adj.getOrDefault(cur, Set.of())) {
                    if (visited.add(nxt)) {
                        queue.add(nxt);
                    }
                }
            }
            Collections.sort(comp);
            components.add(comp);
        }
        return components;
    }

    private static Map<String, Double> brandesBetweenness(UnifiedGraph graph) {
        Map<String, Set<String>> adj = undirectedAdjacency(graph);
        List<String> nodes = new ArrayList<>(adj.keySet());
        Map<String, Double> cb = new TreeMap<>();
        for (String v : nodes) {
            cb.put(v, 0.0);
        }
        for (String s : nodes) {
            Deque<String> stack = new ArrayDeque<>();
            Map<String, List<String>> pred = new HashMap<>();
            Map<String, Double> sigma = new HashMap<>();
            Map<String, Integer> dist = new HashMap<>();
            for (String v : nodes) {
                pred.put(v, new ArrayList<>());
                sigma.put(v, 0.0);
                dist.put(v, -1);
            }
            sigma.put(s, 1.0);
            dist.put(s, 0);
            Deque<String> queue = new ArrayDeque<>();
            queue.add(s);
            while (!queue.isEmpty()) {
                String v = queue.poll();
                stack.push(v);
                int dv = dist.get(v);
                for (String w : adj.getOrDefault(v, Set.of())) {
                    if (dist.get(w) < 0) {
                        queue.add(w);
                        dist.put(w, dv + 1);
                    }
                    if (dist.get(w) == dv + 1) {
                        sigma.put(w, sigma.get(w) + sigma.get(v));
                        pred.get(w).add(v);
                    }
                }
            }
            Map<String, Double> delta = new HashMap<>();
            for (String v : nodes) {
                delta.put(v, 0.0);
            }
            while (!stack.isEmpty()) {
                String w = stack.pop();
                double sw = sigma.get(w);
                if (sw > 0.0) {
                    for (String v : pred.get(w)) {
                        delta.put(v, delta.get(v) + (sigma.get(v) / sw) * (1.0 + delta.get(w)));
                    }
                }
                if (!w.equals(s)) {
                    cb.put(w, cb.get(w) + delta.get(w));
                }
            }
        }
        double norm = nodes.size() > 2 ? (nodes.size() - 1.0) * (nodes.size() - 2.0) : 1.0;
        for (String v : nodes) {
            cb.put(v, cb.get(v) / norm);
        }
        return cb;
    }

    private static Map<String, Set<String>> undirectedAdjacency(UnifiedGraph graph) {
        Map<String, Set<String>> adj = new TreeMap<>();
        for (GraphEntity e : sortedEntities(graph)) {
            adj.put(e.id(), new TreeSet<>());
        }
        for (GraphRelation rel : graph.relations()) {
            if (adj.containsKey(rel.sourceId()) && adj.containsKey(rel.targetId())
                    && !rel.sourceId().equals(rel.targetId())) {
                adj.get(rel.sourceId()).add(rel.targetId());
                adj.get(rel.targetId()).add(rel.sourceId());
            }
        }
        return adj;
    }

    private static List<GraphEntity> sortedEntities(UnifiedGraph graph) {
        List<GraphEntity> list = new ArrayList<>(graph.entities());
        list.sort(Comparator.comparing(GraphEntity::id));
        return list;
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    private static double round4(double value) {
        return Double.isFinite(value) ? Math.round(value * 10_000.0) / 10_000.0 : 0.0;
    }
}
