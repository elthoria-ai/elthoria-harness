package dev.elthoria.worldsim.travel;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldTravelExternalConsumerTest {

    @Test
    void packagedArtifactExposesTravelProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("travel-projection.jar.path"));
        assertTrue(jar.isFile(), "travel projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/travel/WorldTravelProjectionInput.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/travel/WorldTravelProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
