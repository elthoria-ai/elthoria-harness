package ai.elthoria.worldsim.persistence.jpa;

import ai.elthoria.repositories.WorldSimArtifactRepository;
import ai.elthoria.repositories.WorldSimEventLogRepository;
import ai.elthoria.repositories.WorldSimWeekResultRepository;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.entity.WorldSimArtifact;
import ai.elthoria.worldsim.entity.WorldSimEventLogEntry;
import ai.elthoria.worldsim.entity.WorldSimWeekResult;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.persistence.WorldSimArtifactRecord;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultRecord;
import ai.elthoria.worldsim.persistence.WorldSimulationRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JpaWorldSimPersistenceStoresTest {

    @Test
    void simulationStoreMapsEveryNeutralFieldAcrossTheJpaBoundary() {
        WorldSimulationRepository repository = mock(WorldSimulationRepository.class);
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 15, 9, 0);
        LocalDateTime updatedAt = createdAt.plusHours(1);
        when(repository.save(any(WorldSimulation.class))).thenAnswer(invocation -> {
            WorldSimulation entity = invocation.getArgument(0);
            entity.setId(71L);
            entity.setCreatedAt(createdAt);
            entity.setUpdatedAt(updatedAt);
            return entity;
        });
        WorldSimulationRecord pending = new WorldSimulationRecord(
                null, 3L, "Elthoria", "seed-1", "v2", 12, "Autumn", "PAUSED",
                99L, true, "{state}", "{settings}", null, null);

        WorldSimulationRecord stored = new JpaWorldSimulationStore(repository).save(pending);

        ArgumentCaptor<WorldSimulation> captor = ArgumentCaptor.forClass(WorldSimulation.class);
        verify(repository).save(captor.capture());
        WorldSimulation entity = captor.getValue();
        assertEquals(SimStatus.PAUSED, entity.getStatus());
        assertEquals("{state}", entity.getStateJson());
        assertEquals("{settings}", entity.getSettingsJson());
        assertEquals(71L, stored.id());
        assertEquals(99L, stored.mapEntityId());
        assertEquals("PAUSED", stored.status());
        assertEquals(createdAt, stored.createdAt());
        assertEquals(updatedAt, stored.updatedAt());
    }

    @Test
    void weekResultStoreMapsOrderedRepositoryResultsToNeutralRecords() {
        WorldSimWeekResultRepository repository = mock(WorldSimWeekResultRepository.class);
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 15, 10, 0);
        when(repository.findBySimulationIdOrderByWeekAsc(7L)).thenReturn(List.of(
                WorldSimWeekResult.builder()
                        .id(4L)
                        .simulationId(7L)
                        .week(12)
                        .resultJson("{week}")
                        .createdAt(createdAt)
                        .build()));

        List<WorldSimWeekResultRecord> records =
                new JpaWorldSimWeekResultStore(repository).findBySimulationIdOrderByWeekAsc(7L);

        assertEquals(1, records.size());
        assertEquals(new WorldSimWeekResultRecord(4L, 7L, 12, "{week}", createdAt), records.get(0));
    }

    @Test
    void artifactStorePreservesPayloadsWithoutLeakingMutableByteArrays() {
        WorldSimArtifactRepository repository = mock(WorldSimArtifactRepository.class);
        when(repository.save(any(WorldSimArtifact.class))).thenAnswer(invocation -> {
            WorldSimArtifact entity = invocation.getArgument(0);
            entity.setId(8L);
            return entity;
        });
        byte[] payload = new byte[]{1, 2, 3};
        WorldSimArtifactRecord pending = WorldSimArtifactRecord.pending(
                3L, 7L, 12, "STATE", "state:12", "Week 12", "application/json",
                "{artifact}", payload);

        WorldSimArtifactRecord stored = new JpaWorldSimArtifactStore(repository).save(pending);

        ArgumentCaptor<WorldSimArtifact> captor = ArgumentCaptor.forClass(WorldSimArtifact.class);
        verify(repository).save(captor.capture());
        assertArrayEquals(new byte[]{1, 2, 3}, captor.getValue().getPayloadBytes());
        assertEquals(8L, stored.id());
        assertNotSame(captor.getValue().getPayloadBytes(), stored.payloadBytes());
        byte[] exposed = stored.payloadBytes();
        exposed[0] = 99;
        assertArrayEquals(new byte[]{1, 2, 3}, stored.payloadBytes());
    }

    @Test
    void eventLogStorePreservesOrderingContractAndMapsAllEventFields() {
        WorldSimEventLogRepository repository = mock(WorldSimEventLogRepository.class);
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 15, 11, 0);
        when(repository.findBySimulationIdOrderByIdDesc(any(), any())).thenReturn(List.of(
                WorldSimEventLogEntry.builder()
                        .id(42L)
                        .simulationId(7L)
                        .gameId(3L)
                        .week(12)
                        .type("PARTY_MEMBER_DEATH")
                        .source("COMBAT")
                        .severity(0.9)
                        .summary("Kaelen fell")
                        .applied(true)
                        .npcId(11L)
                        .characterId(19L)
                        .locationRef("thornkeep")
                        .detailsJson("{details}")
                        .createdAt(createdAt)
                        .build()));

        List<WorldSimEventLogRecord> records =
                new JpaWorldSimEventLogStore(repository).recent(7L, 10);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findBySimulationIdOrderByIdDesc(
                org.mockito.ArgumentMatchers.eq(7L), pageable.capture());
        assertEquals(10, pageable.getValue().getPageSize());
        WorldSimEventLogRecord record = records.get(0);
        assertEquals(42L, record.id());
        assertEquals("PARTY_MEMBER_DEATH", record.type());
        assertEquals(0.9, record.severity());
        assertEquals(19L, record.characterId());
        assertEquals("{details}", record.detailsJson());
        assertEquals(createdAt, record.createdAt());
    }
}
