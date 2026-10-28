package ai.elthoria.scene.experience;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.model.Scene;

import java.util.Map;

@FunctionalInterface
public interface SceneExperienceMediaPlanner {

    SceneExperience.MediaPlan plan(Scene scene, Map<String, String> assetRefs);

    default SceneExperience.MediaPlan plan(Scene scene) {
        return plan(scene, Map.of());
    }
}
