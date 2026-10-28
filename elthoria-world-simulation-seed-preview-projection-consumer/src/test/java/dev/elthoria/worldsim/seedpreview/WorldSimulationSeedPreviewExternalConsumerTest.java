package dev.elthoria.worldsim.seedpreview;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationSeedPreviewExternalConsumerTest {

    @Test
    void packagedArtifactExposesSeedPreviewProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("seed-preview-projection.jar.path"));
        assertTrue(jar.isFile(), "seed-preview projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/seedpreview/WorldSimulationSeedPreviewProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
