package dev.elthoria.worldsim.settingsprojection;

import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingDescriptor;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingsCommandPolicy;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingsProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorldSimulationSettingsProjectorTest {

    private static final List<WorldSimulationSettingDescriptor> DESCRIPTORS = List.of(
            new WorldSimulationSettingDescriptor(
                    "Gameplay",
                    List.of("gameplay", "difficultyScale"),
                    "Difficulty Scale",
                    "Tunable: gameplay.difficultyScale",
                    0.5,
                    3.0,
                    0.05,
                    "number"
            ),
            new WorldSimulationSettingDescriptor(
                    "Gameplay",
                    List.of("gameplay", "terminalEnabled"),
                    "Terminal Enabled",
                    "Tunable: gameplay.terminalEnabled",
                    0,
                    1,
                    1,
                    "boolean"
            )
    );

    @Test
    void groupsDescriptorsAndReadsNestedScalarValues() {
        WorldSimulationSettingsWorkspace workspace = WorldSimulationSettingsProjector.project(
                7L,
                "Balanced",
                List.of("StoryFirst", "Balanced"),
                DESCRIPTORS,
                Map.of("gameplay", Map.of("difficultyScale", 1.75, "terminalEnabled", true))
        );

        assertEquals(7L, workspace.simulationId());
        assertEquals("Balanced", workspace.activePreset());
        assertEquals(1, workspace.sections().size());
        assertEquals(2, workspace.sections().get(0).settings().size());
        assertEquals(1.75, ((Number) workspace.sections().get(0).settings().get(0).value()).doubleValue());
        assertEquals(true, workspace.sections().get(0).settings().get(1).value());
    }

    @Test
    void validatesPathsAndPresetsBeforeHostMutation() {
        WorldSimulationSettingsCommandPolicy.requireKnownPath(
                List.of("gameplay", "difficultyScale"), DESCRIPTORS);
        WorldSimulationSettingsCommandPolicy.requireKnownPreset(
                "Balanced", List.of("StoryFirst", "Balanced"));

        assertThrows(IllegalArgumentException.class, () ->
                WorldSimulationSettingsCommandPolicy.requireKnownPath(
                        List.of("internal", "secret"), DESCRIPTORS));
        assertThrows(IllegalArgumentException.class, () ->
                WorldSimulationSettingsCommandPolicy.requireKnownPreset(
                        "Impossible", List.of("StoryFirst", "Balanced")));
    }
}
