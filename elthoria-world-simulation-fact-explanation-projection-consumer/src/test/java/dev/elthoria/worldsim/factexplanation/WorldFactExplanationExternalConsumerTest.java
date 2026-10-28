package dev.elthoria.worldsim.factexplanation;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldFactExplanationExternalConsumerTest {

    @Test
    void packagedArtifactExposesFactExplanationProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("fact-explanation-projection.jar.path"));
        assertTrue(jar.isFile(), "fact explanation projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/factexplanation/WorldFactExplanationInput.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/factexplanation/WorldFactExplanationProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
