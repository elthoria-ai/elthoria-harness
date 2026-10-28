package ai.elthoria.worldsim.settingsprojection;

import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WorldSimulationSettingsProjector {

    private WorldSimulationSettingsProjector() {
    }

    public static WorldSimulationSettingsWorkspace project(
            Long simulationId,
            String activePreset,
            List<String> presets,
            List<WorldSimulationSettingDescriptor> descriptors,
            Map<String, Object> values
    ) {
        Map<String, List<WorldSimulationSettingsWorkspace.Setting>> grouped = new LinkedHashMap<>();
        if (descriptors != null) {
            for (WorldSimulationSettingDescriptor descriptor : descriptors) {
                if (descriptor == null) {
                    continue;
                }
                WorldSimulationSettingsWorkspace.Setting setting =
                        new WorldSimulationSettingsWorkspace.Setting(
                                descriptor.path(),
                                descriptor.title(),
                                descriptor.description(),
                                descriptor.min(),
                                descriptor.max(),
                                descriptor.step(),
                                descriptor.type(),
                                scalarAt(values, descriptor.path())
                        );
                grouped.computeIfAbsent(descriptor.section(), ignored -> new ArrayList<>()).add(setting);
            }
        }

        List<WorldSimulationSettingsWorkspace.Section> sections = grouped.entrySet().stream()
                .map(entry -> new WorldSimulationSettingsWorkspace.Section(entry.getKey(), entry.getValue()))
                .toList();
        return new WorldSimulationSettingsWorkspace(
                null,
                simulationId,
                activePreset,
                presets,
                sections
        );
    }

    private static Object scalarAt(Map<String, Object> root, List<String> path) {
        Object cursor = root;
        if (path == null) {
            return null;
        }
        for (String part : path) {
            if (!(cursor instanceof Map<?, ?> map)) {
                return null;
            }
            cursor = map.get(part);
        }
        return cursor instanceof Number || cursor instanceof Boolean ? cursor : null;
    }
}
