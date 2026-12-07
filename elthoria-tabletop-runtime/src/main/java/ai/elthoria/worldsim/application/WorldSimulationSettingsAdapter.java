package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationSettingsCommandPort;
import ai.elthoria.application.port.WorldSimulationSettingsReadPort;
import ai.elthoria.contracts.simulation.WorldSimulationSettingUpdate;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsPresetCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.elthoria.worldsim.settings.GameSettingsCatalog;
import ai.elthoria.worldsim.settings.GameSettingsService;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingDescriptor;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingsCommandPolicy;
import ai.elthoria.worldsim.settingsprojection.WorldSimulationSettingsProjector;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Compatibility adapter that keeps the mutable settings tree behind stable read and command ports.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationSettingsAdapter
        implements WorldSimulationSettingsReadPort, WorldSimulationSettingsCommandPort {

    private final WorldSimulationService simulationService;
    private final ObjectMapper objectMapper;

    @Override
    public WorldSimulationSettingsWorkspace read(Long simulationId) {
        return project(simulationId, simulationService.getSettings(simulationId));
    }

    @Override
    public WorldSimulationSettingsWorkspace update(
            Long simulationId,
            WorldSimulationSettingUpdate command
    ) {
        if (command == null || command.path().isEmpty() || command.value() == null) {
            throw new IllegalArgumentException("A settings path and scalar value are required");
        }
        WorldSimulationSettingsCommandPolicy.requireKnownPath(command.path(), descriptors());
        GameSettings settings = simulationService.updateSettings(
                simulationId,
                Map.of("path", command.path(), "value", command.value())
        );
        return project(simulationId, settings);
    }

    @Override
    public WorldSimulationSettingsWorkspace applyPreset(
            Long simulationId,
            WorldSimulationSettingsPresetCommand command
    ) {
        String preset = command == null ? null : command.preset();
        WorldSimulationSettingsCommandPolicy.requireKnownPreset(preset, GameSettingsService.PRESETS);
        GameSettings settings = simulationService.updateSettings(
                simulationId,
                Map.of("preset", preset)
        );
        return project(simulationId, settings);
    }

    private WorldSimulationSettingsWorkspace project(Long simulationId, GameSettings settings) {
        Map<String, Object> values = settings == null
                ? Map.of()
                : objectMapper.convertValue(settings, new TypeReference<Map<String, Object>>() { });
        return WorldSimulationSettingsProjector.project(
                simulationId,
                settings == null ? null : settings.getDifficultyPreset(),
                GameSettingsService.PRESETS,
                descriptors(),
                values
        );
    }

    private static List<WorldSimulationSettingDescriptor> descriptors() {
        return GameSettingsCatalog.descriptors().stream()
                .map(descriptor -> new WorldSimulationSettingDescriptor(
                        descriptor.getSection(),
                        descriptor.getPath(),
                        descriptor.getTitle(),
                        descriptor.getDescription(),
                        descriptor.getMin(),
                        descriptor.getMax(),
                        descriptor.getStep(),
                        descriptor.getType()
                ))
                .toList();
    }
}
