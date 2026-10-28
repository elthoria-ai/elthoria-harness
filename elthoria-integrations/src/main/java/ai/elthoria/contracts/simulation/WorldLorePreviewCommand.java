package ai.elthoria.contracts.simulation;

/**
 * Versioned, transport-neutral request to extract a reviewable proposal from lore text.
 */
public record WorldLorePreviewCommand(
        String schemaVersion,
        String text
) {
    public static final String SCHEMA_VERSION = "elthoria.world-lore-preview-command.v1";

    public WorldLorePreviewCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
