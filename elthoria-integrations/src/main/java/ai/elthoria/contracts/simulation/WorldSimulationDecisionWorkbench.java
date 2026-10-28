package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Map;

/**
 * Versioned, bounded decision workspace derived from the latest persisted world turn.
 *
 * <p>The contract is transport-neutral so the single-player UI, plugins, MCP tools,
 * and external clients can inspect the same choices and forecasts without consuming
 * the raw simulation aggregate. Action affordances are inert intents: consumers decide
 * whether to prepare or execute them.</p>
 */
public record WorldSimulationDecisionWorkbench(
        String schemaVersion,
        Long simulationId,
        int week,
        String title,
        Summary summary,
        List<DecisionOption> choices,
        List<ConsequenceForecast> consequences,
        DecisionNode decisionTree,
        List<TerminalRisk> terminalRisks
) {

    public static final String SCHEMA_VERSION =
            "elthoria.world-simulation-decision-workbench.v1";

    public WorldSimulationDecisionWorkbench {
        summary = summary == null ? Summary.empty() : summary;
        choices = choices == null ? List.of() : List.copyOf(choices);
        consequences = consequences == null ? List.of() : List.copyOf(consequences);
        terminalRisks = terminalRisks == null ? List.of() : List.copyOf(terminalRisks);
    }

    public record Summary(
            int choiceCount,
            int includedChoiceCount,
            int directChoiceCount,
            int investigativeChoiceCount,
            int highPriorityChoiceCount,
            int consequenceCount,
            int includedConsequenceCount,
            int dueConsequenceCount,
            int terminalRiskCount,
            int includedTerminalRiskCount
    ) {
        public static Summary empty() {
            return new Summary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    public record DecisionOption(
            String id,
            String label,
            String description,
            double importanceScore,
            double magnitude,
            String relativeBand,
            ActionAffordance action,
            SourceLinks sources,
            List<String> domains,
            List<String> risks,
            List<String> opportunities,
            Map<String, Double> rewards,
            ChoiceContinuity continuity,
            ChoiceVisibility visibility
    ) {
        public DecisionOption {
            action = action == null ? new ActionAffordance(null, null, false) : action;
            sources = sources == null ? SourceLinks.empty() : sources;
            domains = domains == null ? List.of() : List.copyOf(domains);
            risks = risks == null ? List.of() : List.copyOf(risks);
            opportunities = opportunities == null ? List.of() : List.copyOf(opportunities);
            rewards = rewards == null ? Map.of() : Map.copyOf(rewards);
        }
    }

    public record ActionAffordance(
            String actionId,
            String targetId,
            boolean preparable
    ) {}

    public record SourceLinks(
            List<String> eventIds,
            List<String> pressurePacketIds,
            List<String> situationIds
    ) {
        public SourceLinks {
            eventIds = eventIds == null ? List.of() : List.copyOf(eventIds);
            pressurePacketIds = pressurePacketIds == null
                    ? List.of() : List.copyOf(pressurePacketIds);
            situationIds = situationIds == null ? List.of() : List.copyOf(situationIds);
        }

        public static SourceLinks empty() {
            return new SourceLinks(List.of(), List.of(), List.of());
        }
    }

    public record ChoiceContinuity(
            String source,
            double score,
            List<String> reasonTags,
            List<String> sourceTags
    ) {
        public ChoiceContinuity {
            reasonTags = reasonTags == null ? List.of() : List.copyOf(reasonTags);
            sourceTags = sourceTags == null ? List.of() : List.copyOf(sourceTags);
        }
    }

    public record ChoiceVisibility(
            String playerKnowledge,
            String revealLevel,
            String presentationMode,
            double score,
            List<String> reasonTags,
            List<String> evidenceLabels
    ) {
        public ChoiceVisibility {
            reasonTags = reasonTags == null ? List.of() : List.copyOf(reasonTags);
            evidenceLabels = evidenceLabels == null ? List.of() : List.copyOf(evidenceLabels);
        }
    }

    public record ConsequenceForecast(
            String id,
            String title,
            String description,
            String status,
            int weekDue,
            double importanceScore,
            double magnitude,
            String horizon,
            List<String> domains,
            List<String> sourceTags
    ) {
        public ConsequenceForecast {
            domains = domains == null ? List.of() : List.copyOf(domains);
            sourceTags = sourceTags == null ? List.of() : List.copyOf(sourceTags);
        }
    }

    public record DecisionNode(
            String id,
            String kind,
            String label,
            String summary,
            String actionId,
            int depth,
            double score,
            double magnitude,
            List<DecisionNode> children
    ) {
        public DecisionNode {
            children = children == null ? List.of() : List.copyOf(children);
        }
    }

    public record TerminalRisk(
            String terminalId,
            String label,
            double pressure,
            double probability,
            int horizonWeeks,
            List<String> drivers
    ) {
        public TerminalRisk {
            drivers = drivers == null ? List.of() : List.copyOf(drivers);
        }
    }
}
