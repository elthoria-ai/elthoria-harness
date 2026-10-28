package ai.elthoria.contracts.character;

/**
 * Provider-neutral character verification state exposed to Play and tooling.
 */
public record CharacterVerificationState(
        String characterIdentifier,
        String description,
        CharacterActiveFeatures activeFeatures,
        CharacterExpectedValues expectedValues
) {
}