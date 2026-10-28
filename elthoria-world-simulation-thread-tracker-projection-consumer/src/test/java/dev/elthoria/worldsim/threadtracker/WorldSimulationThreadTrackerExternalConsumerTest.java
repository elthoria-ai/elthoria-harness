package dev.elthoria.worldsim.threadtracker;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationThreadTrackerExternalConsumerTest {

    @Test
    void packagedArtifactExposesThreadTrackerProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("thread-tracker-projection.jar.path"));
        assertTrue(jar.isFile(), "thread-tracker projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/threadtracker/WorldSimulationThreadTrackerProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/threadtracker/WorldSimulationThreadTrackerInput.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
