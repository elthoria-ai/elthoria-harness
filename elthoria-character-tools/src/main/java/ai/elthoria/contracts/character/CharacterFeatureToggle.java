package ai.elthoria.contracts.character;

/**
 * A feature identifier and whether it participates in verification.
 */
public record CharacterFeatureToggle(
        long id,
        boolean enabled
) {
}