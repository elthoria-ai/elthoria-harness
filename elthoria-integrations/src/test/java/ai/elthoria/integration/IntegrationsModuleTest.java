package ai.elthoria.integration;

import ai.elthoria.contracts.integration.SceneIntegrationManifest;
import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;
import ai.elthoria.contracts.media.SceneMediaContext;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.integration.spi.GeneratedMediaAssetSink;
import ai.elthoria.worldsim.application.integration.SceneIntegrationDiscoveryService;
import ai.elthoria.worldsim.application.media.MediaGenerationService;
import ai.elthoria.worldsim.application.media.MediaProvider;
import ai.elthoria.worldsim.application.media.MediaProviderRegistry;
import ai.elthoria.worldsim.application.media.ProviderNeutralSceneMediaPlanner;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntegrationsModuleTest {

    @Test
    void orchestratesProvidersAndPublishesCapabilitiesWithoutTheExecutableApplication() {
        MediaProvider provider = new MediaProvider() {
            @Override
            public String id() {
                return "fixture";
            }

            @Override
            public boolean supports(MediaGenerationRequest request) {
                return "image".equals(request.kind());
            }

            @Override
            public MediaGenerationResult generate(MediaGenerationRequest request) {
                return new MediaGenerationResult(id(), true, List.of(), null);
            }
        };
        AtomicBoolean persisted = new AtomicBoolean();
        GeneratedMediaAssetSink sink = (request, result) -> persisted.set(true);
        MediaGenerationService generation = new MediaGenerationService(
                new MediaProviderRegistry(List.of(provider)),
                sink
        );

        MediaGenerationResult result = generation.generate(new MediaGenerationRequest(
                "scene-1", "cue-1", "image", "A moonlit citadel", "fixture", null, Map.of()
        ));
        SceneIntegrationManifest manifest = new SceneIntegrationDiscoveryService(generation).current();

        assertTrue(result.completed());
        assertTrue(persisted.get());
        assertEquals(List.of("fixture"), manifest.mediaProviders());
        assertTrue(manifest.capabilities().contains("media.generation"));
    }

    @Test
    void plansStableBackdropPortraitAndSoundscapeCuesForAnyHost() {
        ProviderNeutralSceneMediaPlanner planner = new ProviderNeutralSceneMediaPlanner();

        SceneExperience.MediaPlan plan = planner.plan(new SceneMediaContext(
                "scene-2",
                "loc.harbor",
                "Old Harbor",
                "The bell at dusk",
                "A warning arrives before the tide turns.",
                List.of("npc.mara", "npc.kael"),
                List.of("Mara")
        ), Map.of(
                "scene-2.backdrop", "generated:backdrop",
                "scene-2.soundscape", "generated:sound"
        ));

        assertEquals(4, plan.cues().size());
        assertEquals("BACKDROP", plan.cues().get(0).kind());
        assertEquals("generated:backdrop", plan.cues().get(0).assetRef());
        assertEquals("character:npc.kael", plan.cues().get(2).assetRef());
        assertEquals("generated:sound", plan.cues().get(3).assetRef());
        assertTrue(plan.cues().stream().allMatch(SceneExperience.MediaCue::optional));
    }

    @Test
    void suppliesDeterministicFallbackCopyWhenSceneFactsAreSparse() {
        SceneExperience.MediaPlan plan = new ProviderNeutralSceneMediaPlanner().plan(
                new SceneMediaContext("scene-3", null, null, null, null, null, null)
        );

        assertEquals("Cinematic establishing image of the scene location: the current situation",
                plan.cues().get(0).prompt());
        assertEquals("Ambient soundscape for the scene location", plan.cues().get(1).prompt());
    }
}
