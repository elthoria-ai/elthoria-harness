package ai.elthoria.contracts.simulation;

/**
 * Explicit request to apply one supported world-simulation difficulty preset.
 */
public record WorldSimulationSettingsPresetCommand(
        String preset
) {
    public WorldSimulationSettingsPresetCommand {
        preset = preset == null ? null : preset.trim();
    }
}
