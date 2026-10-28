package ai.elthoria.worldsim.reporting.consumer;

import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.reporting.WorldSimulationChronologyProjector;
import ai.elthoria.worldsim.reporting.WorldSimulationReportMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationReportingExternalConsumerTest {

    @Test
    void consumesReportingArtifactAsAnExternalLibrary() {
        var report = WorldSimulationReportMapper.toReport(WeekResult.builder()
                .week(3)
                .title("External report")
                .build());

        assertEquals(3, report.week());
        assertEquals("External report", report.title());
        assertEquals(100, WorldSimulationChronologyProjector.DEFAULT_EVENT_LIMIT);
    }

    @Test
    void packagedJarContainsReportingAndNoHostFrameworks() throws IOException {
        Path jarPath = Path.of(System.getProperty("reporting.jar.path"));
        assertTrue(Files.isRegularFile(jarPath), "expected packaged reporting jar at " + jarPath);

        try (JarFile jar = new JarFile(jarPath.toFile())) {
            assertTrue(jar.getEntry("ai/elthoria/worldsim/reporting/WorldSimulationReportMapper.class") != null);
            assertTrue(jar.getEntry("ai/elthoria/worldsim/reporting/WorldSimulationChronologyProjector.class") != null);
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("org/slf4j/")));
        }
    }
}
