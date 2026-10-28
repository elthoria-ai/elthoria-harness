package ai.elthoria.contenttooling;

import ai.elthoria.models.ComponentType;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.spells.SpellSchool;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParserNormalizationTest {
    @Test
    void sanitizerAndCategoryNormalizationRetainExpectedSemantics() {
        StringFieldSanitizer sanitizer = new StringFieldSanitizer();

        assertEquals("+123", sanitizer.extractLeadingNumber("+123 text"));
        assertEquals(7, sanitizer.parseIntSafe(" 7 "));
        assertEquals(255, sanitizer.truncate("x".repeat(300)).length());

        ParsedCategory parsed = CategoryConverter.parseCategory("Second swords").orElseThrow();
        assertEquals("swords", parsed.getBaseName());
        assertEquals(2, parsed.getNumber());

        assertEquals(Map.of("swords", 4, "plain", 3),
                CategoryConverter.convertMap(Map.of("Second swords", 2, "plain", 3)));
    }

    @Test
    void spellTextParserParsesRepresentativeSectionsInMemory() {
        String text = String.join("\n\n",
                "Fireball\nSchool evocation; Level sorcerer/wizard 3",
                "CASTING\nCasting Time 1 standard action\nComponents V, S, M a tiny ball",
                "EFFECT\nRange long\nArea 20-ft.-radius spread\nEffect flames\nDuration instantaneous\nSaving Throw Reflex half\nSpell Resistance yes",
                "DESCRIPTION\nA bright sphere explodes.");

        SpellDTO spell = new SpellTextParser().parseSpellText(text);

        assertEquals("Fireball", spell.getName());
        assertEquals(SpellSchool.EVOCATION, spell.getSchool());
        assertTrue(spell.getLevels().stream().anyMatch(level -> level.getLevel() == 3));
        assertTrue(spell.getComponents().stream().anyMatch(component -> component.getType() == ComponentType.MATERIAL));
        assertEquals("long", spell.getRange());
        assertEquals("A bright sphere explodes.", spell.getDescription());
    }
}
