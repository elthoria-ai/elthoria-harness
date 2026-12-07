package ai.elthoria.controllers;

import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.services.CharacterImportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for importing characters between games.
 *
 * This is separate from CharacterImportController (which handles file imports)
 * and focuses on copying characters from one game to another within the same
 * database/application instance.
 *
 * Provides endpoints for:
 * - Listing characters available for import from other games
 * - Getting character details for preview
 * - Importing (cloning) a character to a different game
 */
@RestController
@RequestMapping("/api/game-character-import")
@CrossOrigin(origins = "*")
@Slf4j
public class GameCharacterImportController {

    @Autowired
    private CharacterImportService characterImportService;

    /**
     * Get list of characters that can be imported to the specified game.
     * Returns characters from other games (excludes characters already in the target game).
     *
     * @param excludeGameId The game ID to exclude (current game)
     * @return List of character summaries that can be imported
     */
    @GetMapping("/available")
    public ResponseEntity<List<RPGCharacterDTO>> getAvailableCharacters(
            @RequestParam Long excludeGameId) {
        log.info("Getting available characters for import (excluding game ID: {})", excludeGameId);
        List<RPGCharacterDTO> characters = characterImportService.getImportableCharacters(excludeGameId);
        return ResponseEntity.ok(characters);
    }

    /**
     * Get detailed summary of a specific character for import preview.
     *
     * @param characterId The ID of the character to preview
     * @return Full character details
     */
    @GetMapping("/{characterId}/preview")
    public ResponseEntity<RPGCharacterDTO> getCharacterPreview(@PathVariable Long characterId) {
        log.info("Getting character preview for import (character ID: {})", characterId);
        RPGCharacterDTO character = characterImportService.getCharacterSummary(characterId);
        return ResponseEntity.ok(character);
    }

    /**
     * Import a character from one game to another.
     *
     * Creates a deep clone of the character in the target game with:
     * - New ID and "(Imported)" suffix on name
     * - References to the same global mechanics
     * - Deep-cloned character-specific data
     *
     * @param characterId The ID of the character to import
     * @param targetGameId The ID of the game to import into
     * @return The newly created character
     */
    @PostMapping("/{characterId}/to/{targetGameId}")
    public ResponseEntity<RPGCharacterDTO> importCharacter(
            @PathVariable Long characterId,
            @PathVariable Long targetGameId) {
        log.info("Importing character ID {} to game ID {}", characterId, targetGameId);

        try {
            RPGCharacter imported = characterImportService.importCharacter(characterId, targetGameId);
            RPGCharacterDTO dto = imported.mapToDTO(true);
            log.info("Successfully imported character '{}' (ID: {})", imported.getName(), imported.getId());
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            log.error("Failed to import character: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
