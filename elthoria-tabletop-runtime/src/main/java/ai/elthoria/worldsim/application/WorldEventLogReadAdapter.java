package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.worldsim.WorldSimEventLogService;
import ai.elthoria.worldsim.eventlogprojection.WorldEventLogProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps the persistence-backed event log into the
 * provider-neutral read contract.
 */
@Service
@RequiredArgsConstructor
public class WorldEventLogReadAdapter implements WorldEventLogReadPort {

    private final WorldSimEventLogService eventLogService;

    @Override
    public List<WorldEventLogEntry> recent(Long simulationId, int limit) {
        return WorldEventLogProjector.project(eventLogService.recent(simulationId, limit));
    }

    @Override
    public List<WorldEventLogEntry> since(Long simulationId, Long sinceId, int limit) {
        return WorldEventLogProjector.project(eventLogService.since(simulationId, sinceId, limit));
    }

    @Override
    public long count(Long simulationId) {
        return eventLogService.count(simulationId);
    }
}
