package ai.elthoria.contracts.character;

/**
 * Expected attack values for a character verification run.
 */
public record CharacterExpectedAttack(
        String hand,
        Integer attackBonus,
        Integer damageBonus,
        String damageDice
) {
}