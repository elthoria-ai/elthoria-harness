package ai.elthoria.contracts.simulation;

/**
 * Versioned GM decision for one lore-versus-world diagnostic.
 */
public record WorldLoreConstraintResolutionCommand(
        String schemaVersion,
        String constraintKey,
        String atomKey,
        Action action,
        String note,
        Long loreEntryId,
        Boolean disableLoreEntry
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-lore-constraint-resolution-command.v1";

    public WorldLoreConstraintResolutionCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        action = action == null ? Action.RETCON_SIM : action;
        disableLoreEntry = disableLoreEntry == null ? Boolean.FALSE : disableLoreEntry;
    }

    public enum Action {
        RETCON_SIM,
        FLAG_LORE,
        DISMISS
    }
}
