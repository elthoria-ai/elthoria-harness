package dev.elthoria.worldsim.loreprojection;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldLoreExternalConsumerTest {

    @Test
    void packagedArtifactExposesLoreProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("lore-projection.jar.path"));
        assertTrue(jar.isFile(), "lore projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/loreprojection/WorldLoreProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
