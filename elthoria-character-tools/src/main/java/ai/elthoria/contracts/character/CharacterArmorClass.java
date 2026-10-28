package ai.elthoria.contracts.character;

/**
 * Expected armor class values for a character verification run.
 */
public record CharacterArmorClass(
        Integer total,
        Integer touch,
        Integer flatFooted
) {
}