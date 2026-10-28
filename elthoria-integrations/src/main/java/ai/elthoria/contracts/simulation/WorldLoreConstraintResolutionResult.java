package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned outcome of resolving one lore constraint diagnostic.
 */
public record WorldLoreConstraintResolutionResult(
        String schemaVersion,
        boolean resolved,
        WorldLoreConstraintResolutionCommand.Action action,
        String issueType,
        String constraintKey,
        String sourceKey,
        String message,
        List<String> createdEntityIds,
        List<String> updatedEntityIds,
        List<Long> flaggedLoreEntryIds,
        List<String> removedFactAtomKeys,
        List<String> remainingIssueKeys
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-lore-constraint-resolution-result.v1";

    public WorldLoreConstraintResolutionResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        createdEntityIds = immutable(createdEntityIds);
        updatedEntityIds = immutable(updatedEntityIds);
        flaggedLoreEntryIds = immutable(flaggedLoreEntryIds);
        removedFactAtomKeys = immutable(removedFactAtomKeys);
        remainingIssueKeys = immutable(remainingIssueKeys);
    }

    private static <T> List<T> immutable(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
