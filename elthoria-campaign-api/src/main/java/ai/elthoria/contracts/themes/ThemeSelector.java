package ai.elthoria.contracts.themes;

/**
 * Lightweight theme entry used by a theme picker.
 */
public record ThemeSelector(
        String name,
        String displayName,
        String description,
        String cssClass,
        String styleFile,
        String isCustom,
        String id
) {
}
