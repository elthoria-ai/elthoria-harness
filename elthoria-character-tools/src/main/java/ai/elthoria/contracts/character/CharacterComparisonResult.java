package ai.elthoria.contracts.character;

/**
 * One expected-versus-actual comparison from a character verification run.
 */
public record CharacterComparisonResult(
        String attribute,
        boolean match,
        String expectedValue,
        String actualValue,
        String details
) {
}