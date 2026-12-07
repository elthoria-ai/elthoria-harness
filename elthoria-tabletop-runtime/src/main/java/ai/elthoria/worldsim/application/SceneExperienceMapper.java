package ai.elthoria.worldsim.application;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.application.media.GeneratedMediaAssetService;
import ai.elthoria.worldsim.model.Scene;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Spring host adapter for the reusable scene projection. Generated media lookup remains
 * optional and host-owned while the player-facing mapping lives in its own artifact.
 */
@Component
public class SceneExperienceMapper {

    private final SceneMediaPlanner mediaPlanner;
    private final ai.elthoria.scene.experience.SceneExperienceMapper reusableMapper;

    @Autowired(required = false)
    private GeneratedMediaAssetService generatedMediaAssetService;

    public SceneExperienceMapper(SceneMediaPlanner mediaPlanner) {
        this.mediaPlanner = Objects.requireNonNull(mediaPlanner, "mediaPlanner");
        this.reusableMapper = new ai.elthoria.scene.experience.SceneExperienceMapper(
                this.mediaPlanner::plan
        );
    }

    public SceneExperience map(Scene scene) {
        Objects.requireNonNull(scene, "scene");
        return reusableMapper.map(scene, generatedAssetRefs(scene));
    }

    public List<SceneExperience> mapAll(List<Scene> scenes) {
        if (scenes == null || scenes.isEmpty()) {
            return List.of();
        }
        return scenes.stream()
                .filter(Objects::nonNull)
                .map(this::map)
                .toList();
    }

    private Map<String, String> generatedAssetRefs(Scene scene) {
        if (generatedMediaAssetService == null) {
            return Map.of();
        }
        try {
            return generatedMediaAssetService.assetRefsForScene(scene.getId());
        } catch (RuntimeException ignored) {
            // Optional generated media must never make the scene contract unavailable.
            return Map.of();
        }
    }
}
