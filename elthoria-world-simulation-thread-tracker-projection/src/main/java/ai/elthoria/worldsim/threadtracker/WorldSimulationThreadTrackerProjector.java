package ai.elthoria.worldsim.threadtracker;

import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;
import ai.elthoria.worldsim.model.ObjectiveLedgerState;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.WeekResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Pure deterministic projection for the reusable story-thread workspace.
 */
public final class WorldSimulationThreadTrackerProjector {

    private static final int CAMPAIGN_THREAD_LIMIT = 50;
    private static final int SIGNAL_LIMIT = 32;
    private static final int OBJECTIVE_LIMIT = 24;
    private static final int OUTCOME_LIMIT = 16;
    private static final int CONNECTION_LIMIT = 32;
    private static final int DESCRIPTION_LIMIT = 2_000;

    private WorldSimulationThreadTrackerProjector() {
    }

    public static WorldSimulationThreadTracker project(WorldSimulationThreadTrackerInput input) {
        if (input == null) {
            return new WorldSimulationThreadTrackerProjector().projectInternal(
                    new WorldSimulationThreadTrackerInput(null, null, null, 0, null, null, List.of()));
        }
        return new WorldSimulationThreadTrackerProjector().projectInternal(input);
    }

    private WorldSimulationThreadTracker projectInternal(WorldSimulationThreadTrackerInput input) {
        Long simulationId = input.simulationId();
        Long gameId = input.gameId();
        WeekResult latest = input.latestWeek();
        RuleWeightVersionHistory weightHistory = input.weightHistory();
        List<WorldSimulationThreadTrackerInput.CampaignThread> persistedThreads =
                safeList(input.campaignThreads());

        List<WorldSimulationThreadTracker.CampaignThread> campaignThreads =
                campaignThreads(persistedThreads);
        Map<Long, String> threadTitles = threadTitles(campaignThreads);
        List<WorldSimulationThreadTracker.NarrativeSignal> signals =
                narrativeSignals(latest, threadTitles);
        WorldSimulationThreadTracker.ObjectivePortfolio objectives = objectives(latest);
        List<WorldSimulationThreadTracker.EmergingConnection> connections =
                emergingConnections(latest);
        WorldSimulationThreadTracker.LearningProfile learning = learningProfile(weightHistory);

        int activeCount = (int) campaignThreads.stream()
                .filter(WorldSimulationThreadTracker.CampaignThread::active)
                .count();
        int urgentCount = (int) signals.stream()
                .filter(signal -> signal.urgency() >= 0.7 || signal.pressure() >= 0.75)
                .count();
        int objectiveCount = (objectives.flagship() == null ? 0 : 1)
                + objectives.supporting().size();
        int highConfidenceCount = (int) connections.stream()
                .filter(connection -> connection.plausibility() >= 0.75)
                .count();

        return new WorldSimulationThreadTracker(
                null,
                simulationId,
                gameId,
                latest == null ? input.currentWeek() : latest.getWeek(),
                title(input.simulationName(), latest),
                new WorldSimulationThreadTracker.Summary(
                        campaignThreads.size(),
                        activeCount,
                        campaignThreads.size() - activeCount,
                        signals.size(),
                        urgentCount,
                        objectiveCount,
                        connections.size(),
                        highConfidenceCount),
                campaignThreads,
                signals,
                objectives,
                connections,
                learning);
    }

    private List<WorldSimulationThreadTracker.CampaignThread> campaignThreads(
            List<WorldSimulationThreadTrackerInput.CampaignThread> threads) {
        return threads.stream()
                .sorted(Comparator
                        .comparing((WorldSimulationThreadTrackerInput.CampaignThread thread) -> isActive(thread.getStatus()))
                        .reversed()
                        .thenComparing(Comparator.comparingLong(WorldSimulationThreadTrackerInput.CampaignThread::getId).reversed()))
                .limit(CAMPAIGN_THREAD_LIMIT)
                .map(thread -> new WorldSimulationThreadTracker.CampaignThread(
                        "campaign-thread:" + thread.getId(),
                        thread.getId(),
                        thread.getName(),
                        boundedText(thread.getDescription(), DESCRIPTION_LIMIT),
                        normalizedStatus(thread.getStatus()),
                        isActive(thread.getStatus()),
                        new WorldSimulationThreadTracker.ActionAffordance(
                                "open_campaign_thread",
                                "Open campaign thread",
                                thread.getId() > 0,
                                Map.of("threadId", String.valueOf(thread.getId())))))
                .toList();
    }

    private Map<Long, String> threadTitles(
            List<WorldSimulationThreadTracker.CampaignThread> threads) {
        Map<Long, String> titles = new LinkedHashMap<>();
        for (WorldSimulationThreadTracker.CampaignThread thread : threads) {
            if (thread.threadId() != null) {
                titles.put(thread.threadId(), thread.title());
            }
        }
        return titles;
    }

