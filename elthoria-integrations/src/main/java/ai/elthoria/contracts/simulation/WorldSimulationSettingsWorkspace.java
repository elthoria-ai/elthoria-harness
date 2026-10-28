package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Objects;

/**
 * Versioned, provider-neutral projection for the reusable world-simulation settings workspace.
 */
public record WorldSimulationSettingsWorkspace(
        String schemaVersion,
        Long simulationId,
        String activePreset,
        List<String> presets,
        List<Section> sections
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-settings-workspace.v1";
    public static final int MAX_PRESETS = 16;
    public static final int MAX_SECTIONS = 32;
    public static final int MAX_SETTINGS_PER_SECTION = 512;
    public static final int MAX_PATH_SEGMENTS = 8;

    public WorldSimulationSettingsWorkspace {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        presets = boundedStrings(presets, MAX_PRESETS);
        sections = bounded(sections, MAX_SECTIONS);
    }

    public record Section(
            String title,
            List<Setting> settings
    ) {
        public Section {
            title = title == null ? "" : title;
            settings = bounded(settings, MAX_SETTINGS_PER_SECTION);
        }
    }

    public record Setting(
            List<String> path,
            String title,
            String description,
            double min,
            double max,
            double step,
            String type,
            Object value
    ) {
        public Setting {
            path = boundedStrings(path, MAX_PATH_SEGMENTS);
            title = title == null ? "" : title;
            description = description == null ? "" : description;
            type = type == null || type.isBlank() ? "number" : type;
            if (value != null && !(value instanceof Number) && !(value instanceof Boolean)) {
                throw new IllegalArgumentException("Setting values must be numeric or boolean");
            }
        }
    }

    private static <T> List<T> bounded(List<T> values, int limit) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .limit(limit)
                .toList();
    }

    private static List<String> boundedStrings(List<String> values, int limit) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .limit(limit)
                .toList();
    }
}
