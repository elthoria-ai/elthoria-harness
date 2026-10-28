package ai.elthoria.contracts.simulation;

import java.util.List;
import java.util.Map;

/**
 * Versioned, transport-neutral command for creating or partially updating one world entity.
 * Null fields are omitted from updates and retain their existing values.
 */
public record WorldEntityMutationCommand(
        String schemaVersion,
        String kind,
        String name,
        String description,
        String regionId,
        String factionId,
        String hexCoordinate,
        String role,
        Boolean persistent,
        Double importance,
        List<String> importanceTags,
        Map<String, Double> skills,
        Map<String, Double> experience,
        Double power,
        Double danger,
        Double truthValue,
        String summary
) {
    public static final String SCHEMA_VERSION = "elthoria.world-entity-mutation-command.v1";

    public WorldEntityMutationCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        importanceTags = importanceTags == null ? null : List.copyOf(importanceTags);
        skills = skills == null ? null : Map.copyOf(skills);
        experience = experience == null ? null : Map.copyOf(experience);
    }
}
