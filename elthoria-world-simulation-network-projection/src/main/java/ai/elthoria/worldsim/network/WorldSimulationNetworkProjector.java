package ai.elthoria.worldsim.network;

import ai.elthoria.contracts.simulation.WorldSimulationNetwork;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Purely joins mutable relationship state and the weekly reasoning graph into one stable network contract.
 */
public final class WorldSimulationNetworkProjector {

    private WorldSimulationNetworkProjector() {
    }

    static final int MAX_PARTY_RELATIONSHIPS = 80;
    static final int MAX_STRONGEST_RELATIONSHIPS = 120;
    static final int MAX_GRAPH_NODES = 180;
    static final int MAX_GRAPH_EDGES = 720;
    static final int MAX_INFLUENCES = 60;
    static final int MAX_INFORMATION_UPDATES = 30;
    static final int MAX_SECRET_UPDATES = 24;
    static final int MAX_FACTS = 80;
    static final int MAX_ATTRIBUTIONS = 40;
    static final int MAX_CLAIM_REPORTS = 24;
    static final int MAX_CLAIM_DOSSIERS = 24;

    private static final Comparator<String> TEXT = Comparator.nullsLast(String::compareTo);
    public static WorldSimulationNetwork project(Long simulationId, WorldSimState state) {
        Map<String, SimAgent> agents = safeMap(state.getAgents());
        Map<String, Map<String, RelationshipVector>> relationships =
                safeNestedMap(state.getRelationships());
        String partyId = state.getParty() == null ? null : state.getParty().getPartyAgentId();

        List<WorldSimulationNetwork.PartyRelationship> allPartyRelationships =
                partyRelationships(partyId, agents, relationships);
        Map<String, RelationshipProvenance> provenance =
                latestProvenance(state.getRelationshipProvenance());
        List<WorldSimulationNetwork.RelationshipTie> strongest =
                strongestRelationships(partyId, agents, relationships, provenance);
        WorldSimulationNetwork.NetworkGraph graph =
                graph(state.getWeek(), partyId, agents, state.getGraphSnapshot());

        int relationshipCount = relationships.values().stream()
                .mapToInt(value -> safeMap(value).size())
                .sum();
        GraphSnapshot rawGraph = state.getGraphSnapshot();
        int graphNodeCount = rawGraph == null ? 0 : safe(rawGraph.getNodes()).size();
        int graphEdgeCount = rawGraph == null ? 0 : safe(rawGraph.getEdges()).size();
        int communityCount = rawGraph == null
                ? 0
                : new HashSet<>(safeMap(rawGraph.getCommunities()).values().stream()
                        .filter(Objects::nonNull)
                        .toList()).size();
        int influenceCount = rawGraph == null ? 0 : safe(rawGraph.getInfluenceResults()).size();
        int claimConflictCount = rawGraph == null ? 0 : rawGraph.getBeliefConflictCount();

        return new WorldSimulationNetwork(
                null,
                simulationId,
                state.getWeek(),
                new WorldSimulationNetwork.NetworkSummary(
                        relationshipCount,
                        allPartyRelationships.size(),
                        graphNodeCount,
                        graphEdgeCount,
                        communityCount,
                        influenceCount,
                        claimConflictCount,
                        rawGraph != null),
                partyFocus(partyId, agents),
                allPartyRelationships.stream().limit(MAX_PARTY_RELATIONSHIPS).toList(),
                strongest.stream().limit(MAX_STRONGEST_RELATIONSHIPS).toList(),
                graph);
    }

    private static WorldSimulationNetwork.PartyFocus partyFocus(
            String partyId,
            Map<String, SimAgent> agents
    ) {
        if (partyId == null || partyId.isBlank()) {
            return null;
        }
        SimAgent party = agents.get(partyId);
        return new WorldSimulationNetwork.PartyFocus(
                partyId,
                party == null || party.getName() == null || party.getName().isBlank()
                        ? "The party" : party.getName());
    }

