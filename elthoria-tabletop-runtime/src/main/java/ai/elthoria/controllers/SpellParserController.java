package ai.elthoria.controllers;

import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.contenttooling.SpellTextParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/spells")
public class SpellParserController {

    private final SpellTextParser spellTextParser;

    @Autowired
    public SpellParserController(SpellTextParser spellTextParser) {
        this.spellTextParser = spellTextParser;
    }

    @PostMapping("/parse")
    public ResponseEntity<SpellDTO> parseSpellText(@RequestBody SpellTextRequest request) {
        try {
            SpellDTO parsedSpell = spellTextParser.parseSpellText(request.getSpellText());
            return ResponseEntity.ok(parsedSpell);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    public static class SpellTextRequest {
        private String spellText;

        public String getSpellText() {
            return spellText;
        }

        public void setSpellText(String spellText) {
            this.spellText = spellText;
        }
    }
}