    private List<WorldSimulationThreadTracker.NarrativeSignal> narrativeSignals(
            WeekResult latest,
            Map<Long, String> threadTitles) {
        if (latest == null) {
            return List.of();
        }
        List<QuestStorySignal> source = safeList(latest.getQuestStorySignals());
        List<WorldSimulationThreadTracker.NarrativeSignal> signals = new ArrayList<>();
        for (int index = 0; index < source.size(); index++) {
            QuestStorySignal signal = source.get(index);
            if (signal == null) {
                continue;
            }
            String id = nonBlank(signal.getId()).orElse(
                    "story-signal:" + latest.getWeek() + ":" + index);
            String title = nonBlank(signal.getTitle())
                    .orElseGet(() -> signal.getThreadId() == null
                            ? "Unresolved lead"
                            : threadTitles.getOrDefault(signal.getThreadId(), "Thread "
                                    + signal.getThreadId()));
            signals.add(new WorldSimulationThreadTracker.NarrativeSignal(
                    id,
                    signal.getThreadId(),
                    signal.getQuestId(),
                    title,
                    boundedText(signal.getDescription(), DESCRIPTION_LIMIT),
                    signal.getKind() == null ? "Unknown" : signal.getKind().name(),
                    signalStatus(signal),
                    clamp(signal.getPressure()),
                    clamp(signal.getUrgency()),
                    clamp(signal.getVisibility()),
                    signal.getWeek(),
                    new WorldSimulationThreadTracker.SourceLinks(
                            signal.getSourceRumorId(),
                            signal.getSourceEventId(),
                            signal.getSourceGraphInfluenceId()),
                    participants(signal),
                    safeList(signal.getTags()).stream()
                            .filter(tag -> tag != null && !tag.isBlank())
                            .distinct()
                            .limit(12)
                            .toList(),
                    signalNavigation(signal)));
        }
        return signals.stream()
                .sorted(Comparator
                        .comparingDouble(WorldSimulationThreadTracker.NarrativeSignal::urgency)
                        .reversed()
                        .thenComparing(Comparator.comparingDouble(
                                WorldSimulationThreadTracker.NarrativeSignal::pressure).reversed())
                        .thenComparing(WorldSimulationThreadTracker.NarrativeSignal::id))
                .limit(SIGNAL_LIMIT)
                .toList();
    }

    private List<WorldSimulationThreadTracker.NamedReference> participants(
            QuestStorySignal signal) {
        Map<String, WorldSimulationThreadTracker.NamedReference> references =
                new LinkedHashMap<>();
        addReference(references, signal.getActorId(), "actor");
        addReference(references, signal.getSubjectId(), "subject");
        addReference(references, signal.getTargetId(), "target");
        addReference(references, signal.getLocationId(), "location");
        return List.copyOf(references.values());
    }

    private void addReference(
            Map<String, WorldSimulationThreadTracker.NamedReference> references,
            String id,
            String kind) {
        if (id == null || id.isBlank()) {
            return;
        }
        references.putIfAbsent(kind + ":" + id,
                new WorldSimulationThreadTracker.NamedReference(id, id, kind));
    }

    private WorldSimulationThreadTracker.ActionAffordance signalNavigation(
            QuestStorySignal signal) {
        if (signal.getThreadId() != null) {
            return new WorldSimulationThreadTracker.ActionAffordance(
                    "open_campaign_thread",
                    "Open campaign thread",
                    true,
                    Map.of("threadId", String.valueOf(signal.getThreadId())));
        }
        if (signal.getQuestId() != null && !signal.getQuestId().isBlank()) {
            return new WorldSimulationThreadTracker.ActionAffordance(
                    "open_world_quest",
                    "Open world quest",
                    true,
                    Map.of("questId", signal.getQuestId()));
        }
        return WorldSimulationThreadTracker.ActionAffordance.disabled();
    }

    private String signalStatus(QuestStorySignal signal) {
        if (signal.getUrgency() >= 0.7 || signal.getPressure() >= 0.75) {
            return "urgent";
        }
        if (signal.getPressure() >= 0.5) {
            return "pressured";
        }
        return "developing";
    }

