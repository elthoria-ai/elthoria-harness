package ai.elthoria.scene;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MythicSceneRuntimeTest {

    @Test
    void seededSceneGenerationIsStableAndUsesExpectedShape() {
        MythicSceneRuntime first = new MythicSceneRuntime();
        MythicSceneRuntime second = new MythicSceneRuntime();
        first.setRandomSeed(42L);
        second.setRandomSeed(42L);

        var firstScene = first.startScene();
        var secondScene = second.startScene();

        assertEquals(firstScene.locationDescriptors, secondScene.locationDescriptors);
        assertEquals(4, firstScene.locationDescriptors.size());
        assertEquals(5, firstScene.sounds.size());
    }

    @Test
    void generationAndInvestigationRemainHostNeutral() {
        MythicSceneRuntime runtime = new MythicSceneRuntime();
        runtime.setRandomSeed(7L);

        var npc = runtime.generateNPC();
        assertEquals(5, npc.appearances.size());
        assertEquals(10, npc.conversations.size());
        assertEquals(true, runtime.finishScene(20, 10).investigationSuccess);
    }

    @Test
    void unknownTablesFailClearly() {
        MythicSceneRuntime runtime = new MythicSceneRuntime();
        assertThrows(IllegalArgumentException.class, () -> runtime.rollDescriptors("missing", 1));
    }
}
