package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * App-owned snapshot of the weekly intrigue graph and reasoning outputs.
 * kompile-graph-reasoning types never escape GraphReasoningSystem; everything
 * the UI or persistence sees is projected into these POJOs.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GraphSnapshot {

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private List<Node> nodes = new ArrayList<>();

    @Builder.Default
    private List<Edge> edges = new ArrayList<>();

    @Builder.Default
    private List<Influence> influenceResults = new ArrayList<>();

    @Builder.Default
    private List<Influence> informationUpdates = new ArrayList<>();

    @Builder.Default
    private List<Influence> secretUpdates = new ArrayList<>();

    /** Louvain community id per node id. */
    @Builder.Default
    private Map<String, Integer> communities = new LinkedHashMap<>();

    /** Structural importance from the unified graph/hybrid reasoning pass. */
    @Builder.Default
    private List<RankedNode> rankedNodes = new ArrayList<>();

    /** Metadata describing the unified graph used as the reasoning entry point this week. */
    @Builder.Default
    private Map<String, Object> unifiedGraphMeta = new LinkedHashMap<>();

    /** FOL-derived structured facts this week. */
    @Builder.Default
    private List<WorldFact> derivedFacts = new ArrayList<>();

    /** Temporal attributions: which past events explain current pressure. */
    @Builder.Default
    private List<Attribution> attributions = new ArrayList<>();

    @Builder.Default
    private boolean pslUsed = false;

    @Builder.Default
    private int groundRuleCount = 0;

    /** OWL RL inconsistencies from the typed reasoning pass (per-week, not in state hash). */
    @Builder.Default
    private List<WorldInconsistency> worldInconsistencies = new ArrayList<>();

    /** Belnap contension over the world-fact store: 0 = coherent, 1 = maximally conflicted. */
    @Builder.Default
    private double beliefContension = 0.0;

    /** Number of atoms with strong evidence both for and against (Belnap B marks). */
    @Builder.Default
    private int beliefConflictCount = 0;

    /** Per-claim inconsistency reports for the most conflicted atoms this week. */
    @Builder.Default
    private List<ClaimInconsistencyReport> claimReports = new ArrayList<>();

    /** Evidence dossiers for lore claims: graph corroboration for and against each claim. */
    @Builder.Default
    private List<ClaimDossierInsight> claimDossiers = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Node {
        private String id;
        /** agent | faction | house | region | settlement | situation | rumor | secret | lore | npc_lore */
        private String type;
        private String label;
        @Builder.Default
        private double weight = 1.0;
        @Builder.Default
        private List<String> tags = new ArrayList<>();
        @Builder.Default
        private Map<String, String> attributes = new LinkedHashMap<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Edge {
        private String id;
        private String from;
        private String to;
        /** relationship | faction_membership | household | location | pressure_exposure |
         *  rumor_flow | secret_tie | policy_target | intrigue_channel | faction_relation |
         *  settlement_region | lore_relevance | source_lore */
        private String type;
        @Builder.Default
        private double weight = 0.5;
        @Builder.Default
        private double visibility = 0.5;
        @Builder.Default
        private double secrecy = 0.0;
        @Builder.Default
        private List<String> tags = new ArrayList<>();
        @Builder.Default
        private Map<String, String> attributes = new LinkedHashMap<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RankedNode {
        private String id;
        private String label;
        private String type;
        @Builder.Default
        private double score = 0.0;
        @Builder.Default
        private double structuralScore = 0.0;
        @Builder.Default
        private double semanticScore = 0.0;
        @Builder.Default
        private List<String> rationale = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Influence {
        private String id;
        private String sourceNodeId;
        private String targetAgentId;
        private String targetAgentName;
        /** rumor | secret | situation | pressure */
        private String informationKind;
        private String rumorId;
        private String secretId;
        private String situationId;
        @Builder.Default
        private double affectedness = 0.0;
        @Builder.Default
        private double knowledge = 0.0;
        @Builder.Default
        private double edgeStrength = 0.0;
        @Builder.Default
        private int graphDistance = 0;
        @Builder.Default
        private double policyWeight = 0.0;
        @Builder.Default
        private List<String> path = new ArrayList<>();
        @Builder.Default
        private List<String> rationale = new ArrayList<>();
        @Builder.Default
        private List<String> tags = new ArrayList<>();
        /** Rendered PSL MAP → KKT reasoning trace for this influence (strongest influences only). */
        private String traceContext;
    }

    /** Belnap/contension report for one contested claim atom (claim-verification port). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ClaimInconsistencyReport {
        private String claimAtom;
        @Builder.Default
        private double contension = 0.0;
        @Builder.Default
        private int blame = 0;
        @Builder.Default
        private List<String> conflicts = new ArrayList<>();
        @Builder.Default
        private List<String> minRepair = new ArrayList<>();
    }

    /** Graph-evidence dossier for one lore claim triple (claim-verification port). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ClaimDossierInsight {
        private String subjectId;
        private String predicate;
        private String objectId;
        /** Fused corroboration score: 0 = refuted, 0.5 = unknown, 1 = corroborated. */
        @Builder.Default
        private double fusedScore = 0.5;
        @Builder.Default
        private List<String> supporting = new ArrayList<>();
        @Builder.Default
        private List<String> refuting = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Attribution {
        private String targetNodeId;
        private String targetLabel;
        private String causeEventId;
        private String causeLabel;
        @Builder.Default
        private double influenceScore = 0.0;
        @Builder.Default
        private double decayedScore = 0.0;
        @Builder.Default
        private int causeWeek = 0;
    }
}
