package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, provider-neutral history projection for a living world.
 *
 * <p>The chronology intentionally exposes player-facing week reports and a bounded
 * recent-event window rather than the mutable simulation aggregate.</p>
 */
public record WorldSimulationChronology(
        String schemaVersion,
        Long simulationId,
        int currentWeek,
        List<WorldSimulationWeekReport> weeks,
        int totalEventCount,
        List<Event> recentEvents
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-chronology.v1";

    public WorldSimulationChronology {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        weeks = weeks == null ? List.of() : List.copyOf(weeks);
        recentEvents = recentEvents == null ? List.of() : List.copyOf(recentEvents);
        totalEventCount = Math.max(totalEventCount, recentEvents.size());
    }

    public record Event(
            String id,
            String type,
            String actorId,
            String targetId,
            String sourceId,
            double severity,
            double visibility,
            List<String> tags,
            Map<String, Object> payload,
            int week
    ) {
        public Event {
            tags = tags == null ? List.of() : List.copyOf(tags);
            payload = payload == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
        }
    }
}
