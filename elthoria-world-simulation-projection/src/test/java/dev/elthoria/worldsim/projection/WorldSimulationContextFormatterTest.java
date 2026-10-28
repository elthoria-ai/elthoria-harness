package dev.elthoria.worldsim.projection;

import ai.elthoria.worldsim.projection.WorldSimulationContextFormatter;

import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationContextFormatterTest {

    private final WorldSimulationContextFormatter formatter = new WorldSimulationContextFormatter();

    @Test
    void rendersBoundedLivingWorldContextFromStateOnly() {
        WorldSimState state = WorldSimState.builder()
                .week(12)
                .mapEntityId(77L)
                .build();

        String context = formatter.format(state);

        assertTrue(context.contains("LIVING WORLD SIMULATION"));
        assertTrue(context.contains("week 12"));
        assertTrue(context.contains("HexCampaignMapEntity #77"));
        assertTrue(context.length() < 3300);
    }

    @Test
    void blankStateProducesNoContext() {
        assertEquals("", formatter.format(null));
    }
}
