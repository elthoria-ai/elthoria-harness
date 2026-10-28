package dev.elthoria.worldsim.oracleprojection;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldOracleExternalConsumerTest {

    @Test
    void packagedArtifactExposesOracleProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("oracle-projection.jar.path"));
        assertTrue(jar.isFile(), "oracle projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/oracleprojection/WorldOracleProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
