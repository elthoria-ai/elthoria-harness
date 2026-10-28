package dev.elthoria.worldsim.latestweek;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationLatestWeekExternalConsumerTest {

    @Test
    void packagedArtifactExposesLatestWeekProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("latest-week-projection.jar.path"));
        assertTrue(jar.isFile(), "latest-week projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/latestweek/WorldSimulationLatestWeekProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
