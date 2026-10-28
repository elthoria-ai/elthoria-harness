package ai.elthoria.worldsim.application.media;

import ai.elthoria.contracts.media.SceneMediaContext;
import ai.elthoria.contracts.scene.SceneExperience;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider-neutral media planning for playable scenes.
 *
 * <p>This class owns the reusable cue vocabulary and deterministic prompt
 * construction. Hosts adapt their scene model into {@link SceneMediaContext};
 * providers and asset stores consume the resulting {@link SceneExperience.MediaPlan}
 * independently.</p>
 */
public final class ProviderNeutralSceneMediaPlanner {

    public SceneExperience.MediaPlan plan(SceneMediaContext context) {
        return plan(context, Map.of());
    }

    public SceneExperience.MediaPlan plan(SceneMediaContext context, Map<String, String> assetRefs) {
        Objects.requireNonNull(context, "context");

        List<SceneExperience.MediaCue> cues = new ArrayList<>();
        Map<String, String> resolvedAssetRefs = assetRefs == null ? Map.of() : assetRefs;
        String location = firstNonBlank(
                context.locationName(),
                context.locationId(),
                "the scene location"
        );
        String scenario = firstNonBlank(
                context.scenario(),
                context.title(),
                "the current situation"
        );
        String sceneId = context.sceneId();
        String backdropCueId = sceneId + ".backdrop";

        cues.add(new SceneExperience.MediaCue(
                backdropCueId,
                "BACKDROP",
                "Cinematic establishing image of " + location + ": " + scenario,
                resolvedAssetRefs.get(backdropCueId),
                true
        ));

        List<String> ids = context.castIds();
        List<String> names = context.castNames();
        for (int i = 0; i < Math.max(ids.size(), names.size()); i++) {
            String id = valueAt(ids, i);
            String name = firstNonBlank(valueAt(names, i), id, "an unnamed participant");
            String portraitCueId = sceneId + ".portrait." + i;
            cues.add(new SceneExperience.MediaCue(
                    portraitCueId,
                    "PORTRAIT",
                    "Character portrait of " + name + " during " + scenario,
                    resolvedAssetRefs.getOrDefault(
                            portraitCueId,
                            id == null ? null : "character:" + id
                    ),
                    true
            ));
        }

        String soundscapeCueId = sceneId + ".soundscape";
        cues.add(new SceneExperience.MediaCue(
                soundscapeCueId,
                "SOUNDSCAPE",
                "Ambient soundscape for " + location,
                resolvedAssetRefs.get(soundscapeCueId),
                true
        ));

        return new SceneExperience.MediaPlan(cues);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String valueAt(List<String> values, int index) {
        return index < values.size() ? values.get(index) : null;
    }
}
