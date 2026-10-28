package ai.elthoria.worldsim.eventlogprojection;

import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;

import java.util.List;

public final class WorldEventLogProjector {

    private WorldEventLogProjector() {
    }

    public static List<WorldEventLogEntry> project(List<WorldSimEventLogRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        return records.stream()
                .filter(record -> record != null)
                .map(WorldEventLogProjector::projectEntry)
                .toList();
    }

    public static WorldEventLogEntry projectEntry(WorldSimEventLogRecord record) {
        if (record == null) {
            return null;
        }
        return new WorldEventLogEntry(
                record.id(),
                record.simulationId(),
                record.gameId(),
                record.week(),
                record.type(),
                record.source(),
                record.severity(),
                record.summary(),
                record.applied(),
                record.npcId(),
                record.characterId(),
                record.locationRef(),
                record.detailsJson(),
                record.createdAt());
    }
}
