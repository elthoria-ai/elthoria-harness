package dev.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.worldsim.contracts.WorldSimulationCreateProjector;
import ai.elthoria.worldsim.dto.WorldSimCreateRequest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorldSimulationCreateProjectorTest {

    @Test
    void projectsNeutralCommandIntoReusableLegacyRequest() {
        WorldSimulationCreateCommand command = new WorldSimulationCreateCommand(
                null,
                "The Ashen March",
                "seed-7",
                "HostileWorld",
                42,
                false,
                false,
                true,
                false,
                false,
                "GRIM_DARK",
                44,
                28,
                Map.of("pressure", 0.75));

        WorldSimCreateRequest request = WorldSimulationCreateProjector.toRequest(command);

        assertEquals("The Ashen March", request.getName());
        assertEquals("seed-7", request.getSeed());
        assertEquals("HostileWorld", request.getDifficultyPreset());
        assertEquals(42, request.getMaxAgents());
        assertEquals(false, request.isWriteJournal());
        assertEquals(false, request.isGenerateWorldMap());
        assertEquals(true, request.isBlankCanvas());
        assertEquals("GRIM_DARK", request.getWorldTheme());
        assertEquals(44, request.getMapWidth());
        assertEquals(28, request.getMapHeight());
        assertEquals(0.75, ((Number) request.getSettingsOverrides().get("pressure")).doubleValue());
        assertThrows(UnsupportedOperationException.class,
                () -> request.getSettingsOverrides().put("other", true));
    }

    @Test
    void normalizesMissingCommandToLegacyDefaults() {
        WorldSimCreateRequest request = WorldSimulationCreateProjector.toRequest(null);

        assertEquals("Balanced", request.getDifficultyPreset());
        assertEquals(60, request.getMaxAgents());
        assertEquals(30, request.getMapWidth());
        assertEquals(20, request.getMapHeight());
        assertEquals(true, request.isGenerateWorldMap());
        assertEquals(true, request.isWriteLore());
        assertNull(request.getSettingsOverrides());
    }
}
