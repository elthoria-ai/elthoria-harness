package dev.elthoria.worldsim.reference;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationReferenceExternalConsumerTest {

    @Test
    void packagedArtifactExposesReferenceProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("reference-projection.jar.path"));
        assertTrue(jar.isFile(), "reference projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/reference/WorldSimulationReferenceProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/reference/WorldSimulationReferenceInput.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
