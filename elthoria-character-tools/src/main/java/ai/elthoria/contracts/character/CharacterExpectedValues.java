package ai.elthoria.contracts.character;

import java.util.List;
import java.util.Map;

/**
 * Expected derived values for a character verification run.
 */
public record CharacterExpectedValues(
        Map<String, Integer> abilityScores,
        Map<String, Integer> abilityModifiers,
        Integer hp,
        CharacterArmorClass armorClass,
        CharacterSaves saves,
        Integer initiative,
        Integer speed,
        Integer cmb,
        Integer cmd,
        List<CharacterExpectedAttack> attacks,
        CharacterSpellStats spellStats,
        Map<String, Integer> skills
) {
}