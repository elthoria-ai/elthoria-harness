package dev.elthoria.worldsim.map;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationMapProjectionExternalConsumerTest {

    @Test
    void packagedArtifactExposesMapProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("map-projection.jar.path"));
        assertTrue(jar.isFile(), "map projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/map/WorldSimulationMapProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/map/WorldSimulationTacticalProjection.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/map/WorldSimulationTacticalMapStateProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
        }
    }
}
