package dev.elthoria.worldsim.loreworkspace;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationLoreWorkspaceExternalConsumerTest {

    @Test
    void packagedArtifactExposesLoreWorkspaceProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("lore-workspace-projection.jar.path"));
        assertTrue(jar.isFile(), "lore workspace projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/loreworkspace/WorldSimulationLoreWorkspaceInput.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/loreworkspace/WorldSimulationLoreWorkspaceProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
