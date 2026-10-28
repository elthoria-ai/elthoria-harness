package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Objects;

/**
 * Versioned, bounded presentation projection for a simulation's latest persisted week.
 */
public record WorldSimulationLatestWeek(
        String schemaVersion,
        Long simulationId,
        Integer week,
        String title,
        List<VisibleEvent> majorEvents,
        List<String> worldChanges,
        List<String> deadlineChanges
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-latest-week.v1";
    public static final int MAX_MAJOR_EVENTS = 3;
    public static final int MAX_WORLD_CHANGES = 3;
    public static final int MAX_DEADLINE_CHANGES = 2;

    public WorldSimulationLatestWeek {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        majorEvents = bounded(majorEvents, MAX_MAJOR_EVENTS);
        worldChanges = bounded(worldChanges, MAX_WORLD_CHANGES);
        deadlineChanges = bounded(deadlineChanges, MAX_DEADLINE_CHANGES);
    }

    private static <T> List<T> bounded(List<T> values, int limit) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .limit(limit)
                .toList();
    }

    public record VisibleEvent(
            String incidentId,
            String type,
            String summary,
            String hexCoordinate
    ) {
    }
}
