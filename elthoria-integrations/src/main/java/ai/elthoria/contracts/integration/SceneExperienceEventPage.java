package ai.elthoria.contracts.integration;

import java.util.List;

/**
 * Cursor page for incremental scene-event polling.
 *
 * <p>Cursors are offsets into the deterministic simulation projection, not
 * database IDs. Re-requesting a cursor is therefore safe and replayable.</p>
 */
public record SceneExperienceEventPage(
        String schemaVersion,
        List<SceneExperienceEvent> events,
        int cursor,
        Integer nextCursor,
        boolean hasMore
) {
    public static final String SCHEMA_VERSION = "1.0";
    public static final int DEFAULT_LIMIT = 50;
    public static final int MAX_LIMIT = 200;

    public SceneExperienceEventPage {
        events = events == null ? List.of() : List.copyOf(events);
    }

    public static SceneExperienceEventPage from(
            List<SceneExperienceEvent> allEvents,
            int requestedCursor,
            int requestedLimit
    ) {
        List<SceneExperienceEvent> events = allEvents == null ? List.of() : allEvents;
        int cursor = Math.max(0, requestedCursor);
        int limit = requestedLimit <= 0
                ? DEFAULT_LIMIT
                : Math.min(requestedLimit, MAX_LIMIT);
        int start = Math.min(cursor, events.size());
        int end = Math.min(events.size(), start + limit);
        Integer next = end < events.size() ? end : null;

        return new SceneExperienceEventPage(
                SCHEMA_VERSION,
                events.subList(start, end),
                start,
                next,
                next != null
        );
    }
}
