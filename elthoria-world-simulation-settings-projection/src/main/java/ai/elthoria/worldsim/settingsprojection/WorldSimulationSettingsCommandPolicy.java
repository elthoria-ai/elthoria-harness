package ai.elthoria.worldsim.settingsprojection;

import java.util.List;

public final class WorldSimulationSettingsCommandPolicy {

    private WorldSimulationSettingsCommandPolicy() {
    }

    public static void requireKnownPath(
            List<String> path,
            List<WorldSimulationSettingDescriptor> descriptors
    ) {
        if (path == null || path.isEmpty()) {
            throw new IllegalArgumentException("A settings path and scalar value are required");
        }
        boolean known = descriptors != null && descriptors.stream()
                .filter(descriptor -> descriptor != null)
                .anyMatch(descriptor -> descriptor.path().equals(path));
        if (!known) {
            throw new IllegalArgumentException("Unknown settings path: " + String.join(".", path));
        }
    }

    public static void requireKnownPreset(String preset, List<String> presets) {
        if (preset == null || presets == null || !presets.contains(preset)) {
            throw new IllegalArgumentException("Unknown world-simulation settings preset");
        }
    }
}
