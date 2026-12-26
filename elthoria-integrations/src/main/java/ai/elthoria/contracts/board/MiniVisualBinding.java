package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Explicit visual binding between a physical miniature / VTT token and canonical
 * Elthoria campaign, combat, stealth, and living-world identities.
 */
public record MiniVisualBinding(
        String schemaVersion,
        String miniId,
        String subjectId,
        String displayName,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long characterId,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long encounterEntryId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String stealthNpcId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String worldSimEntityId,
        @JsonInclude(JsonInclude.Include.NON_NULL) Long worldSimulationId,
        String sizeClass,
        @JsonInclude(JsonInclude.Include.NON_NULL) String baseColor,
        @JsonInclude(JsonInclude.Include.NON_NULL) String baseTag,
        @JsonInclude(JsonInclude.Include.NON_NULL) String visualCue,
        @JsonInclude(JsonInclude.Include.NON_NULL) String referenceImagePath
) {
    public static final String SCHEMA_VERSION = "elthoria.mini-visual-binding.v1";

    public MiniVisualBinding {
        schemaVersion = (schemaVersion == null || schemaVersion.isBlank()) ? SCHEMA_VERSION : schemaVersion;
        sizeClass = (sizeClass == null || sizeClass.isBlank()) ? "MEDIUM" : sizeClass;
    }
}
