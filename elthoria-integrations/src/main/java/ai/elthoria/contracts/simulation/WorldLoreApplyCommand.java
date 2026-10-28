package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned command that materializes a reviewed lore proposal into a simulation.
 */
public record WorldLoreApplyCommand(
        String schemaVersion,
        String sourceText,
        Boolean persistLore,
        List<WorldLoreIntakePreview.Entity> entities,
        List<WorldLoreIntakePreview.Relation> relations
) {
    public static final String SCHEMA_VERSION = "elthoria.world-lore-apply-command.v1";

    public WorldLoreApplyCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        persistLore = persistLore == null ? Boolean.TRUE : persistLore;
        entities = entities == null ? List.of() : List.copyOf(entities);
        relations = relations == null ? List.of() : List.copyOf(relations);
    }
}
