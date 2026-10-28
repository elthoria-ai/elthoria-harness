package dev.elthoria.worldsim.ruleweightprojection;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleWeightExternalConsumerTest {

    @Test
    void packagedJarExposesRuleWeightProjectionWithoutHostFrameworks() throws Exception {
        Path jar = Path.of(System.getProperty("rule-weight-projection.jar.path"));
        assertTrue(Files.exists(jar));
        try (JarFile archive = new JarFile(jar.toFile())) {
            assertTrue(archive.getEntry(
                    "ai/elthoria/worldsim/ruleweightprojection/RuleWeightProjector.class") != null);
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
