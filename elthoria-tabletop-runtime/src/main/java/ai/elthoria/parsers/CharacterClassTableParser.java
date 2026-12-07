package ai.elthoria.parsers;

import ai.elthoria.models.RPGClass;

public interface CharacterClassTableParser {
    RPGClass parseClassTable(String htmlContent);
}