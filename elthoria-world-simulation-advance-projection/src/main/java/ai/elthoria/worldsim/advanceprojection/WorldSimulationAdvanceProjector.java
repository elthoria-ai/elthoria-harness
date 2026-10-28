package ai.elthoria.worldsim.advanceprojection;

import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.contracts.simulation.WorldSimulationWeekReport;
import ai.elthoria.worldsim.dto.AdvanceWeekRequest;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.reporting.WorldSimulationReportMapper;

import java.util.List;

public final class WorldSimulationAdvanceProjector {

    private WorldSimulationAdvanceProjector() {
    }

    public static AdvanceWeekRequest request(WorldSimulationAdvanceCommand command) {
        WorldSimulationAdvanceCommand value = command == null
                ? WorldSimulationAdvanceCommand.singleWeek(null) : command;
        return AdvanceWeekRequest.builder()
                .partyAction(toPartyAction(value.partyAction()))
                .weeks(value.weeks())
                .source(value.source())
                .build();
    }

    public static WorldSimulationAdvanceResult result(
            Long simulationId,
            int fromWeek,
            List<WeekResult> legacyResults
    ) {
        List<WorldSimulationWeekReport> reports = safe(legacyResults).stream()
                .map(WorldSimulationReportMapper::toReport)
                .toList();
        return new WorldSimulationAdvanceResult(
                null,
                simulationId,
                fromWeek,
                fromWeek + reports.size(),
                reports);
    }

    private static PartyAction toPartyAction(WorldSimulationAdvanceCommand.PartyActionInput input) {
        return PartyAction.builder()
                .actionId(PartyAction.ActionId.valueOf(input.actionId()))
                .targetId(input.targetId())
                .intensity(input.intensity())
                .note(input.note())
                .choiceId(input.choiceId())
                .choiceLabel(input.choiceLabel())
                .branchKey(input.branchKey())
                .sourceEventIds(input.sourceEventIds())
                .sourcePressurePacketIds(input.sourcePressurePacketIds())
                .sourceSituationIds(input.sourceSituationIds())
                .tags(input.tags())
                .build();
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }
}
