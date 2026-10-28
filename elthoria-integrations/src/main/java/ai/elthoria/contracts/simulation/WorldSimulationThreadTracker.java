package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, bounded story-thread workspace for Play, plugins, and external integrations.
 *
 * <p>The projection joins game-scoped campaign threads with the latest simulation story
 * signals, objective tracks, emerging connections, and learned rule-weight metadata. Read
 * affordances are descriptive only; callers must explicitly invoke the existing command
 * boundaries to mutate feedback or tuning.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationThreadTracker(
        String schemaVersion,
        Long simulationId,
        Long gameId,
        int week,
        String title,
        Summary summary,
        List<CampaignThread> campaignThreads,
        List<NarrativeSignal> narrativeSignals,
        ObjectivePortfolio objectives,
        List<EmergingConnection> emergingConnections,
        LearningProfile learningProfile
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-simulation-thread-tracker.v1";

    public WorldSimulationThreadTracker {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        title = title == null || title.isBlank() ? "World threads" : title;
        summary = summary == null ? Summary.empty() : summary;
        campaignThreads = campaignThreads == null ? List.of() : List.copyOf(campaignThreads);
        narrativeSignals = narrativeSignals == null ? List.of() : List.copyOf(narrativeSignals);
        objectives = objectives == null ? ObjectivePortfolio.empty() : objectives;
        emergingConnections = emergingConnections == null
                ? List.of() : List.copyOf(emergingConnections);
        learningProfile = learningProfile == null ? LearningProfile.empty() : learningProfile;
    }

    public record Summary(
            int campaignThreadCount,
            int activeThreadCount,
            int resolvedThreadCount,
            int narrativeSignalCount,
            int urgentSignalCount,
            int objectiveCount,
            int emergingConnectionCount,
            int highConfidenceConnectionCount
    ) {
        public static Summary empty() {
            return new Summary(0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    public record CampaignThread(
            String id,
            Long threadId,
            String title,
            String description,
            String status,
            boolean active,
            ActionAffordance navigation
    ) {
        public CampaignThread {
            id = id == null ? "" : id;
            title = title == null || title.isBlank() ? "Untitled thread" : title;
            description = description == null ? "" : description;
            status = status == null || status.isBlank() ? "unknown" : status;
            navigation = navigation == null ? ActionAffordance.disabled() : navigation;
        }
    }

    public record NarrativeSignal(
            String id,
            Long threadId,
            String questId,
            String title,
            String description,
            String kind,
            String status,
            double pressure,
            double urgency,
            double visibility,
            int week,
            SourceLinks sources,
            List<NamedReference> participants,
            List<String> tags,
            ActionAffordance navigation
    ) {
        public NarrativeSignal {
            id = id == null ? "" : id;
            title = title == null || title.isBlank() ? "Unresolved lead" : title;
            description = description == null ? "" : description;
            kind = kind == null || kind.isBlank() ? "Unknown" : kind;
            status = status == null || status.isBlank() ? "developing" : status;
            sources = sources == null ? SourceLinks.empty() : sources;
            participants = participants == null ? List.of() : List.copyOf(participants);
            tags = tags == null ? List.of() : List.copyOf(tags);
            navigation = navigation == null ? ActionAffordance.disabled() : navigation;
        }
    }

    public record NamedReference(
            String id,
            String label,
            String kind
    ) {
        public NamedReference {
            id = id == null ? "" : id;
            label = label == null || label.isBlank() ? id : label;
            kind = kind == null || kind.isBlank() ? "entity" : kind;
        }
    }

    public record SourceLinks(
            String rumorId,
            String eventId,
            String graphInfluenceId
    ) {
        public static SourceLinks empty() {
            return new SourceLinks(null, null, null);
        }
    }

    public record ObjectivePortfolio(
            Objective flagship,
            List<Objective> supporting,
            List<ObjectiveOutcome> recentOutcomes,
            String lastOutcomeTier,
            int generatedWeek
    ) {
        public ObjectivePortfolio {
            supporting = supporting == null ? List.of() : List.copyOf(supporting);
            recentOutcomes = recentOutcomes == null ? List.of() : List.copyOf(recentOutcomes);
        }

        public static ObjectivePortfolio empty() {
            return new ObjectivePortfolio(null, List.of(), List.of(), null, 0);
        }
    }

    public record Objective(
            String id,
            String label,
            String description,
            String status,
            double progress,
            double risk,
            double weight,
            int lastUpdatedWeek,
            String lastOutcomeTier,
            Double successThreshold,
            Double failureThreshold,
            Double terminalFailureThreshold
    ) {
        public Objective {
            id = id == null ? "" : id;
            label = label == null || label.isBlank() ? "Unnamed objective" : label;
            description = description == null ? "" : description;
            status = status == null || status.isBlank() ? "Active" : status;
        }
    }

    public record ObjectiveOutcome(
            String id,
            String source,
            String actionId,
            String actorId,
            int week,
            String tier,
            double pressureCreated,
            String summary,
            double visibility,
            List<String> tags
    ) {
        public ObjectiveOutcome {
            id = id == null ? "" : id;
            source = source == null || source.isBlank() ? "WeeklySimulation" : source;
            tier = tier == null || tier.isBlank() ? "Unknown" : tier;
            summary = summary == null ? "" : summary;
            tags = tags == null ? List.of() : List.copyOf(tags);
        }
    }

    public record EmergingConnection(
            String id,
            NamedReference from,
            NamedReference to,
            String relationType,
            String relationLabel,
            double plausibility,
            String note,
            String feedbackKind,
            ReasoningSignal reasoning,
            ActionAffordance plausibleFeedback,
            ActionAffordance implausibleFeedback
    ) {
        public EmergingConnection {
            id = id == null ? "" : id;
            relationType = relationType == null || relationType.isBlank()
                    ? "RELATED_TO" : relationType;
            relationLabel = relationLabel == null || relationLabel.isBlank()
                    ? relationType : relationLabel;
            note = note == null ? "" : note;
            feedbackKind = feedbackKind == null || feedbackKind.isBlank()
                    ? "trust" : feedbackKind;
            plausibleFeedback = plausibleFeedback == null
                    ? ActionAffordance.disabled() : plausibleFeedback;
            implausibleFeedback = implausibleFeedback == null
                    ? ActionAffordance.disabled() : implausibleFeedback;
        }
    }

    public record ReasoningSignal(
            String relationType,
            double support,
            double uncertainty,
            double expectation
    ) {
    }

    public record LearningProfile(
            String programId,
            List<Integer> versions,
            Integer latestVersion,
            List<LearningWeight> weights,
            ActionAffordance revert,
            ActionAffordance reset
    ) {
        public LearningProfile {
            versions = versions == null ? List.of() : List.copyOf(versions);
            weights = weights == null ? List.of() : List.copyOf(weights);
            revert = revert == null ? ActionAffordance.disabled() : revert;
            reset = reset == null ? ActionAffordance.disabled() : reset;
        }

        public static LearningProfile empty() {
            return new LearningProfile(null, List.of(), null, List.of(),
                    ActionAffordance.disabled(), ActionAffordance.disabled());
        }
    }

    public record LearningWeight(
            String key,
            String label,
            double value
    ) {
        public LearningWeight {
            key = key == null ? "" : key;
            label = label == null || label.isBlank() ? key : label;
        }
    }

    public record ActionAffordance(
            String actionId,
            String label,
            boolean enabled,
            Map<String, String> parameters
    ) {
        public ActionAffordance {
            actionId = actionId == null ? "" : actionId;
            label = label == null ? "" : label;
            parameters = parameters == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
        }

        public static ActionAffordance disabled() {
            return new ActionAffordance("", "", false, Map.of());
        }
    }
}
