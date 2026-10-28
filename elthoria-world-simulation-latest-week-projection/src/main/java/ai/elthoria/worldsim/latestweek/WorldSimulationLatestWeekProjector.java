package ai.elthoria.worldsim.latestweek;

import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.worldsim.model.WeekResult;

import java.util.List;

/**
 * Projects the latest persisted simulation week into the bounded player contract.
 */
public final class WorldSimulationLatestWeekProjector {

    private WorldSimulationLatestWeekProjector() {
    }

    public static WorldSimulationLatestWeek project(Long simulationId, WeekResult latest) {
        if (latest == null) {
            return new WorldSimulationLatestWeek(
                    null, simulationId, null, null, List.of(), List.of(), List.of());
        }
        return new WorldSimulationLatestWeek(
                null,
                simulationId,
                latest.getWeek(),
                latest.getTitle(),
                safe(latest.getMajorEvents()).stream()
                        .filter(event -> event != null)
                        .map(WorldSimulationLatestWeekProjector::toVisibleEvent)
                        .toList(),
                latest.getWorldChanges(),
                latest.getDeadlineChanges()
        );
    }

    private static WorldSimulationLatestWeek.VisibleEvent toVisibleEvent(
            WeekResult.VisibleEvent event
    ) {
        return new WorldSimulationLatestWeek.VisibleEvent(
                event.getIncidentId(),
                event.getType(),
                event.getSummary(),
                event.getHexCoordinate()
        );
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }
}
