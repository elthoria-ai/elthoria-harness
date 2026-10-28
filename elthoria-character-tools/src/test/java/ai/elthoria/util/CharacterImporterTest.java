package ai.elthoria.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterImporterTest {

    private final CharacterImporter importer = new CharacterImporter();

    @Test
    void reportsMissingCharacterSheetTable() {
        CharacterImporter.ImportResult result = importer.importCharacter(
                "<html><body><p>not a character sheet</p></body></html>");

        assertNull(result.getCharacter());
        assertTrue(result.getWarnings().isEmpty());
        assertEquals(List.of("Could not find character sheet table"), result.getErrors());
    }

    @Test
    void collectsAllMissingRequiredInputs() {
        CharacterImporter.ImportResult result = importer.importCharacter(
                "<table class=\"waffle\"><tbody></tbody></table>");

        assertNull(result.getCharacter());
        assertEquals(11, result.getErrors().size());
        assertTrue(result.getErrors().contains("Character name is required"));
        assertTrue(result.getErrors().contains("Character level is required"));
        assertTrue(result.getErrors().contains("Character class is required"));
        assertTrue(result.getErrors().contains("STR score is required"));
        assertTrue(result.getErrors().contains("DEX score is required"));
        assertTrue(result.getErrors().contains("CON score is required"));
        assertTrue(result.getErrors().contains("INT score is required"));
        assertTrue(result.getErrors().contains("WIS score is required"));
        assertTrue(result.getErrors().contains("CHA score is required"));
        assertTrue(result.getErrors().contains("Base HP is required"));
        assertTrue(result.getErrors().contains("Character size is required"));
    }

    @Test
    void importsTheSmallestViableCharacterSheet() {
        CharacterImporter.ImportResult result = importer.importCharacter(minimalCharacterSheet());

        assertTrue(result.getErrors().isEmpty());
        assertEquals("Test Character", result.getCharacter().getName());
        assertTrue(result.getCharacter().getStatBlock() != null);
    }

    private static String minimalCharacterSheet() {
        return String.join("\n",
                "<table class=\"waffle\">",
                "  <tbody>",
                "    <tr><td>Test Character</td><td>Level</td><td>1</td><td>Fighter</td></tr>",
                "    <tr><td></td><td>Base HP</td><td>10</td></tr>",
                "    <tr><td></td><td>Size</td><td>M</td></tr>",
                "    <tr><td></td><td>STR</td><td></td><td>10</td></tr>",
                "    <tr><td></td><td>DEX</td><td></td><td>12</td></tr>",
                "    <tr><td></td><td>CON</td><td></td><td>10</td></tr>",
                "    <tr><td></td><td>INT</td><td></td><td>10</td></tr>",
                "    <tr><td></td><td>WIS</td><td></td><td>10</td></tr>",
                "    <tr><td></td><td>CHA</td><td></td><td>10</td></tr>",
                "  </tbody>",
                "</table>");
    }
}
