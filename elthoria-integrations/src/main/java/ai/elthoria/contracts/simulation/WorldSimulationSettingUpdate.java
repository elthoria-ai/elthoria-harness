package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Objects;

/**
 * Explicit scalar update for one catalogued world-simulation setting.
 */
public record WorldSimulationSettingUpdate(
        List<String> path,
        Object value
) {
    public WorldSimulationSettingUpdate {
        path = path == null
                ? List.of()
                : path.stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(part -> !part.isEmpty())
                        .limit(WorldSimulationSettingsWorkspace.MAX_PATH_SEGMENTS)
                        .toList();
        if (value != null && !(value instanceof Number) && !(value instanceof Boolean)) {
            throw new IllegalArgumentException("Setting values must be numeric or boolean");
        }
    }
}
