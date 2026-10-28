package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldEventLogEntry;

import java.util.List;

/**
 * Read-only application boundary for the world's durable event log.
 *
 * <p>Writers remain owned by the simulation workflow. Consumers use this port
 * so a different journal, replay store, or integration-backed timeline can be
 * introduced without exposing persistence entities.</p>
 */
public interface WorldEventLogReadPort {

    String SOURCE_SCHEDULER = "SCHEDULER";
    String TYPE_AUTO_ADVANCE_FAILED = "AUTO_ADVANCE_FAILED";

    List<WorldEventLogEntry> recent(Long simulationId, int limit);

    List<WorldEventLogEntry> since(Long simulationId, Long sinceId, int limit);

    long count(Long simulationId);
}
