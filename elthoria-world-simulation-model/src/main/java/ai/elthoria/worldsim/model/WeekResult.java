package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything a GM sees after advancing a week. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WeekResult {

    @Builder.Default
    private int week = 0;

    private String title;

    @Builder.Default
    private List<VisibleEvent> majorEvents = new ArrayList<>();

    @Builder.Default
    private List<VisibleEvent> newIncidents = new ArrayList<>();

    @Builder.Default
    private List<VisibleEvent> traces = new ArrayList<>();

    @Builder.Default
    private List<String> worldChanges = new ArrayList<>();

    @Builder.Default
    private List<String> relationshipChanges = new ArrayList<>();

    @Builder.Default
    private List<String> deadlineChanges = new ArrayList<>();

    @Builder.Default
    private List<ConversationBeat> npcConversations = new ArrayList<>();

    @Builder.Default
    private List<GraphSnapshot.Influence> graphInsights = new ArrayList<>();

    @Builder.Default
    private List<GraphSnapshot.Influence> informationInsights = new ArrayList<>();

    @Builder.Default
    private List<GraphSnapshot.Influence> secretInsights = new ArrayList<>();

    @Builder.Default
    private List<GraphSnapshot.RankedNode> rankedGraphNodes = new ArrayList<>();

    @Builder.Default
    private List<QuestStorySignal> questStorySignals = new ArrayList<>();

    private ObjectiveLedgerState objectiveLedger;

    @Builder.Default
    private List<GameplayChoice> gameplayChoices = new ArrayList<>();

    @Builder.Default
    private List<SignificantEvent> significantEvents = new ArrayList<>();

    private DecisionTreeNode decisionTree;

    @Builder.Default
    private List<TerminalForecast> terminalForecasts = new ArrayList<>();

    @Builder.Default
    private List<ContradictionInsight> contradictions = new ArrayList<>();

    @Builder.Default
    private List<BeliefRevision> beliefRevisions = new ArrayList<>();

    /** Advisory KGE link forecasts — excluded from the deterministic state hash. */
    @Builder.Default
    private List<EmergingTie> emergingTies = new ArrayList<>();

    /** OWL RL consistency violations detected by the typed reasoning pass this week. */
    @Builder.Default
    private List<WorldInconsistency> worldInconsistencies = new ArrayList<>();

    /** Belnap per-claim inconsistency reports for the most conflicted atoms this week. */
    @Builder.Default
    private List<GraphSnapshot.ClaimInconsistencyReport> claimReports = new ArrayList<>();

    /** Evidence dossiers weighing graph support for and against contested lore claims. */
    @Builder.Default
    private List<GraphSnapshot.ClaimDossierInsight> claimDossiers = new ArrayList<>();

    private WorldSensitivity worldSensitivity;

    /** Table-oracle outcome for the week: chaos factor and any triggered table events. */
    private OracleSummary oracle;

    /** Scenes staged this week by the EvolvingWorld scene layer (arXiv:2607.17250). */
    @Builder.Default
    private List<Scene> scenes = new ArrayList<>();

    /** Structural trajectory scores over the retained scene window; null when scoring is off. */
    private TrajectoryMetrics trajectoryMetrics;

    @Builder.Default
    private SimSummaryMetrics metrics = new SimSummaryMetrics();

    @Builder.Default
    private Debug debug = new Debug();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class VisibleEvent {
        private String incidentId;
        private String type;
        private String mode;
        private String summary;
        private String hexCoordinate;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GameplayChoice {
        private String id;
        private String actionId;
        private String label;
        private String description;
        @Builder.Default
        private double importanceScore = 0.0;
        @Builder.Default
        private double magnitude = 0.0;
        @Builder.Default
        private String relativeBand = "Local";
        private String targetId;
        @Builder.Default
        private List<String> sourceEventIds = new ArrayList<>();
        @Builder.Default
        private List<String> sourcePressurePacketIds = new ArrayList<>();
        @Builder.Default
        private List<String> sourceSituationIds = new ArrayList<>();
        @Builder.Default
        private List<String> domains = new ArrayList<>();
        @Builder.Default
        private List<String> risks = new ArrayList<>();
        @Builder.Default
        private List<String> opportunities = new ArrayList<>();
        @Builder.Default
        private Map<String, Double> rewards = new LinkedHashMap<>();
        /** Why this choice follows from what the party has actually seen. */
        private ChoiceContinuity continuity;
        /** What the party is allowed to know about this option. */
        private ChoiceVisibility visibility;
    }

    /**
     * Continuity provenance for a gameplay choice: which visible source it answers
     * and how well the action fits that source (ported from the otome sim's
     * GameplayChoiceContinuity).
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChoiceContinuity {
        /** Incident | Situation | PressurePacket | General */
        @Builder.Default
        private String source = "General";
        @Builder.Default
        private double score = 0.0;
        @Builder.Default
        private List<String> reasonTags = new ArrayList<>();
        @Builder.Default
        private List<String> sourceTags = new ArrayList<>();
    }

    /**
     * Party-knowledge gate for a gameplay choice (ported from the otome sim's
     * ScenarioActionVisibility): options the party has no visible lead for are
     * SpoilerLocked/Hidden and filtered out of the offered choices.
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChoiceVisibility {
        /** Known | Suspected | Unknown | SpoilerLocked */
        @Builder.Default
        private String playerKnowledge = "Unknown";
        /** Direct | InvestigativeLead | DebugOnly | Hidden */
        @Builder.Default
        private String revealLevel = "DebugOnly";
        /** ObservableIncident.PresentationMode name for how the lead presents. */
        @Builder.Default
        private String presentationMode = "Hidden";
        @Builder.Default
        private double score = 0.0;
        @Builder.Default
        private List<String> reasonTags = new ArrayList<>();
        @Builder.Default
        private List<String> evidenceLabels = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SignificantEvent {
        private String id;
        private String title;
        private String description;
        /** Forecast | Due */
        @Builder.Default
        private String status = "Forecast";
        @Builder.Default
        private int weekDue = 0;
        @Builder.Default
        private double importanceScore = 0.0;
        @Builder.Default
        private double magnitude = 0.0;
        @Builder.Default
        private String horizon = "OneMonth";
        @Builder.Default
        private List<String> domains = new ArrayList<>();
        @Builder.Default
        private List<String> sourceTags = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DecisionTreeNode {
        private String id;
        /** Root | Choice | ImmediateEffect | HorizonEvent | Reward | Risk | NextChoice */
        @Builder.Default
        private String kind = "Root";
        private String label;
        private String summary;
        private String actionId;
        @Builder.Default
        private int depth = 0;
        @Builder.Default
        private double score = 0.0;
        @Builder.Default
        private double magnitude = 0.0;
        @Builder.Default
        private List<DecisionTreeNode> children = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TerminalForecast {
        /** kingdom_collapse | party_house_ruin | faction_takeover | regional_uprising | economic_ruin | war_engulfment */
        private String terminalId;
        private String label;
        @Builder.Default
        private double pressure = 0.0;
        /** Bayesian forecast probability when bayesForecastEnabled, else pressure-derived. */
        @Builder.Default
        private double probability = 0.0;
        @Builder.Default
        private int horizonWeeks = 12;
        @Builder.Default
        private List<String> drivers = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ContradictionInsight {
        private String factA;
        private String factB;
        private String entityId;
        private String reason;
        @Builder.Default
        private double severity = 0.3;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class BeliefRevision {
        private String retractedFactKey;
        @Builder.Default
        private List<String> unsupportedAtoms = new ArrayList<>();
        @Builder.Default
        private List<String> weakenedAtoms = new ArrayList<>();
        private String trigger;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EmergingTie {
        private String fromId;
        private String fromLabel;
        private String toId;
        private String toLabel;
        /** ALLIED_WITH | BETRAYS | TARGETS | ROMANCES */
        private String relationType;
        @Builder.Default
        private double plausibility = 0.0;
        @Builder.Default
        private boolean kgeBackfeed = false;
        private String kgeRelationType;
        private String kgeOpinionKey;
        @Builder.Default
        private double kgeBelief = 0.0;
        @Builder.Default
        private double kgeUncertainty = 1.0;
        @Builder.Default
        private double kgeExpectation = 0.0;
        private String note;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OracleSummary {
        @Builder.Default
        private boolean enabled = true;
        @Builder.Default
        private int chaosFactor = 5;
        @Builder.Default
        private int chaosDelta = 0;
        @Builder.Default
        private int injectedTableCount = 0;
        @Builder.Default
        private List<OracleEventView> events = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class OracleEventView {
        private String id;
        private String tableName;
        private String concept;
        private String focus;
        private String meaning;
        private String entry;
        @Builder.Default
        private double magnitude = 0.0;
        /** world | npc */
        @Builder.Default
        private String scope = "world";
        private String targetName;
        @Builder.Default
        private List<String> conceptAgentNames = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class WorldSensitivity {
        private String hingesOn;
        private String detail;
        @Builder.Default
        private double sensitivity = 0.0;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Debug {
        @Builder.Default
        private int activeRumorCount = 0;
        @Builder.Default
        private int activeSecretCount = 0;
        @Builder.Default
        private int graphNodeCount = 0;
        @Builder.Default
        private int graphEdgeCount = 0;
        @Builder.Default
        private double beliefContension = 0.0;
        @Builder.Default
        private int beliefConflictCount = 0;
        @Builder.Default
        private int graphInformationUpdateCount = 0;
        @Builder.Default
        private int hiddenEventCount = 0;
        @Builder.Default
        private List<String> selectedIncidentIds = new ArrayList<>();
        private String stateHash;
        @Builder.Default
        private long wallTimeMs = 0;
    }
}
