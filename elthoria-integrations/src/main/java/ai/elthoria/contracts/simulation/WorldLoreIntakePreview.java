package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned extraction proposal. Applying it is a separate, explicit command.
 */
public record WorldLoreIntakePreview(
        String schemaVersion,
        List<Entity> entities,
        List<Relation> relations,
        List<String> skippedNames,
        List<String> warnings
) {
    public static final String SCHEMA_VERSION = "elthoria.world-lore-intake-preview.v1";

    public WorldLoreIntakePreview {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        entities = immutable(entities);
        relations = immutable(relations);
        skippedNames = immutable(skippedNames);
        warnings = immutable(warnings);
    }

    private static <T> List<T> immutable(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    public record Entity(
            String key,
            String kind,
            String name,
            String description,
            String matchedEntityId,
            double confidence,
            String source
    ) {
    }

    public record Relation(
            String relationType,
            String subjectKey,
            String objectKey,
            double confidence
    ) {
    }
}
