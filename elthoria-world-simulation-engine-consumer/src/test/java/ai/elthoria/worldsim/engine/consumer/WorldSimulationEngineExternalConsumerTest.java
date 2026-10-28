package ai.elthoria.worldsim.engine.consumer;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.settings.GameSettingsCatalog;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationEngineExternalConsumerTest {

    @Test
    void externalConsumerCanUseDeterministicEngineUtilitiesAndCatalog() {
        SimRng first = new SimRng("seed-1", "config-1", 4);
        SimRng second = new SimRng("seed-1", "config-1", 4);

        assertEquals(
                first.rollIntInclusive("engine", "entity", "roll", 1, 100),
                second.rollIntInclusive("engine", "entity", "roll", 1, 100));
        assertNotEquals(SimRng.xmur3("roll-a"), SimRng.xmur3("roll-b"));
        assertFalse(GameSettingsCatalog.descriptors().isEmpty());
        assertTrue(GameSettingsCatalog.descriptors().stream()
                .anyMatch(descriptor -> descriptor.getPath().contains("gameplay")));
    }

    @Test
    void packagedJarContainsEngineButNoHostOrPersistenceClasses() throws IOException {
        String configuredPath = System.getProperty("world.simulation.engine.jar.path");
        Path jarPath = Path.of(configuredPath);
        assertTrue(Files.isRegularFile(jarPath), "Expected packaged engine JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            assertTrue(entries.contains("ai/elthoria/worldsim/engine/WorldSimEngine.class"));
            assertTrue(entries.contains("ai/elthoria/worldsim/engine/SimRng.class"));
            assertFalse(entries.stream().anyMatch(entry ->
                    entry.startsWith("ai/elthoria/repositories/")
                            || entry.startsWith("ai/elthoria/services/")
                            || entry.startsWith("ai/elthoria/controllers/")
                            || entry.startsWith("ai/elthoria/config/")));
        }
    }
}
