package dev.elthoria.worldsim.entitycatalog;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEntityCatalogExternalConsumerTest {

    @Test
    void packagedArtifactExposesEntityCatalogProjectionWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("entity-catalog-projection.jar.path"));
        assertTrue(jar.isFile(), "entity catalog projection jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/entitycatalog/WorldEntityCatalogInput.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/entitycatalog/WorldEntityCatalogProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
