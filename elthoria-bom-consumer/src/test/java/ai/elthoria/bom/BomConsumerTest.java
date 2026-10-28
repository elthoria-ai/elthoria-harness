package ai.elthoria.bom;

import ai.elthoria.contracts.media.SceneMediaContext;
import ai.elthoria.oracle.OracleTableRuntime;
import ai.elthoria.worldsim.application.media.ProviderNeutralSceneMediaPlanner;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BomConsumerTest {

    @Test
    void resolvesReusableArtifactsThroughTheBom() {
        SceneMediaContext context = new SceneMediaContext(
                "scene-1",
                "location-1",
                "The Crossroads",
                "A tense meeting",
                "Negotiation at dusk",
                List.of("character-1"),
                List.of("Ari")
        );

        var mediaPlan = new ProviderNeutralSceneMediaPlanner().plan(
                context,
                Map.of("scene-1.backdrop", "asset://backdrop")
        );

        assertNotNull(mediaPlan);
        assertEquals("asset://backdrop", mediaPlan.cues().get(0).assetRef());
        assertNotNull(new OracleTableRuntime(List.of()));
    }
}
