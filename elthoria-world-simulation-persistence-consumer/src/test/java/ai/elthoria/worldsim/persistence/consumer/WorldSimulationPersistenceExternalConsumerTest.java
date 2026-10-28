package ai.elthoria.worldsim.persistence.consumer;

import ai.elthoria.worldsim.persistence.WorldSimArtifactRecord;
import ai.elthoria.worldsim.persistence.WorldSimArtifactStore;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import ai.elthoria.worldsim.persistence.WorldSimEventLogStore;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultRecord;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultStore;
import ai.elthoria.worldsim.persistence.WorldSimulationRecord;
import ai.elthoria.worldsim.persistence.WorldSimulationStore;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationPersistenceExternalConsumerTest {

    private static final List<String> API_TYPES = List.of(
            WorldSimulationRecord.class.getName(),
            WorldSimWeekResultRecord.class.getName(),
            WorldSimArtifactRecord.class.getName(),
            WorldSimEventLogRecord.class.getName(),
            WorldSimulationStore.class.getName(),
            WorldSimWeekResultStore.class.getName(),
            WorldSimArtifactStore.class.getName(),
            WorldSimEventLogStore.class.getName());

    private static final Set<String> REQUIRED_ENTRIES = API_TYPES.stream()
            .map(WorldSimulationPersistenceExternalConsumerTest::classEntry)
            .collect(Collectors.toUnmodifiableSet());

    private static final List<String> FORBIDDEN_ENTRY_PREFIXES = List.of(
            "ai/elthoria/models/",
            "ai/elthoria/repositories/",
            "ai/elthoria/services/",
            "ai/elthoria/controllers/",
            "ai/elthoria/application/",
            "ai/elthoria/worldsim/entity/",
            "ai/elthoria/worldsim/model/",
            "ai/elthoria/worldsim/engine/",
            "org/springframework/",
            "org/hibernate/",
            "javax/persistence/",
            "jakarta/persistence/",
            "com/fasterxml/jackson/",
            "lombok/",
            "org/projectlombok/",
            "org/slf4j/",
            "BOOT-INF/");

    @Test
    void externalConsumerCanUseRecordsAndAllPersistencePorts() {
        WorldSimulationRecord simulation = WorldSimulationRecord.pending(7L, "Ashfall", "seed-7");
        WorldSimWeekResultRecord week = WorldSimWeekResultRecord.pending(11L, 3, "{\"week\":3}");
        byte[] sourceBytes = {1, 2, 3};
        WorldSimArtifactRecord artifact = WorldSimArtifactRecord.pending(
                7L,
                11L,
                3,
                "UNIFIED_GRAPH",
                "sim.11.graph.w3",
                "Week 3 graph",
                "application/octet-stream",
                null,
                sourceBytes);
        WorldSimEventLogRecord event = WorldSimEventLogRecord.pending(
                11L,
                7L,
                3,
                "WEEK_ADVANCED",
                "SIM",
                0.5,
                "Week advanced",
                true,
                "{\"title\":\"Week 3\"}");

        sourceBytes[0] = 99;
        byte[] returnedBytes = artifact.payloadBytes();
        returnedBytes[1] = 88;

        assertEquals("RUNNING", simulation.status());
        assertEquals(3, week.week());
        assertEquals("UNIFIED_GRAPH", artifact.kind());
        assertEquals("WEEK_ADVANCED", event.type());
        assertArrayEquals(new byte[]{1, 2, 3}, artifact.payloadBytes());

        MemorySimulationStore simulationStore = new MemorySimulationStore();
        MemoryWeekResultStore weekStore = new MemoryWeekResultStore();
        MemoryArtifactStore artifactStore = new MemoryArtifactStore();
        MemoryEventLogStore eventStore = new MemoryEventLogStore();

        WorldSimulationRecord savedSimulation = simulationStore.save(simulation);
        WorldSimWeekResultRecord savedWeek = weekStore.save(week);
        WorldSimArtifactRecord savedArtifact = artifactStore.save(artifact);
        WorldSimEventLogRecord savedEvent = eventStore.append(event);

        assertEquals(savedSimulation, simulationStore.findById(savedSimulation.id()).orElseThrow());
        assertEquals(List.of(savedWeek), weekStore.list(11L));
        assertEquals(Optional.of(savedWeek), weekStore.latest(11L));
        assertEquals(Optional.of(savedWeek), weekStore.byWeek(11L, 3));
        assertEquals(List.of(savedArtifact), artifactStore.filterByKindAndWeek(11L, "UNIFIED_GRAPH", 3));
        assertEquals(Optional.of(savedArtifact), artifactStore.findByKey(11L, "sim.11.graph.w3"));
        assertEquals(Optional.of(savedArtifact), artifactStore.findById(11L, savedArtifact.id()));
        assertEquals(List.of(savedEvent), eventStore.recent(11L, 10));
        assertEquals(List.of(savedEvent), eventStore.since(11L, null, 10));
        assertEquals(1L, eventStore.count(11L));
        assertEquals(List.of(savedEvent.id()), eventStore.oldestIds(11L, 10));
    }

    @Test
    void packagedApiJarContainsOnlyTheNeutralSurface() throws IOException, ClassNotFoundException {
        String configuredPath = System.getProperty("world.simulation.persistence.api.jar.path");
        assertNotNull(configuredPath, "Maven must pass the packaged API JAR path");

        Path jarPath = Path.of(configuredPath);
        assertTrue(Files.isRegularFile(jarPath), "Expected packaged API JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            assertTrue(entries.containsAll(REQUIRED_ENTRIES), "Missing public API entries in " + jarPath);
            List<String> forbidden = entries.stream()
                    .filter(entry -> FORBIDDEN_ENTRY_PREFIXES.stream().anyMatch(entry::startsWith))
                    .sorted()
                    .toList();
            assertTrue(forbidden.isEmpty(), "Packaged API JAR contains host/framework entries: " + forbidden);

            URL jarUrl = jarPath.toUri().toURL();
            try (URLClassLoader loader = new URLClassLoader(
                    new URL[]{jarUrl},
                    ClassLoader.getPlatformClassLoader())) {
                for (String typeName : API_TYPES) {
                    Class<?> loaded = Class.forName(typeName, true, loader);
                    assertEquals(typeName, loaded.getName());
                    assertEquals(loader, loaded.getClassLoader());
                }
            }
        }
    }

    private static String classEntry(String typeName) {
        return typeName.replace('.', '/') + ".class";
    }

    private static final class MemorySimulationStore implements WorldSimulationStore {
        private final Map<Long, WorldSimulationRecord> rows = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public WorldSimulationRecord save(WorldSimulationRecord record) {
            Long id = record.id() == null ? nextId++ : record.id();
            LocalDateTime now = LocalDateTime.now();
            WorldSimulationRecord saved = new WorldSimulationRecord(
                    id,
                    record.gameId(),
                    record.name(),
                    record.seed(),
                    record.simConfigVersion(),
                    record.currentWeek(),
                    record.season(),
                    record.status(),
                    record.mapEntityId(),
                    record.primary(),
                    record.stateJson(),
                    record.settingsJson(),
                    record.createdAt() == null ? now : record.createdAt(),
                    now);
            rows.put(id, saved);
            return saved;
        }

        @Override
        public Optional<WorldSimulationRecord> findById(Long id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public List<WorldSimulationRecord> findAll() {
            return List.copyOf(rows.values());
        }

        @Override
        public List<WorldSimulationRecord> findByGameId(Long gameId) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(gameId, row.gameId()))
                    .toList();
        }

        @Override
        public List<WorldSimulationRecord> findByGameIdAndStatus(Long gameId, String status) {
            return findByGameId(gameId).stream()
                    .filter(row -> java.util.Objects.equals(status, row.status()))
                    .toList();
        }

        @Override
        public List<WorldSimulationRecord> findByGameIdAndPrimary(Long gameId, boolean primary) {
            return findByGameId(gameId).stream()
                    .filter(row -> row.primary() == primary)
                    .toList();
        }

        @Override
        public void deleteById(Long id) {
            rows.remove(id);
        }
    }

    private static final class MemoryWeekResultStore implements WorldSimWeekResultStore {
        private final Map<Long, WorldSimWeekResultRecord> rows = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public WorldSimWeekResultRecord save(WorldSimWeekResultRecord record) {
            Long id = record.id() == null ? nextId++ : record.id();
            WorldSimWeekResultRecord saved = new WorldSimWeekResultRecord(
                    id,
                    record.simulationId(),
                    record.week(),
                    record.resultJson(),
                    record.createdAt() == null ? LocalDateTime.now() : record.createdAt());
            rows.put(id, saved);
            return saved;
        }

        @Override
        public List<WorldSimWeekResultRecord> findBySimulationIdOrderByWeekAsc(Long simulationId) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .sorted(Comparator.comparingInt(WorldSimWeekResultRecord::week))
                    .toList();
        }

        @Override
        public Optional<WorldSimWeekResultRecord> findBySimulationIdAndWeek(Long simulationId, int week) {
            return findBySimulationIdOrderByWeekAsc(simulationId).stream()
                    .filter(row -> row.week() == week)
                    .findFirst();
        }

        @Override
        public Optional<WorldSimWeekResultRecord> findFirstBySimulationIdOrderByWeekDesc(Long simulationId) {
            return findBySimulationIdOrderByWeekAsc(simulationId).stream().reduce((first, second) -> second);
        }

        @Override
        public void deleteBySimulationId(Long simulationId) {
            rows.values().removeIf(row -> java.util.Objects.equals(simulationId, row.simulationId()));
        }
    }

    private static final class MemoryArtifactStore implements WorldSimArtifactStore {
        private final Map<Long, WorldSimArtifactRecord> rows = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public WorldSimArtifactRecord save(WorldSimArtifactRecord record) {
            Long id = record.id() == null ? nextId++ : record.id();
            WorldSimArtifactRecord saved = new WorldSimArtifactRecord(
                    id,
                    record.gameId(),
                    record.simulationId(),
                    record.week(),
                    record.kind(),
                    record.artifactKey(),
                    record.name(),
                    record.contentType(),
                    record.payloadJson(),
                    record.payloadBytes(),
                    record.createdAt() == null ? LocalDateTime.now() : record.createdAt(),
                    LocalDateTime.now());
            rows.put(id, saved);
            return saved;
        }

        @Override
        public List<WorldSimArtifactRecord> findBySimulationIdOrderByWeekAscCreatedAtAsc(Long simulationId) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .toList();
        }

        @Override
        public List<WorldSimArtifactRecord> findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(
                Long simulationId,
                String kind) {
            return findBySimulationIdOrderByWeekAscCreatedAtAsc(simulationId).stream()
                    .filter(row -> java.util.Objects.equals(kind, row.kind()))
                    .toList();
        }

        @Override
        public List<WorldSimArtifactRecord> findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(
                Long simulationId,
                String kind,
                Integer week) {
            return findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(simulationId, kind).stream()
                    .filter(row -> java.util.Objects.equals(week, row.week()))
                    .toList();
        }

        @Override
        public Optional<WorldSimArtifactRecord> findBySimulationIdAndArtifactKey(
                Long simulationId,
                String artifactKey) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .filter(row -> java.util.Objects.equals(artifactKey, row.artifactKey()))
                    .findFirst();
        }

        @Override
        public Optional<WorldSimArtifactRecord> findBySimulationIdAndId(Long simulationId, Long id) {
            return Optional.ofNullable(rows.get(id))
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()));
        }

        @Override
        public void deleteBySimulationId(Long simulationId) {
            rows.values().removeIf(row -> java.util.Objects.equals(simulationId, row.simulationId()));
        }
    }

    private static final class MemoryEventLogStore implements WorldSimEventLogStore {
        private final Map<Long, WorldSimEventLogRecord> rows = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public WorldSimEventLogRecord append(WorldSimEventLogRecord record) {
            Long id = record.id() == null ? nextId++ : record.id();
            WorldSimEventLogRecord saved = new WorldSimEventLogRecord(
                    id,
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
                    record.createdAt() == null ? LocalDateTime.now() : record.createdAt());
            rows.put(id, saved);
            return saved;
        }

        @Override
        public List<WorldSimEventLogRecord> recent(Long simulationId, int limit) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .sorted(Comparator.comparing(WorldSimEventLogRecord::id).reversed())
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<WorldSimEventLogRecord> since(Long simulationId, Long sinceId, int limit) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .filter(row -> sinceId == null || row.id() > sinceId)
                    .sorted(Comparator.comparing(WorldSimEventLogRecord::id))
                    .limit(limit)
                    .toList();
        }

        @Override
        public long count(Long simulationId) {
            return rows.values().stream()
                    .filter(row -> java.util.Objects.equals(simulationId, row.simulationId()))
                    .count();
        }

        @Override
        public List<Long> oldestIds(Long simulationId, int limit) {
            return since(simulationId, null, limit).stream()
                    .map(WorldSimEventLogRecord::id)
                    .toList();
        }

        @Override
        public void deleteIds(List<Long> ids) {
            ids.forEach(rows::remove);
        }

        @Override
        public void deleteBySimulationId(Long simulationId) {
            rows.values().removeIf(row -> java.util.Objects.equals(simulationId, row.simulationId()));
        }
    }
}
