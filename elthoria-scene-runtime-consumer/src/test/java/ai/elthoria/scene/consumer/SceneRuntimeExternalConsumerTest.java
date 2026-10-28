package ai.elthoria.scene.consumer;

import ai.elthoria.scene.MythicSceneRuntime;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneRuntimeExternalConsumerTest {

    @Test
    void consumesSceneRuntimeThroughPublicApi() {
        MythicSceneRuntime runtime = new MythicSceneRuntime();
        runtime.setRandomSeed(11L);

        assertTrue(runtime.startScene().locationDescriptors.size() >= 1);
        assertTrue(runtime.generateNPC().conversations.size() >= 1);
        assertTrue(runtime.finishScene(12, 10).investigationSuccess);
    }

    @Test
    void packagedJarContainsRuntimeAndNoHostImplementation() throws Exception {
        File jar = new File(System.getProperty("scene.runtime.jar.path"));
        assertTrue(jar.isFile(), "Expected packaged scene runtime JAR: " + jar);

        try (JarFile archive = new JarFile(jar)) {
            assertTrue(archive.getEntry("ai/elthoria/scene/MythicSceneRuntime.class") != null);
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("ai/elthoria/services/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Spring")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Repository")));
        }
    }
}
