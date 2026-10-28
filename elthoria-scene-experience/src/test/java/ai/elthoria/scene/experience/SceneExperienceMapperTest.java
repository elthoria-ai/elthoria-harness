package ai.elthoria.scene.experience;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneExperienceMapperTest {

    private final SceneExperienceMapper mapper = new SceneExperienceMapper((scene, assetRefs) ->
            new SceneExperience.MediaPlan(List.of(
                    new SceneExperience.MediaCue(
                            scene.getId() + ".backdrop",
                            "BACKDROP",
                            scene.getTitle(),
                            assetRefs.get("backdrop"),
                            true
                    )
            )));

    @Test
    void projectsPlayableSceneWithoutLeakingPrivateThoughts() {
        Scene scene = Scene.builder()
                .id("scene.4.2")
                .week(4)
                .index(2)
                .title("The bell at dusk")
                .castIds(List.of("npc.mara"))
                .castNames(List.of("Mara"))
                .turns(List.of(SceneTurn.builder()
                        .actorId("npc.mara")
                        .speech("The bell is wrong.")
                        .thought("Keep the secret.")
                        .build()))
                .build();

        SceneExperience experience = mapper.map(scene, Map.of("backdrop", "generated:backdrop"));

        assertEquals(SceneExperience.SCHEMA_VERSION, experience.schemaVersion());
        assertEquals("scene.4.2", experience.id());
        assertEquals(List.of(new SceneExperience.Participant("npc.mara", "Mara")), experience.cast());
        assertEquals("The bell is wrong.", experience.turns().get(0).speech());
        assertEquals("generated:backdrop", experience.media().cues().get(0).assetRef());
        assertTrue(experience.turns().get(0).action() == null);
    }

    @Test
    void preservesUnpairedCastAndNullSafeCollections() {
        Scene scene = Scene.builder()
                .castIds(List.of("npc.one", "npc.two"))
                .castNames(List.of("One"))
                .turns(null)
                .build();

        SceneExperience experience = mapper.map(scene);

        assertEquals(2, experience.cast().size());
        assertEquals("npc.two", experience.cast().get(1).id());
        assertEquals(null, experience.cast().get(1).name());
        assertEquals(List.of(), experience.turns());
    }

    @Test
    void filtersNullScenesWhenMappingCollections() {
        assertEquals(1, mapper.mapAll(Arrays.asList(Scene.builder().id("one").build(), null)).size());
        assertThrows(NullPointerException.class, () -> mapper.map(null));
    }
}
