package ai.elthoria.worldsim.decision;

import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;
import ai.elthoria.worldsim.model.WeekResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class WorldSimulationDecisionWorkbenchProjector {

    private static final int MAX_CHOICES = 12;
    private static final int MAX_CONSEQUENCES = 24;
    private static final int MAX_TERMINAL_RISKS = 12;
    private static final int MAX_SOURCE_IDS = 24;
    private static final int MAX_TAGS = 24;
    private static final int MAX_REWARDS = 16;
    private static final int MAX_TREE_DEPTH = 4;
    private static final int MAX_TREE_CHILDREN = 12;
    private static final int MAX_TREE_NODES = 1024;
    private static final Comparator<String> TEXT =
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

    private WorldSimulationDecisionWorkbenchProjector() {
    }

    public static WorldSimulationDecisionWorkbench project(Long simulationId, WeekResult latest) {
        if (latest == null) {
            return empty(simulationId);
        }

        List<WeekResult.GameplayChoice> allChoices = safeList(latest.getGameplayChoices()).stream()
                .filter(Objects::nonNull)
                .filter(choice -> present(choice.getId()))
                .toList();
        List<WeekResult.GameplayChoice> selectedChoices = allChoices.stream()
                .sorted(Comparator.comparingDouble(
                                WeekResult.GameplayChoice::getImportanceScore).reversed()
                        .thenComparing(Comparator.comparingDouble(
                                WeekResult.GameplayChoice::getMagnitude).reversed())
                        .thenComparing(WeekResult.GameplayChoice::getLabel, TEXT)
                        .thenComparing(WeekResult.GameplayChoice::getId, TEXT))
                .limit(MAX_CHOICES)
                .toList();

        List<WeekResult.SignificantEvent> allConsequences =
                safeList(latest.getSignificantEvents()).stream()
                        .filter(Objects::nonNull)
                        .filter(event -> present(event.getId()))
                        .toList();
        List<WeekResult.SignificantEvent> selectedConsequences = allConsequences.stream()
                .sorted(Comparator
                        .comparing((WeekResult.SignificantEvent event) ->
                                !"Due".equalsIgnoreCase(event.getStatus()))
                        .thenComparingInt(WeekResult.SignificantEvent::getWeekDue)
                        .thenComparing(Comparator.comparingDouble(
                                WeekResult.SignificantEvent::getImportanceScore).reversed())
                        .thenComparing(WeekResult.SignificantEvent::getTitle, TEXT)
                        .thenComparing(WeekResult.SignificantEvent::getId, TEXT))
                .limit(MAX_CONSEQUENCES)
                .toList();

        List<WeekResult.TerminalForecast> allTerminalRisks =
                safeList(latest.getTerminalForecasts()).stream()
                        .filter(Objects::nonNull)
                        .filter(risk -> present(risk.getTerminalId()))
                        .toList();
        List<WeekResult.TerminalForecast> selectedTerminalRisks = allTerminalRisks.stream()
                .sorted(Comparator.comparingDouble(
                                WeekResult.TerminalForecast::getProbability).reversed()
                        .thenComparing(Comparator.comparingDouble(
                                WeekResult.TerminalForecast::getPressure).reversed())
                        .thenComparing(WeekResult.TerminalForecast::getLabel, TEXT)
                        .thenComparing(WeekResult.TerminalForecast::getTerminalId, TEXT))
                .limit(MAX_TERMINAL_RISKS)
                .toList();

        WorldSimulationDecisionWorkbench.Summary summary =
                new WorldSimulationDecisionWorkbench.Summary(
                        allChoices.size(),
                        selectedChoices.size(),
                        (int) allChoices.stream()
                                .filter(choice -> revealLevel(choice, "Direct")).count(),
                        (int) allChoices.stream()
                                .filter(choice -> revealLevel(choice, "InvestigativeLead")).count(),
                        (int) allChoices.stream()
                                .filter(choice -> choice.getImportanceScore() >= 0.7).count(),
                        allConsequences.size(),
                        selectedConsequences.size(),
                        (int) allConsequences.stream()
                                .filter(event -> "Due".equalsIgnoreCase(event.getStatus())).count(),
                        allTerminalRisks.size(),
                        selectedTerminalRisks.size());

        return new WorldSimulationDecisionWorkbench(
                WorldSimulationDecisionWorkbench.SCHEMA_VERSION,
                simulationId,
                latest.getWeek(),
                latest.getTitle(),
                summary,
                selectedChoices.stream().map(WorldSimulationDecisionWorkbenchProjector::choice).toList(),
                selectedConsequences.stream().map(WorldSimulationDecisionWorkbenchProjector::consequence).toList(),
                decisionNode(latest.getDecisionTree(), 0, new int[]{MAX_TREE_NODES}),
                selectedTerminalRisks.stream().map(WorldSimulationDecisionWorkbenchProjector::terminalRisk).toList());
    }

    private static WorldSimulationDecisionWorkbench.DecisionOption choice(
            WeekResult.GameplayChoice source
    ) {
        WeekResult.ChoiceContinuity continuity = source.getContinuity();
        WeekResult.ChoiceVisibility visibility = source.getVisibility();
        String actionId = source.getActionId();
        return new WorldSimulationDecisionWorkbench.DecisionOption(
                source.getId(),
                source.getLabel(),
                source.getDescription(),
                source.getImportanceScore(),
                source.getMagnitude(),
                source.getRelativeBand(),
                new WorldSimulationDecisionWorkbench.ActionAffordance(
                        actionId, source.getTargetId(), present(actionId)),
                new WorldSimulationDecisionWorkbench.SourceLinks(
                        boundedStrings(source.getSourceEventIds(), MAX_SOURCE_IDS),
                        boundedStrings(source.getSourcePressurePacketIds(), MAX_SOURCE_IDS),
                        boundedStrings(source.getSourceSituationIds(), MAX_SOURCE_IDS)),
                boundedStrings(source.getDomains(), MAX_TAGS),
                boundedStrings(source.getRisks(), MAX_TAGS),
                boundedStrings(source.getOpportunities(), MAX_TAGS),
                boundedRewards(source.getRewards()),
                continuity == null ? null
                        : new WorldSimulationDecisionWorkbench.ChoiceContinuity(
                                continuity.getSource(),
                                continuity.getScore(),
                                boundedStrings(continuity.getReasonTags(), MAX_TAGS),
                                boundedStrings(continuity.getSourceTags(), MAX_TAGS)),
                visibility == null ? null
                        : new WorldSimulationDecisionWorkbench.ChoiceVisibility(
                                visibility.getPlayerKnowledge(),
                                visibility.getRevealLevel(),
                                visibility.getPresentationMode(),
                                visibility.getScore(),
                                boundedStrings(visibility.getReasonTags(), MAX_TAGS),
                                boundedStrings(visibility.getEvidenceLabels(), MAX_TAGS)));
    }

    private static WorldSimulationDecisionWorkbench.ConsequenceForecast consequence(
            WeekResult.SignificantEvent source
    ) {
        return new WorldSimulationDecisionWorkbench.ConsequenceForecast(
                source.getId(),
                source.getTitle(),
                source.getDescription(),
                source.getStatus(),
                source.getWeekDue(),
                source.getImportanceScore(),
                source.getMagnitude(),
                source.getHorizon(),
                boundedStrings(source.getDomains(), MAX_TAGS),
                boundedStrings(source.getSourceTags(), MAX_TAGS));
    }

    private static WorldSimulationDecisionWorkbench.DecisionNode decisionNode(
            WeekResult.DecisionTreeNode source,
            int traversalDepth,
            int[] remainingNodes
    ) {
        if (source == null || traversalDepth > MAX_TREE_DEPTH || remainingNodes[0] == 0) {
            return null;
        }
        // One budget per projection, counting the root; retain a depth-first prefix in source order.
        remainingNodes[0]--;
        List<WorldSimulationDecisionWorkbench.DecisionNode> children = new ArrayList<>();
        if (traversalDepth < MAX_TREE_DEPTH) {
            for (WeekResult.DecisionTreeNode child : safeList(source.getChildren())) {
                if (remainingNodes[0] == 0 || children.size() == MAX_TREE_CHILDREN) {
                    break;
                }
                if (child != null) {
                    children.add(decisionNode(child, traversalDepth + 1, remainingNodes));
                }
            }
        }
        return new WorldSimulationDecisionWorkbench.DecisionNode(
                source.getId(),
                source.getKind(),
                source.getLabel(),
                source.getSummary(),
                source.getActionId(),
                source.getDepth(),
                source.getScore(),
                source.getMagnitude(),
                children);
    }

    private static WorldSimulationDecisionWorkbench.TerminalRisk terminalRisk(
            WeekResult.TerminalForecast source
    ) {
        return new WorldSimulationDecisionWorkbench.TerminalRisk(
                source.getTerminalId(),
                source.getLabel(),
                source.getPressure(),
                source.getProbability(),
                source.getHorizonWeeks(),
                boundedStrings(source.getDrivers(), MAX_TAGS));
    }

    private static boolean revealLevel(WeekResult.GameplayChoice choice, String expected) {
        return choice.getVisibility() != null
                && expected.equalsIgnoreCase(choice.getVisibility().getRevealLevel());
    }

    private static WorldSimulationDecisionWorkbench empty(Long simulationId) {
        return new WorldSimulationDecisionWorkbench(
                WorldSimulationDecisionWorkbench.SCHEMA_VERSION,
                simulationId,
                0,
                null,
                WorldSimulationDecisionWorkbench.Summary.empty(),
                List.of(),
                List.of(),
                null,
                List.of());
    }

    private static Map<String, Double> boundedRewards(Map<String, Double> source) {
        Map<String, Double> result = new LinkedHashMap<>();
        safeMap(source).entrySet().stream()
                .filter(entry -> present(entry.getKey()) && entry.getValue() != null)
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .limit(MAX_REWARDS)
                .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
        return result;
    }

    private static List<String> boundedStrings(List<String> values, int limit) {
        return safeList(values).stream()
                .filter(WorldSimulationDecisionWorkbenchProjector::present)
                .distinct()
                .limit(limit)
                .toList();
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static <K, V> Map<K, V> safeMap(Map<K, V> value) {
        return value == null ? Map.of() : value;
    }

    private static <T> List<T> safeList(List<T> value) {
        return value == null ? List.of() : value;
    }
}
