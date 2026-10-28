package ai.elthoria.worldsim.reporting;

import ai.elthoria.contracts.simulation.WorldSimulationWeekReport;
import ai.elthoria.worldsim.model.ConversationBeat;
import ai.elthoria.worldsim.model.WeekResult;

import java.util.List;

/**
 * Maps the mutable engine result into the stable player-facing report contract.
 *
 * <p>This is deliberately a pure compatibility boundary: hosts can persist or transport
 * either side without importing the other's framework, repository, or controller code.</p>
 */
public final class WorldSimulationReportMapper {

    private WorldSimulationReportMapper() {
    }

    public static WorldSimulationWeekReport toReport(WeekResult result) {
        if (result == null) {
            return null;
        }
        return new WorldSimulationWeekReport(
                result.getWeek(),
                result.getTitle(),
                safe(result.getMajorEvents()).stream()
                        .filter(event -> event != null)
                        .map(WorldSimulationReportMapper::toVisibleEvent)
                        .toList(),
                safe(result.getNewIncidents()).stream()
                        .filter(event -> event != null)
                        .map(WorldSimulationReportMapper::toVisibleEvent)
                        .toList(),
                result.getWorldChanges(),
                result.getRelationshipChanges(),
                safe(result.getNpcConversations()).stream()
                        .filter(conversation -> conversation != null)
                        .map(WorldSimulationReportMapper::toConversation)
                        .toList(),
                safe(result.getGameplayChoices()).stream()
                        .filter(choice -> choice != null)
                        .map(WorldSimulationReportMapper::toChoice)
                        .toList(),
                toOracle(result.getOracle())
        );
    }

    private static WorldSimulationWeekReport.VisibleEvent toVisibleEvent(WeekResult.VisibleEvent event) {
        return new WorldSimulationWeekReport.VisibleEvent(
                event.getIncidentId(),
                event.getType(),
                event.getMode(),
                event.getSummary(),
                event.getHexCoordinate()
        );
    }

    private static WorldSimulationWeekReport.Conversation toConversation(ConversationBeat conversation) {
        return new WorldSimulationWeekReport.Conversation(
                conversation.getId(),
                conversation.getSpeakerId(),
                conversation.getSpeakerName(),
                conversation.getListenerId(),
                conversation.getListenerName(),
                conversation.getTone(),
                conversation.getTopic(),
                conversation.getLine(),
                conversation.getSubtext(),
                conversation.getSourceIncidentId(),
                conversation.getSourcePressureId(),
                conversation.getEmotionalHeat(),
                conversation.getUrgency(),
                conversation.getVisibility(),
                conversation.getTags(),
                conversation.getWeek()
        );
    }

    private static WorldSimulationWeekReport.GameplayChoice toChoice(WeekResult.GameplayChoice choice) {
        return new WorldSimulationWeekReport.GameplayChoice(
                choice.getId(),
                choice.getActionId(),
                choice.getLabel(),
                choice.getDescription(),
                choice.getImportanceScore(),
                choice.getMagnitude(),
                choice.getRelativeBand(),
                choice.getTargetId(),
                choice.getSourceEventIds(),
                choice.getSourcePressurePacketIds(),
                choice.getSourceSituationIds(),
                choice.getDomains(),
                choice.getRisks(),
                choice.getOpportunities(),
                choice.getRewards(),
                toContinuity(choice.getContinuity()),
                toVisibility(choice.getVisibility())
        );
    }

    private static WorldSimulationWeekReport.ChoiceContinuity toContinuity(WeekResult.ChoiceContinuity continuity) {
        if (continuity == null) {
            return null;
        }
        return new WorldSimulationWeekReport.ChoiceContinuity(
                continuity.getSource(),
                continuity.getScore(),
                continuity.getReasonTags(),
                continuity.getSourceTags()
        );
    }

    private static WorldSimulationWeekReport.ChoiceVisibility toVisibility(WeekResult.ChoiceVisibility visibility) {
        if (visibility == null) {
            return null;
        }
        return new WorldSimulationWeekReport.ChoiceVisibility(
                visibility.getPlayerKnowledge(),
                visibility.getRevealLevel(),
                visibility.getPresentationMode(),
                visibility.getScore(),
                visibility.getReasonTags(),
                visibility.getEvidenceLabels()
        );
    }

    private static WorldSimulationWeekReport.OracleSummary toOracle(WeekResult.OracleSummary oracle) {
        if (oracle == null) {
            return null;
        }
        return new WorldSimulationWeekReport.OracleSummary(
                oracle.isEnabled(),
                oracle.getChaosFactor(),
                oracle.getChaosDelta(),
                oracle.getInjectedTableCount(),
                safe(oracle.getEvents()).stream()
                        .filter(event -> event != null)
                        .map(WorldSimulationReportMapper::toOracleEvent)
                        .toList()
        );
    }

    private static WorldSimulationWeekReport.OracleEvent toOracleEvent(WeekResult.OracleEventView event) {
        return new WorldSimulationWeekReport.OracleEvent(
                event.getId(),
                event.getTableName(),
                event.getConcept(),
                event.getFocus(),
                event.getMeaning(),
                event.getEntry(),
                event.getMagnitude(),
                event.getScope(),
                event.getTargetName(),
                event.getConceptAgentNames()
        );
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }
}
