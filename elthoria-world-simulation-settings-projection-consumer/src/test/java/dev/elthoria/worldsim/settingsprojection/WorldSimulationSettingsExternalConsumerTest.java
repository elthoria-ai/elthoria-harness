package dev.elthoria.worldsim.settingsprojection;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationSettingsExternalConsumerTest {

    @Test
    void packagedArtifactExposesSettingsProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("settings-projection.jar.path"));
        assertTrue(jar.isFile(), "settings projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/settingsprojection/WorldSimulationSettingsProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/settingsprojection/WorldSimulationSettingsCommandPolicy.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
