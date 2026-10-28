package ai.elthoria.contracts.character;

/**
 * Expected saving throw values for a character verification run.
 */
public record CharacterSaves(
        Integer fortitude,
        Integer reflex,
        Integer will
) {
}