package ai.elthoria.contracts.character;

import java.util.Map;

/**
 * Expected spell-derived values for a character verification run.
 */
public record CharacterSpellStats(
        Integer concentrationCheck,
        Integer casterLevelCheckSR,
        Integer casterLevelCheckDispel,
        Integer spellResistance,
        Map<Integer, Integer> spellDCs
) {
}