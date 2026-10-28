package ai.elthoria.worldsim.model.consumer;

import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationModelExternalConsumerTest {

    @Test
    void externalConsumerCanBuildAndMutateThePersistedStateModel() {
        WorldSimState state = WorldSimState.builder()
                .runId("run-1")
                .seed("seed-1")
                .week(3)
                .build();

        assertEquals("run-1", state.getRunId());
        assertEquals("seed-1", state.getSeed());
        assertEquals(3, state.getWeek());
        assertEquals(WorldSimState.SIM_CONFIG_VERSION, state.getSimConfigVersion());
        assertEquals(Season.SPRING, state.getSeason());
        assertNotNull(state.getGameSettings());

        RelationshipVector relationship = state.relationshipOrCreate("agent-a", "agent-b");
        assertEquals(relationship, state.relationship("agent-a", "agent-b"));
        assertEquals(1, state.getRelationships().size());

        GameSettings settings = new GameSettings();
        assertEquals("Balanced", settings.getDifficultyPreset());
    }

    @Test
    void packagedJarContainsOnlyModelAndSettingsTypes() throws IOException {
        String configuredPath = System.getProperty("world.simulation.model.jar.path");
        assertNotNull(configuredPath, "Maven must pass the packaged model JAR path");

        Path jarPath = Path.of(configuredPath);
        assertTrue(Files.isRegularFile(jarPath), "Expected packaged model JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            assertTrue(entries.contains("ai/elthoria/worldsim/model/WorldSimState.class"));
            assertTrue(entries.contains("ai/elthoria/worldsim/settings/GameSettings.class"));
            assertTrue(entries.stream().noneMatch(entry ->
                    entry.startsWith("ai/elthoria/worldsim/engine/")
                            || entry.startsWith("ai/elthoria/services/")
                            || entry.startsWith("org/springframework/")
                            || entry.startsWith("com/fasterxml/jackson/")
                            || entry.startsWith("lombok/")));
        }
    }
}
