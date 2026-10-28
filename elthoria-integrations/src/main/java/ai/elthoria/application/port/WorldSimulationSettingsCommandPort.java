package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationSettingUpdate;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsPresetCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;

/**
 * Application boundary for explicit world-simulation settings mutations.
 */
public interface WorldSimulationSettingsCommandPort {

    WorldSimulationSettingsWorkspace update(
            Long simulationId,
            WorldSimulationSettingUpdate command
    );

    WorldSimulationSettingsWorkspace applyPreset(
            Long simulationId,
            WorldSimulationSettingsPresetCommand command
    );
}
