package ai.elthoria.scene.experience.consumer;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.scene.experience.SceneExperienceMapper;
import ai.elthoria.worldsim.model.Scene;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneExperienceExternalConsumerTest {

    @Test
    void consumesPublicSceneProjectionApi() {
        SceneExperienceMapper mapper = new SceneExperienceMapper((scene, assetRefs) ->
                new SceneExperience.MediaPlan(List.of(
                        new SceneExperience.MediaCue("external", "BACKDROP", "prompt", "asset:external", true)
                )));

        SceneExperience experience = mapper.map(Scene.builder().id("external-scene").build());

        assertTrue(experience.id().equals("external-scene"));
        assertTrue(experience.media().cues().get(0).assetRef().equals("asset:external"));
    }

    @Test
    void packagedJarContainsReusableSceneClassesOnly() throws Exception {
        File jar = new File(System.getProperty("scene.experience.jar.path"));
        assertTrue(jar.isFile(), "Expected packaged scene experience JAR: " + jar);

        try (JarFile archive = new JarFile(jar)) {
            assertTrue(archive.getEntry(
                    "ai/elthoria/scene/experience/SceneExperienceMapper.class") != null);
            assertTrue(archive.getEntry(
                    "ai/elthoria/scene/experience/SceneExperienceMediaPlanner.class") != null);
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("ai/elthoria/services/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Repository")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Spring")));
        }
    }
}
