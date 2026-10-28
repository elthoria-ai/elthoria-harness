package ai.elthoria.worldsim.oracle.consumer;

import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.oracle.OracleTableInjectionRequest;
import ai.elthoria.worldsim.oracle.WorldOracleTablePolicy;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldOracleExternalConsumerTest {

    @Test
    void consumesOracleArtifactAsAnExternalLibrary() throws Exception {
        TableOracleState oracle = TableOracleState.builder().build();
        TableOracleState.InjectedTable table = new WorldOracleTablePolicy().inject(
                oracle,
                OracleTableInjectionRequest.builder().name("External table").build(),
                List.of(TableOracleState.InjectedTable.Entry.builder().value("usable").build()));

        assertEquals("oracle.external_table", table.getId());
        assertEquals("ai.elthoria.worldsim.oracle", WorldOracleTablePolicy.class.getPackageName());
    }

    @Test
    void packagedJarContainsPolicyAndNoHostFrameworks() throws IOException {
        Path jarPath = Path.of(System.getProperty("oracle.jar.path"));
        assertTrue(Files.isRegularFile(jarPath), "expected packaged oracle jar at " + jarPath);

        try (JarFile jar = new JarFile(jarPath.toFile())) {
            assertTrue(jar.getEntry("ai/elthoria/worldsim/oracle/WorldOracleTablePolicy.class") != null);
            assertTrue(jar.getEntry("ai/elthoria/worldsim/oracle/OracleTableInjectionRequest.class") != null);
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
            assertFalse(jar.stream().anyMatch(entry -> entry.getName().startsWith("org/slf4j/")));
        }

        assertTrue(Map.class.getName().contains("Map"));
    }
}
