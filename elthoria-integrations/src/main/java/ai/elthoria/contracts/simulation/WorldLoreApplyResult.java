package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned outcome of applying a lore proposal to live campaign state.
 */
public record WorldLoreApplyResult(
        String schemaVersion,
        List<String> createdEntityIds,
        List<String> updatedEntityIds,
        int appliedRelationCount,
        List<String> failedRelationKeys,
        List<String> skippedEntityNames,
        List<Long> loreEntryIds,
        String message,
        WorldLoreConstraintReport validation
) {
    public static final String SCHEMA_VERSION = "elthoria.world-lore-apply-result.v1";

    public WorldLoreApplyResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        createdEntityIds = immutable(createdEntityIds);
        updatedEntityIds = immutable(updatedEntityIds);
        failedRelationKeys = immutable(failedRelationKeys);
        skippedEntityNames = immutable(skippedEntityNames);
        loreEntryIds = immutable(loreEntryIds);
    }

    private static <T> List<T> immutable(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
