package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Map;

/**
 * Stable, provider-neutral player report for one simulated week.
 */
public record WorldSimulationWeekReport(
        int week,
        String title,
        List<VisibleEvent> majorEvents,
        List<VisibleEvent> newIncidents,
        List<String> worldChanges,
        List<String> relationshipChanges,
        List<Conversation> npcConversations,
        List<GameplayChoice> gameplayChoices,
        OracleSummary oracle
) {
    public WorldSimulationWeekReport {
        majorEvents = copy(majorEvents);
        newIncidents = copy(newIncidents);
        worldChanges = copy(worldChanges);
        relationshipChanges = copy(relationshipChanges);
        npcConversations = copy(npcConversations);
        gameplayChoices = copy(gameplayChoices);
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    public record VisibleEvent(
            String incidentId,
            String type,
            String mode,
            String summary,
            String hexCoordinate
    ) {
    }

    public record Conversation(
            String id,
            String speakerId,
            String speakerName,
            String listenerId,
            String listenerName,
            String tone,
            String topic,
            String line,
            String subtext,
            String sourceIncidentId,
            String sourcePressureId,
            double emotionalHeat,
            double urgency,
            double visibility,
            List<String> tags,
            int week
    ) {
        public Conversation {
            tags = copy(tags);
        }
    }

    public record GameplayChoice(
            String id,
            String actionId,
            String label,
            String description,
            double importanceScore,
            double magnitude,
            String relativeBand,
            String targetId,
            List<String> sourceEventIds,
            List<String> sourcePressurePacketIds,
            List<String> sourceSituationIds,
            List<String> domains,
            List<String> risks,
            List<String> opportunities,
            Map<String, Double> rewards,
            ChoiceContinuity continuity,
            ChoiceVisibility visibility
    ) {
        public GameplayChoice {
            sourceEventIds = copy(sourceEventIds);
            sourcePressurePacketIds = copy(sourcePressurePacketIds);
            sourceSituationIds = copy(sourceSituationIds);
            domains = copy(domains);
            risks = copy(risks);
            opportunities = copy(opportunities);
            rewards = rewards == null ? Map.of() : Map.copyOf(rewards);
        }
    }

    public record ChoiceContinuity(
            String source,
            double score,
            List<String> reasonTags,
            List<String> sourceTags
    ) {
        public ChoiceContinuity {
            reasonTags = copy(reasonTags);
            sourceTags = copy(sourceTags);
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
            reasonTags = copy(reasonTags);
            evidenceLabels = copy(evidenceLabels);
        }
    }

    public record OracleSummary(
            boolean enabled,
            int chaosFactor,
            int chaosDelta,
            int injectedTableCount,
            List<OracleEvent> events
    ) {
        public OracleSummary {
            events = copy(events);
        }
    }

    public record OracleEvent(
            String id,
            String tableName,
            String concept,
            String focus,
            String meaning,
            String entry,
            double magnitude,
            String scope,
            String targetName,
            List<String> conceptAgentNames
    ) {
        public OracleEvent {
            conceptAgentNames = copy(conceptAgentNames);
        }
    }
}
