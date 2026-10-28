package dev.elthoria.worldsim.rumor;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationRumorFeedExternalConsumerTest {

    @Test
    void packagedArtifactExposesRumorFeedProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("rumor-feed-projection.jar.path"));
        assertTrue(jar.isFile(), "rumor feed projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/rumor/WorldSimulationRumorFeedProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
