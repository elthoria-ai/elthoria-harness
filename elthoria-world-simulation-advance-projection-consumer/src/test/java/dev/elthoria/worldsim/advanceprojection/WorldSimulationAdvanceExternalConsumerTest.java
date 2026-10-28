package dev.elthoria.worldsim.advanceprojection;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationAdvanceExternalConsumerTest {

    @Test
    void packagedJarExposesAdvanceProjectionWithoutHostFrameworks() throws Exception {
        Path jar = Path.of(System.getProperty("advance-projection.jar.path"));
        assertTrue(Files.exists(jar));
        try (JarFile archive = new JarFile(jar.toFile())) {
            assertTrue(archive.getEntry(
                    "ai/elthoria/worldsim/advanceprojection/WorldSimulationAdvanceProjector.class") != null);
            assertTrue(archive.getEntry(
                    "ai/elthoria/worldsim/dto/AdvanceWeekRequest.class") != null);
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
