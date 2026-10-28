package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, immutable player-facing projection of the simulation's social and intrigue network.
 *
 * <p>The projection joins directed relationships, their provenance, graph structure, and reasoning
 * outputs so Play, MCP clients, plugins, and future Studio tools can consume one coherent week
 * without depending on the mutable world-simulation aggregate.</p>
 */
public record WorldSimulationNetwork(
        String schemaVersion,
        Long simulationId,
        int week,
        NetworkSummary summary,
        PartyFocus party,
        List<PartyRelationship> partyRelationships,
        List<RelationshipTie> strongestRelationships,
        NetworkGraph graph
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-network.v1";

    public WorldSimulationNetwork {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        summary = summary == null ? new NetworkSummary(0, 0, 0, 0, 0, 0, 0, false) : summary;
        partyRelationships = copy(partyRelationships);
        strongestRelationships = copy(strongestRelationships);
        graph = graph == null ? NetworkGraph.empty(week) : graph;
    }

    public record NetworkSummary(
            int relationshipCount,
            int partyConnectionCount,
            int graphNodeCount,
            int graphEdgeCount,
            int communityCount,
            int influenceCount,
            int claimConflictCount,
            boolean graphAvailable
    ) {
    }

    public record PartyFocus(String agentId, String label) {
    }

    public record RelationshipMetrics(
            double affinity,
            double attraction,
            double envy,
            double fear,
            double obligation,
            double respect,
            double suspicion,
            double trust
    ) {
    }

    public record PartyRelationship(
            String agentId,
            String name,
            String role,
            String tier,
            String currentAction,
            String partyDisposition,
            RelationshipMetrics towardParty,
            RelationshipMetrics fromParty,
            double salience
    ) {
    }

    public record RelationshipTie(
            String fromAgentId,
            String fromAgentName,
            String toAgentId,
            String toAgentName,
            RelationshipMetrics metrics,
            double salience,
            String provenanceReason,
            String provenanceDetail,
            Integer provenanceWeek
    ) {
    }

    public record NetworkGraph(
            boolean available,
            int week,
            boolean pslUsed,
            int groundRuleCount,
            double beliefContension,
            int beliefConflictCount,
            List<Node> nodes,
            List<Edge> edges,
            Map<String, Integer> communities,
            List<Influence> influences,
            List<Influence> informationUpdates,
            List<Influence> secretUpdates,
            List<Fact> facts,
            List<Attribution> attributions,
            List<ClaimReport> claimReports,
            List<ClaimDossier> claimDossiers
    ) {
        public NetworkGraph {
            nodes = copy(nodes);
            edges = copy(edges);
            communities = copyMap(communities);
            influences = copy(influences);
            informationUpdates = copy(informationUpdates);
            secretUpdates = copy(secretUpdates);
            facts = copy(facts);
            attributions = copy(attributions);
            claimReports = copy(claimReports);
            claimDossiers = copy(claimDossiers);
        }

        public static NetworkGraph empty(int week) {
            return new NetworkGraph(
                    false, week, false, 0, 0.0, 0,
                    List.of(), List.of(), Map.of(), List.of(), List.of(), List.of(),
                    List.of(), List.of(), List.of(), List.of());
        }
    }

    public record Node(
            String id,
            String type,
            String label,
            double weight,
            List<String> tags,
            Map<String, String> attributes,
            Integer communityId,
            String role,
            String tier,
            String currentAction,
            String partyDisposition
    ) {
        public Node {
            tags = copy(tags);
            attributes = copyMap(attributes);
        }
    }

    public record Edge(
            String id,
            String from,
            String to,
            String type,
            double weight,
            double visibility,
            double secrecy,
            List<String> tags,
            Map<String, String> attributes
    ) {
        public Edge {
            tags = copy(tags);
            attributes = copyMap(attributes);
        }
    }

    public record Influence(
            String id,
            String sourceNodeId,
            String targetAgentId,
            String targetAgentName,
            String informationKind,
            String rumorId,
            String secretId,
            String situationId,
            double affectedness,
            double knowledge,
            double edgeStrength,
            int graphDistance,
            double policyWeight,
            List<String> path,
            List<String> rationale,
            List<String> tags,
            String traceContext
    ) {
        public Influence {
            path = copy(path);
            rationale = copy(rationale);
            tags = copy(tags);
        }
    }

    public record Fact(
            String atomKey,
            double value,
            double confidence,
            List<String> supportingFactKeys,
            List<String> supportingRuleIds,
            String runId,
            int week,
            boolean observed
    ) {
        public Fact {
            supportingFactKeys = copy(supportingFactKeys);
            supportingRuleIds = copy(supportingRuleIds);
        }
    }

    public record Attribution(
            String targetNodeId,
            String targetLabel,
            String causeEventId,
            String causeLabel,
            double influenceScore,
            double decayedScore,
            int causeWeek
    ) {
    }

    public record ClaimReport(
            String claimAtom,
            double contension,
            int blame,
            List<String> conflicts,
            List<String> minRepair
    ) {
        public ClaimReport {
            conflicts = copy(conflicts);
            minRepair = copy(minRepair);
        }
    }

    public record ClaimDossier(
            String subjectId,
            String predicate,
            String objectId,
            double fusedScore,
            List<String> supporting,
            List<String> refuting
    ) {
        public ClaimDossier {
            supporting = copy(supporting);
            refuting = copy(refuting);
        }
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static <K, V> Map<K, V> copyMap(Map<K, V> values) {
        return values == null || values.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
