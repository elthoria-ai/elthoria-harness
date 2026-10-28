package dev.elthoria.worldsim.social;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationSocialDirectoryExternalConsumerTest {

    @Test
    void packagedArtifactExposesSocialDirectoryProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("social-directory-projection.jar.path"));
        assertTrue(jar.isFile(), "social directory projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/social/WorldSimulationSocialDirectoryProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