    private static List<WorldSimulationNetwork.PartyRelationship> partyRelationships(
            String partyId,
            Map<String, SimAgent> agents,
            Map<String, Map<String, RelationshipVector>> relationships
    ) {
        if (partyId == null || partyId.isBlank()) {
            return List.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        ids.addAll(safeMap(relationships.get(partyId)).keySet());
        relationships.forEach((from, targets) -> {
            if (safeMap(targets).containsKey(partyId)) {
                ids.add(from);
            }
        });
        ids.remove(partyId);
        ids.removeIf(value -> value == null || value.isBlank());

        return ids.stream()
                .map(id -> partyRelationship(id, partyId, agents, relationships))
                .sorted(Comparator.comparingDouble(
                                WorldSimulationNetwork.PartyRelationship::salience).reversed()
                        .thenComparing(WorldSimulationNetwork.PartyRelationship::name, TEXT)
                        .thenComparing(WorldSimulationNetwork.PartyRelationship::agentId, TEXT))
                .toList();
    }

    private static WorldSimulationNetwork.PartyRelationship partyRelationship(
            String agentId,
            String partyId,
            Map<String, SimAgent> agents,
            Map<String, Map<String, RelationshipVector>> relationships
    ) {
        SimAgent agent = agents.get(agentId);
        RelationshipVector toward = safeMap(relationships.get(agentId)).get(partyId);
        RelationshipVector from = safeMap(relationships.get(partyId)).get(agentId);
        AgentContinuity continuity = agent == null ? null : agent.getContinuity();
        return new WorldSimulationNetwork.PartyRelationship(
                agentId,
                label(agentId, agents),
                agent == null ? null : name(agent.getRole()),
                agent == null ? null : name(agent.getTier()),
                continuity == null ? null : continuity.getCurrentActionLabel(),
                continuity == null ? null : name(continuity.getPartyPredisposition()),
                metrics(toward),
                metrics(from),
                Math.max(salience(toward), salience(from)));
    }

    private static List<WorldSimulationNetwork.RelationshipTie> strongestRelationships(
            String partyId,
            Map<String, SimAgent> agents,
            Map<String, Map<String, RelationshipVector>> relationships,
            Map<String, RelationshipProvenance> provenance
    ) {
        return relationships.entrySet().stream()
                .filter(from -> from.getKey() != null && !from.getKey().isBlank())
                .flatMap(from -> safeMap(from.getValue()).entrySet().stream()
                        .filter(to -> to.getKey() != null
                                && !to.getKey().isBlank()
                                && to.getValue() != null)
                        .map(to -> tie(from.getKey(), to.getKey(), to.getValue(), agents,
                                provenance.get(pairKey(from.getKey(), to.getKey())))))
                .filter(value -> !Objects.equals(value.fromAgentId(), partyId)
                        && !Objects.equals(value.toAgentId(), partyId))
                .sorted(Comparator.comparingDouble(
                                WorldSimulationNetwork.RelationshipTie::salience).reversed()
                        .thenComparing(WorldSimulationNetwork.RelationshipTie::fromAgentName, TEXT)
                        .thenComparing(WorldSimulationNetwork.RelationshipTie::toAgentName, TEXT)
                        .thenComparing(WorldSimulationNetwork.RelationshipTie::fromAgentId, TEXT)
                        .thenComparing(WorldSimulationNetwork.RelationshipTie::toAgentId, TEXT))
                .toList();
    }

    private static WorldSimulationNetwork.RelationshipTie tie(
            String fromId,
            String toId,
            RelationshipVector vector,
            Map<String, SimAgent> agents,
            RelationshipProvenance provenance
    ) {
        return new WorldSimulationNetwork.RelationshipTie(
                fromId,
                label(fromId, agents),
                toId,
                label(toId, agents),
                metrics(vector),
                salience(vector),
                provenance == null ? null : name(provenance.getReason()),
                provenance == null ? null : provenance.getDetail(),
                provenance == null ? null : provenance.getWeek());
    }

    private static Map<String, RelationshipProvenance> latestProvenance(
            List<RelationshipProvenance> values
    ) {
        Map<String, RelationshipProvenance> result = new LinkedHashMap<>();
        safe(values).stream()
                .filter(value -> value != null
                        && value.getFromAgentId() != null
                        && value.getToAgentId() != null)
                .sorted(Comparator.comparingInt(RelationshipProvenance::getWeek))
                .forEach(value -> result.put(
                        pairKey(value.getFromAgentId(), value.getToAgentId()), value));
        return result;
    }

    private static WorldSimulationNetwork.NetworkGraph graph(
            int fallbackWeek,
            String partyId,
            Map<String, SimAgent> agents,
            GraphSnapshot snapshot
    ) {
        if (snapshot == null) {
            return WorldSimulationNetwork.NetworkGraph.empty(fallbackWeek);
        }

        List<GraphSnapshot.Node> selectedNodes = safe(snapshot.getNodes()).stream()
                .filter(Objects::nonNull)
                .filter(value -> value.getId() != null && !value.getId().isBlank())
                .sorted(Comparator.comparingInt(
                                (GraphSnapshot.Node value) ->
                                        Objects.equals(value.getId(), partyId) ? 0 : 1)
                        .thenComparing(Comparator.comparingDouble(
                                GraphSnapshot.Node::getWeight).reversed())
                        .thenComparing(GraphSnapshot.Node::getId, TEXT))
                .limit(MAX_GRAPH_NODES)
                .toList();
        Set<String> selectedIds = new HashSet<>(selectedNodes.stream()
                .map(GraphSnapshot.Node::getId)
                .filter(Objects::nonNull)
                .toList());

        List<WorldSimulationNetwork.Node> nodes = selectedNodes.stream()
                .map(value -> node(value, agents, safeMap(snapshot.getCommunities()).get(value.getId())))
                .toList();
        List<WorldSimulationNetwork.Edge> edges = safe(snapshot.getEdges()).stream()
                .filter(Objects::nonNull)
                .filter(value -> selectedIds.contains(value.getFrom())
                        && selectedIds.contains(value.getTo()))
                .sorted(Comparator.comparingDouble(GraphSnapshot.Edge::getWeight).reversed()
                        .thenComparing(GraphSnapshot.Edge::getId, TEXT))
                .limit(MAX_GRAPH_EDGES)
                .map(WorldSimulationNetworkProjector::edge)
                .toList();
        Map<String, Integer> communities = new LinkedHashMap<>();
        safeMap(snapshot.getCommunities()).entrySet().stream()
                .filter(value -> selectedIds.contains(value.getKey()))
                .sorted(Map.Entry.comparingByKey(TEXT))
                .forEach(value -> communities.put(value.getKey(), value.getValue()));

        return new WorldSimulationNetwork.NetworkGraph(
                true,
                snapshot.getWeek(),
                snapshot.isPslUsed(),
                snapshot.getGroundRuleCount(),
                snapshot.getBeliefContension(),
                snapshot.getBeliefConflictCount(),
                nodes,
                edges,
                communities,
                influences(snapshot.getInfluenceResults(), MAX_INFLUENCES),
                influences(snapshot.getInformationUpdates(), MAX_INFORMATION_UPDATES),
                influences(snapshot.getSecretUpdates(), MAX_SECRET_UPDATES),
                safe(snapshot.getDerivedFacts()).stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(WorldFact::getConfidence).reversed()
                                .thenComparing(WorldFact::getAtomKey, TEXT))
                        .limit(MAX_FACTS)
                        .map(WorldSimulationNetworkProjector::fact)
                        .toList(),
                safe(snapshot.getAttributions()).stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(
                                        GraphSnapshot.Attribution::getInfluenceScore).reversed()
                                .thenComparing(GraphSnapshot.Attribution::getTargetNodeId, TEXT))
                        .limit(MAX_ATTRIBUTIONS)
                        .map(WorldSimulationNetworkProjector::attribution)
                        .toList(),
                safe(snapshot.getClaimReports()).stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(
                                        GraphSnapshot.ClaimInconsistencyReport::getContension).reversed()
                                .thenComparing(GraphSnapshot.ClaimInconsistencyReport::getClaimAtom, TEXT))
                        .limit(MAX_CLAIM_REPORTS)
                        .map(WorldSimulationNetworkProjector::claimReport)
                        .toList(),
                safe(snapshot.getClaimDossiers()).stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(
                                        GraphSnapshot.ClaimDossierInsight::getFusedScore).reversed()
                                .thenComparing(GraphSnapshot.ClaimDossierInsight::getSubjectId, TEXT)
                                .thenComparing(GraphSnapshot.ClaimDossierInsight::getPredicate, TEXT))
                        .limit(MAX_CLAIM_DOSSIERS)
                        .map(WorldSimulationNetworkProjector::claimDossier)
                        .toList());
    }

    private static WorldSimulationNetwork.Node node(
            GraphSnapshot.Node value,
            Map<String, SimAgent> agents,
            Integer communityId
    ) {
        SimAgent agent = agents.get(value.getId());
        AgentContinuity continuity = agent == null ? null : agent.getContinuity();
        return new WorldSimulationNetwork.Node(
                value.getId(),
                value.getType(),
                value.getLabel(),
                value.getWeight(),
                value.getTags(),
                value.getAttributes(),
                communityId,
                agent == null ? null : name(agent.getRole()),
                agent == null ? null : name(agent.getTier()),
                continuity == null ? null : continuity.getCurrentActionLabel(),
                continuity == null ? null : name(continuity.getPartyPredisposition()));
    }

    private static WorldSimulationNetwork.Edge edge(GraphSnapshot.Edge value) {
        return new WorldSimulationNetwork.Edge(
                value.getId(), value.getFrom(), value.getTo(), value.getType(),
                value.getWeight(), value.getVisibility(), value.getSecrecy(),
                value.getTags(), value.getAttributes());
    }

    private static List<WorldSimulationNetwork.Influence> influences(
            List<GraphSnapshot.Influence> values,
            int maximum
    ) {
        return safe(values).stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(GraphSnapshot.Influence::getAffectedness).reversed()
                        .thenComparing(GraphSnapshot.Influence::getId, TEXT))
                .limit(maximum)
                .map(WorldSimulationNetworkProjector::influence)
                .toList();
    }

    private static WorldSimulationNetwork.Influence influence(GraphSnapshot.Influence value) {
        return new WorldSimulationNetwork.Influence(
                value.getId(), value.getSourceNodeId(), value.getTargetAgentId(),
                value.getTargetAgentName(), value.getInformationKind(), value.getRumorId(),
                value.getSecretId(), value.getSituationId(), value.getAffectedness(),
                value.getKnowledge(), value.getEdgeStrength(), value.getGraphDistance(),
                value.getPolicyWeight(), value.getPath(), value.getRationale(), value.getTags(),
                value.getTraceContext());
    }

    private static WorldSimulationNetwork.Fact fact(WorldFact value) {
        return new WorldSimulationNetwork.Fact(
                value.getAtomKey(), value.getValue(), value.getConfidence(),
                value.getSupportingFactKeys(), value.getSupportingRuleIds(),
                value.getRunId(), value.getWeek(), value.isObserved());
    }

    private static WorldSimulationNetwork.Attribution attribution(GraphSnapshot.Attribution value) {
        return new WorldSimulationNetwork.Attribution(
                value.getTargetNodeId(), value.getTargetLabel(), value.getCauseEventId(),
                value.getCauseLabel(), value.getInfluenceScore(), value.getDecayedScore(),
                value.getCauseWeek());
    }

    private static WorldSimulationNetwork.ClaimReport claimReport(
            GraphSnapshot.ClaimInconsistencyReport value
    ) {
        return new WorldSimulationNetwork.ClaimReport(
                value.getClaimAtom(), value.getContension(), value.getBlame(),
                value.getConflicts(), value.getMinRepair());
    }

    private static WorldSimulationNetwork.ClaimDossier claimDossier(
            GraphSnapshot.ClaimDossierInsight value
    ) {
        return new WorldSimulationNetwork.ClaimDossier(
                value.getSubjectId(), value.getPredicate(), value.getObjectId(),
                value.getFusedScore(), value.getSupporting(), value.getRefuting());
    }

    private static WorldSimulationNetwork.RelationshipMetrics metrics(RelationshipVector value) {
        if (value == null) {
            return null;
        }
        return new WorldSimulationNetwork.RelationshipMetrics(
                value.getAffinity(), value.getAttraction(), value.getEnvy(), value.getFear(),
                value.getObligation(), value.getRespect(), value.getSuspicion(), value.getTrust());
    }

    private static double salience(RelationshipVector value) {
        if (value == null) {
            return 0.0;
        }
        return Math.max(
                Math.max(Math.abs(value.getAffinity() - 0.5), value.getAttraction()),
                Math.max(
                        Math.max(value.getEnvy(), value.getFear()),
                        Math.max(
                                Math.max(value.getObligation(), Math.abs(value.getRespect() - 0.5)),
                                Math.max(value.getSuspicion(), Math.abs(value.getTrust() - 0.5)))));
    }

    private static String label(String id, Map<String, SimAgent> agents) {
        SimAgent agent = agents.get(id);
        return agent == null || agent.getName() == null || agent.getName().isBlank()
                ? id : agent.getName();
    }

    private static String pairKey(String from, String to) {
        return from + "\u0000" + to;
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static <K, V> Map<K, V> safeMap(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }

    private static Map<String, Map<String, RelationshipVector>> safeNestedMap(
            Map<String, Map<String, RelationshipVector>> values
    ) {
        return values == null ? Map.of() : values;
    }
}