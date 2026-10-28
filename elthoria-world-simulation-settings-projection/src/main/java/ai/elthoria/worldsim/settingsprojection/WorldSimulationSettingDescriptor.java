package ai.elthoria.worldsim.settingsprojection;

import java.util.List;

public record WorldSimulationSettingDescriptor(
        String section,
        List<String> path,
        String title,
        String description,
        double min,
        double max,
        double step,
        String type
) {
    public WorldSimulationSettingDescriptor {
        section = section == null ? "" : section;
        path = path == null ? List.of() : path.stream().filter(value -> value != null && !value.isBlank()).toList();
        title = title == null ? "" : title;
        description = description == null ? "" : description;
        type = type == null || type.isBlank() ? "number" : type;
    }
}