    private WorldSimulationThreadTracker.ObjectivePortfolio objectives(WeekResult latest) {
        ObjectiveLedgerState ledger = latest == null ? null : latest.getObjectiveLedger();
        if (ledger == null) {
            return WorldSimulationThreadTracker.ObjectivePortfolio.empty();
        }
        WorldSimulationThreadTracker.Objective flagship = flagship(ledger.getFlagshipObjective());
        List<WorldSimulationThreadTracker.Objective> supporting =
                Optional.ofNullable(ledger.getSubObjectives()).orElseGet(Map::of)
                        .values().stream()
                        .filter(value -> value != null)
                        .sorted(Comparator
                                .comparingInt(ObjectiveLedgerState.ObjectiveSubObjectiveState
                                        ::getLastUpdatedWeek)
                                .reversed()
                                .thenComparing(Comparator.comparingDouble(
                                        ObjectiveLedgerState.ObjectiveSubObjectiveState::getWeight)
                                        .reversed())
                                .thenComparing(value -> Optional.ofNullable(value.getId())
                                        .orElse("")))
                        .limit(OBJECTIVE_LIMIT)
                        .map(this::supportingObjective)
                        .toList();
        List<WorldSimulationThreadTracker.ObjectiveOutcome> outcomes =
                safeList(ledger.getOutcomeHistory()).stream()
                        .filter(value -> value != null)
                        .sorted(Comparator
                                .comparingInt(ObjectiveLedgerState.ObjectiveOutcomeRecord::getWeek)
                                .reversed()
                                .thenComparing(value -> Optional.ofNullable(value.getId())
                                        .orElse("")))
                        .limit(OUTCOME_LIMIT)
                        .map(this::outcome)
                        .toList();
        return new WorldSimulationThreadTracker.ObjectivePortfolio(
                flagship,
                supporting,
                outcomes,
                ledger.getLastOutcomeTier(),
                ledger.getGeneratedWeek());
    }

    private WorldSimulationThreadTracker.Objective flagship(
            ObjectiveLedgerState.ObjectiveFlagship source) {
        if (source == null) {
            return null;
        }
        return new WorldSimulationThreadTracker.Objective(
                source.getId(),
                source.getLabel(),
                source.getSummary(),
                source.getStatus(),
                clamp(source.getProgress()),
                clamp(source.getRisk()),
                1.0,
                0,
                null,
                clamp(source.getSuccessThreshold()),
                clamp(source.getFailureThreshold()),
                clamp(source.getTerminalFailureThreshold()));
    }

    private WorldSimulationThreadTracker.Objective supportingObjective(
            ObjectiveLedgerState.ObjectiveSubObjectiveState source) {
        return new WorldSimulationThreadTracker.Objective(
                source.getId(),
                source.getLabel(),
                source.getDescription(),
                source.getStatus(),
                clamp(source.getProgress()),
                clamp(source.getRisk()),
                Math.max(0.0, source.getWeight()),
                source.getLastUpdatedWeek(),
                source.getLastOutcomeTier(),
                null,
                null,
                null);
    }

    private WorldSimulationThreadTracker.ObjectiveOutcome outcome(
            ObjectiveLedgerState.ObjectiveOutcomeRecord source) {
        return new WorldSimulationThreadTracker.ObjectiveOutcome(
                source.getId(),
                source.getSource(),
                source.getActionId(),
                source.getActorId(),
                source.getWeek(),
                source.getTier(),
                clamp(source.getPressureCreated()),
                boundedText(source.getSummary(), DESCRIPTION_LIMIT),
                clamp(source.getVisibility()),
                safeList(source.getTags()).stream()
                        .filter(tag -> tag != null && !tag.isBlank())
                        .distinct()
                        .limit(12)
                        .toList());
    }

    private List<WorldSimulationThreadTracker.EmergingConnection> emergingConnections(
            WeekResult latest) {
        if (latest == null) {
            return List.of();
        }
        List<WorldSimulationThreadTracker.EmergingConnection> connections = new ArrayList<>();
        for (WeekResult.EmergingTie tie : safeList(latest.getEmergingTies())) {
            if (tie == null) {
                continue;
            }
            String relationType = nonBlank(tie.getRelationType()).orElse("RELATED_TO");
            String feedbackKind = "BETRAYS".equalsIgnoreCase(relationType)
                    ? "suspicion" : "trust";
            String id = connectionId(tie, relationType);
            Map<String, String> parameters = Map.of(
                    "connectionId", id,
                    "kind", feedbackKind);
            connections.add(new WorldSimulationThreadTracker.EmergingConnection(
                    id,
                    reference(tie.getFromId(), tie.getFromLabel(), "source"),
                    reference(tie.getToId(), tie.getToLabel(), "target"),
                    relationType,
                    relationLabel(relationType),
                    clamp(tie.getPlausibility()),
                    boundedText(tie.getNote(), 600),
                    feedbackKind,
                    tie.isKgeBackfeed()
                            ? new WorldSimulationThreadTracker.ReasoningSignal(
                                    tie.getKgeRelationType(),
                                    clamp(tie.getKgeBelief()),
                                    clamp(tie.getKgeUncertainty()),
                                    clamp(tie.getKgeExpectation()))
                            : null,
                    new WorldSimulationThreadTracker.ActionAffordance(
                            "submit_thread_feedback",
                            "Mark plausible",
                            true,
                            with(parameters, "plausible", "true")),
                    new WorldSimulationThreadTracker.ActionAffordance(
                            "submit_thread_feedback",
                            "Mark implausible",
                            true,
                            with(parameters, "plausible", "false"))));
        }
        return connections.stream()
                .sorted(Comparator
                        .comparingDouble(WorldSimulationThreadTracker.EmergingConnection
                                ::plausibility)
                        .reversed()
                        .thenComparing(WorldSimulationThreadTracker.EmergingConnection::id))
                .limit(CONNECTION_LIMIT)
                .toList();
    }

