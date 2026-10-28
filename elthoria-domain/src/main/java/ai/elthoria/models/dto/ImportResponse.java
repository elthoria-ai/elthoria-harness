package ai.elthoria.models.dto;

import java.util.List;

public class ImportResponse {
    private final RPGCharacterDTO character;
    private final List<String> warnings;
    private final List<String> errors;
    private final String message;

    public ImportResponse(RPGCharacterDTO character, List<String> warnings,
                        List<String> errors, String message) {
        this.character = character;
        this.warnings = warnings;
        this.errors = errors;
        this.message = message;
    }

    public RPGCharacterDTO getCharacter() { return character; }
    public List<String> getWarnings() { return warnings; }
    public List<String> getErrors() { return errors; }
    public String getMessage() { return message; }
}