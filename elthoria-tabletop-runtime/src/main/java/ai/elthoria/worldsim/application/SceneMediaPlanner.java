package ai.elthoria.worldsim.application;

import ai.elthoria.contracts.media.SceneMediaContext;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.application.media.ProviderNeutralSceneMediaPlanner;
import ai.elthoria.worldsim.model.Scene;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 * Host adapter from the persistence-facing scene model to the reusable media
 * planner in the integration SDK.
 */
@Component
public class SceneMediaPlanner {

    private final ProviderNeutralSceneMediaPlanner delegate = new ProviderNeutralSceneMediaPlanner();

    public SceneExperience.MediaPlan plan(Scene scene) {
        return plan(scene, Map.of());
    }

    public SceneExperience.MediaPlan plan(Scene scene, Map<String, String> assetRefs) {
        Objects.requireNonNull(scene, "scene");
        return delegate.plan(new SceneMediaContext(
                scene.getId(),
                scene.getLocationId(),
                scene.getLocationName(),
                scene.getTitle(),
                scene.getScenario(),
                scene.getCastIds(),
                scene.getCastNames()
        ), assetRefs);
    }
}