    private WorldSimulationThreadTracker.NamedReference reference(
            String id,
            String label,
            String kind) {
        return new WorldSimulationThreadTracker.NamedReference(
                id,
                nonBlank(label).orElse(id),
                kind);
    }

    private String connectionId(WeekResult.EmergingTie tie, String relationType) {
        return "connection:"
                + key(tie.getFromId(), tie.getFromLabel())
                + ":" + relationType.toLowerCase(Locale.ROOT)
                + ":" + key(tie.getToId(), tie.getToLabel());
    }

    private String key(String id, String label) {
        String value = nonBlank(id).orElseGet(() -> nonBlank(label).orElse("unknown"));
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "-");
    }

    private WorldSimulationThreadTracker.LearningProfile learningProfile(
            RuleWeightVersionHistory history) {
        if (history == null) {
            return WorldSimulationThreadTracker.LearningProfile.empty();
        }
        List<WorldSimulationThreadTracker.LearningWeight> weights =
                Optional.ofNullable(history.latestWeights()).orElseGet(Map::of)
                        .entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> new WorldSimulationThreadTracker.LearningWeight(
                                entry.getKey(),
                                weightLabel(entry.getKey()),
                                Math.max(0.0, entry.getValue())))
                        .toList();
        Integer latestVersion = history.latestVersion();
        boolean hasVersion = latestVersion != null && latestVersion >= 0;
        boolean canRevert = latestVersion != null && latestVersion > 0;
        return new WorldSimulationThreadTracker.LearningProfile(
                history.programId(),
                history.versions(),
                latestVersion,
                weights,
                new WorldSimulationThreadTracker.ActionAffordance(
                        "revert_thread_learning",
                        "Revert learning",
                        canRevert,
                        canRevert
                                ? Map.of("version", String.valueOf(latestVersion - 1))
                                : Map.of()),
                new WorldSimulationThreadTracker.ActionAffordance(
                        "reset_thread_learning",
                        "Reset learning",
                        hasVersion || !weights.isEmpty(),
                        Map.of()));
    }

    private String weightLabel(String key) {
        if (key == null || key.isBlank()) {
            return "Unknown rule";
        }
        return switch (key) {
            case "trustSpreadWeight" -> "Trust carries information";
            case "fearSpreadWeight" -> "Fear accelerates reactions";
            case "secretLeakWeight" -> "Secrets escape containment";
            case "rumorSpreadWeight" -> "Rumors keep moving";
            case "suspicionFromSecretWeight" -> "Secrets create suspicion";
            case "skepticPriorWeight" -> "Skeptics resist claims";
            default -> key.replaceAll("([a-z])([A-Z])", "$1 $2");
        };
    }

    private String relationLabel(String relationType) {
        return switch (relationType.toUpperCase(Locale.ROOT)) {
            case "ALLIED_WITH" -> "may become allies";
            case "BETRAYS" -> "may betray";
            case "TARGETS" -> "may target";
            case "ROMANCES" -> "may form a romance";
            default -> relationType.toLowerCase(Locale.ROOT).replace('_', ' ');
        };
    }

    private String normalizedStatus(String status) {
        return nonBlank(status).map(value -> value.toLowerCase(Locale.ROOT))
                .orElse("unknown");
    }

    private boolean isActive(String status) {
        String value = normalizedStatus(status);
        return !List.of("resolved", "closed", "completed", "abandoned", "failed")
                .contains(value);
    }

    private String title(String simulationName, WeekResult latest) {
        if (latest != null && latest.getTitle() != null && !latest.getTitle().isBlank()) {
            return latest.getTitle();
        }
        if (simulationName != null && !simulationName.isBlank()) {
            return simulationName + " threads";
        }
        return "World threads";
    }

    private Map<String, String> with(
            Map<String, String> values,
            String key,
            String value) {
        Map<String, String> result = new LinkedHashMap<>(values);
        result.put(key, value);
        return result;
    }

    private String boundedText(String value, int limit) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim();
        return normalized.length() <= limit
                ? normalized
                : normalized.substring(0, limit - 1) + "…";
    }

    private double clamp(double value) {
        if (!Double.isFinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private Optional<String> nonBlank(String value) {
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }
}

