package ai.elthoria.worldsim.reporting;

import ai.elthoria.contracts.simulation.WorldSimulationChronology;
import ai.elthoria.contracts.simulation.WorldSimulationWeekReport;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.List;

/**
 * Pure chronology projection for player-facing history and a bounded recent event window.
 */
public final class WorldSimulationChronologyProjector {

    public static final int DEFAULT_EVENT_LIMIT = 100;
    public static final int MAX_EVENT_LIMIT = 500;

    private WorldSimulationChronologyProjector() {
    }

    public static WorldSimulationChronology project(
            Long simulationId,
            List<WeekResult> weekResults,
            WorldSimState state,
            int eventLimit
    ) {
        List<WorldSimulationWeekReport> weeks = safeWeeks(weekResults).stream()
                .filter(result -> result != null)
                .sorted(Comparator.comparingInt(WeekResult::getWeek))
                .map(WorldSimulationReportMapper::toReport)
                .toList();

        List<SimEvent> ledger = state == null || state.getEventLedger() == null
                ? List.of() : state.getEventLedger();
        int effectiveLimit = eventLimit <= 0
                ? DEFAULT_EVENT_LIMIT : Math.min(eventLimit, MAX_EVENT_LIMIT);
        int fromIndex = Math.max(0, ledger.size() - effectiveLimit);
        List<WorldSimulationChronology.Event> events = ledger.subList(fromIndex, ledger.size())
                .stream()
                .filter(event -> event != null)
                .map(WorldSimulationChronologyProjector::toEvent)
                .toList();

        int currentWeek = state != null
                ? state.getWeek()
                : weeks.isEmpty() ? 0 : weeks.get(weeks.size() - 1).week();
        return new WorldSimulationChronology(
                null,
                simulationId,
                currentWeek,
                weeks,
                ledger.size(),
                events
        );
    }

    private static WorldSimulationChronology.Event toEvent(SimEvent event) {
        return new WorldSimulationChronology.Event(
                event.getId(),
                event.getType() == null ? null : event.getType().name(),
                event.getActorId(),
                event.getTargetId(),
                event.getSourceId(),
                event.getSeverity(),
                event.getVisibility(),
                event.getTags(),
                event.getPayload(),
                event.getWeek()
        );
    }

    private static List<WeekResult> safeWeeks(List<WeekResult> weeks) {
        return weeks == null ? List.of() : weeks;
    }
}
