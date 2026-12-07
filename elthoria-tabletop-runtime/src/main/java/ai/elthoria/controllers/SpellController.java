package ai.elthoria.controllers;

import ai.elthoria.models.Spell;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.services.SpellService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/spells")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class SpellController {
    private final SpellService spellService;

    @Autowired
    public SpellController(SpellService spellService) {
        this.spellService = spellService;
    }

    @GetMapping
    public ResponseEntity<List<SpellDTO>> getAllSpells() {
        List<SpellDTO> spells = spellService.getAllSpells().stream()
                .map(input -> input.mapToDTO(true))
                .collect(Collectors.toList());
        return ResponseEntity.ok(spells);
    }

    /**
     * Get spells for a specific game with pagination and optional search
     */
    @GetMapping("/game/{gameId}/paginated")
    public ResponseEntity<Page<SpellDTO>> getSpellsPaginated(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false, defaultValue = "") String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        Page<Spell> spellPage = spellService.getSpellsPaginated(gameId, search, pageable);
        Page<SpellDTO> dtoPage = spellPage.map(spell -> spell.mapToDTO(true));
        return ResponseEntity.ok(dtoPage);
    }

    /**
     * Get all spells for a specific game (non-paginated, for smaller datasets)
     */
    @GetMapping("/game/{gameId}")
    public ResponseEntity<List<SpellDTO>> getSpellsByGame(@PathVariable Long gameId) {
        List<SpellDTO> spells = spellService.getAllSpellsByGameId(gameId).stream()
                .map(spell -> spell.mapToDTO(true))
                .collect(Collectors.toList());
        return ResponseEntity.ok(spells);
    }

    /**
     * Get all spells available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching spells that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<SpellDTO>> getSpellsAvailableForGame(@PathVariable Long gameId) {
        List<SpellDTO> spells = spellService.getAllSpellsAvailableForGame(gameId).stream()
                .map(spell -> spell.mapToDTO(true))
                .collect(Collectors.toList());
        return ResponseEntity.ok(spells);
    }

    /**
     * Get spells available for a game (global + game-specific) with pagination
     */
    @GetMapping("/available/{gameId}/paginated")
    public ResponseEntity<Page<SpellDTO>> getSpellsAvailableForGamePaginated(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false, defaultValue = "") String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        Page<Spell> spellPage = spellService.getSpellsAvailableForGamePaginated(gameId, search, pageable);
        Page<SpellDTO> dtoPage = spellPage.map(spell -> spell.mapToDTO(true));
        return ResponseEntity.ok(dtoPage);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SpellDTO> getSpellById(@PathVariable Long id) {
        Optional<Spell> spell = spellService.getSpellById(id);
        return spell.map(s -> ResponseEntity.ok(s.mapToDTO()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SpellDTO> createSpell(@RequestBody SpellDTO spellDTO) {
        // Use the new method that properly handles class resolution
        Spell createdSpell = spellService.createSpellFromDTO(spellDTO);
        return ResponseEntity.ok(createdSpell.mapToDTO());
    }

    @PutMapping("/{id}")
    public ResponseEntity<SpellDTO> updateSpell(@PathVariable Long id, @RequestBody SpellDTO spellDTO) {
        Optional<Spell> optionalSpell = spellService.getSpellById(id);
        if (optionalSpell.isPresent()) {
            // Use the new method that properly handles class resolution
            Spell updatedSpell = spellService.updateSpellFromDTO(id, spellDTO);
            return ResponseEntity.ok(updatedSpell.mapToDTO());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSpell(@PathVariable Long id) {
        spellService.deleteSpell(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<SpellDTO>> getSpellsByCharacter(@PathVariable Long characterId) {
        List<SpellDTO> spells = spellService.getSpellsByCharacterId(characterId).stream()
                .map(spell -> spell.mapToDTO(true))
                .collect(Collectors.toList());
        return ResponseEntity.ok(spells);
    }
}