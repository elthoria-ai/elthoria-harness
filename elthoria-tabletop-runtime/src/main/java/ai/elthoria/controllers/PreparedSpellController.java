package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import ai.elthoria.models.dto.PreparedSpellDTO;
import ai.elthoria.services.PreparedSpellService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/prepared-spells")
@RequiredArgsConstructor
public class PreparedSpellController {
    private final PreparedSpellService preparedSpellService;

    @GetMapping("/{characterId}/{spellBookId}")
    public ResponseEntity<List<PreparedSpellDTO>> getPreparedSpells(
            @PathVariable long characterId,
            @PathVariable long spellBookId) {
        return ResponseEntity.ok(preparedSpellService.getPreparedSpells(characterId, spellBookId));
    }

    @PostMapping
    public ResponseEntity<PreparedSpellDTO> prepareSpell(@RequestBody PreparedSpellDTO preparedSpellDTO) {
        return ResponseEntity.ok(preparedSpellService.prepareSpell(preparedSpellDTO));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<PreparedSpellDTO> updatePreparedSpell(
            @PathVariable long id, 
            @RequestBody PreparedSpellDTO preparedSpellDTO) {
        preparedSpellDTO.setId(id); // Ensure the ID in the path is used
        return ResponseEntity.ok(preparedSpellService.updatePreparedSpell(preparedSpellDTO));
    }

    @PostMapping("/{characterId}/{spellBookId}/reset")
    public ResponseEntity<Void> resetPreparedSpells(
            @PathVariable long characterId,
            @PathVariable long spellBookId) {
        preparedSpellService.resetPreparedSpells(characterId, spellBookId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> unprepareSpell(@PathVariable long id) {
        preparedSpellService.unprepareSpell(id);
        return ResponseEntity.ok().build();
    }
    
    // New endpoints for prepared casters
    
    @PostMapping("/{id}/use")
    public ResponseEntity<PreparedSpellDTO> useSpell(@PathVariable long id) {
        return ResponseEntity.ok(preparedSpellService.useSpell(id));
    }
    
    @PostMapping("/{characterId}/{spellBookId}/reset-usage")
    public ResponseEntity<Void> resetSpellUsage(
            @PathVariable long characterId,
            @PathVariable long spellBookId) {
        preparedSpellService.resetSpellUsage(characterId, spellBookId);
        return ResponseEntity.ok().build();
    }
}