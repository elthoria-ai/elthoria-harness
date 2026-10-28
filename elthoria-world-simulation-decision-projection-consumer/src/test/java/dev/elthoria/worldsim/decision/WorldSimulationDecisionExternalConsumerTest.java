package dev.elthoria.worldsim.decision;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationDecisionExternalConsumerTest {

    @Test
    void packagedArtifactExposesDecisionProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("decision-projection.jar.path"));
        assertTrue(jar.isFile(), "decision projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/decision/WorldSimulationDecisionWorkbenchProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
