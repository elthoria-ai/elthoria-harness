package ai.elthoria.contracts.themes;

/**
 * Provider-neutral theme definition shared by Play, Studio, and frontend tooling.
 */
public record ThemeDefinition(
        Long id,
        String name,
        String displayName,
        String description,
        Integer primaryRed,
        Integer primaryGreen,
        Integer primaryBlue,
        Integer accentRed,
        Integer accentGreen,
        Integer accentBlue,
        Integer warnRed,
        Integer warnGreen,
        Integer warnBlue,
        Integer bgStartRed,
        Integer bgStartGreen,
        Integer bgStartBlue,
        Integer bgEndRed,
        Integer bgEndGreen,
        Integer bgEndBlue,
        Integer cardRed,
        Integer cardGreen,
        Integer cardBlue,
        Double cardOpacity,
        Integer toolbarStartRed,
        Integer toolbarStartGreen,
        Integer toolbarStartBlue,
        Integer toolbarEndRed,
        Integer toolbarEndGreen,
        Integer toolbarEndBlue,
        Integer textRed,
        Integer textGreen,
        Integer textBlue,
        Double textMutedOpacity,
        Boolean isDarkTheme,
        String emoji
) {
}
