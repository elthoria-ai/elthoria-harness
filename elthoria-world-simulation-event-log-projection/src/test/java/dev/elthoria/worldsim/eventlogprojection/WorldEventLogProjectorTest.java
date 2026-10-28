package dev.elthoria.worldsim.eventlogprojection;

import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.worldsim.eventlogprojection.WorldEventLogProjector;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldEventLogProjectorTest {

    @Test
    void projectsPersistenceRecordsIntoStableEntries() {
        WorldSimEventLogRecord record = new WorldSimEventLogRecord(
                42L, 7L, 3L, 12, "PARTY_MEMBER_DEATH", "SIM",
                0.9, "Kaelen fell", true, 11L, 19L, "thornkeep",
                "{\"eventId\":\"evt-1\"}", LocalDateTime.of(2026, 8, 10, 12, 0));

        WorldEventLogEntry entry = WorldEventLogProjector.projectEntry(record);

        assertEquals(42L, entry.id());
        assertEquals("PARTY_MEMBER_DEATH", entry.type());
        assertEquals("{\"eventId\":\"evt-1\"}", entry.details());
        assertEquals(1, WorldEventLogProjector.project(List.of(record)).size());
    }

    @Test
    void normalizesAbsentRecordsToAnEmptyList() {
        assertEquals(List.of(), WorldEventLogProjector.project(null));
        assertEquals(List.of(), WorldEventLogProjector.project(List.of()));
    }
}
