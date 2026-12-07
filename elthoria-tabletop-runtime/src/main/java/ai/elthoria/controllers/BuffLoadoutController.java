package ai.elthoria.controllers;

import ai.elthoria.models.BuffLoadout;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.dto.BuffLoadoutDTO;
import ai.elthoria.models.dto.CharacterBuffDTO;
import ai.elthoria.services.BuffLoadoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST controller for buff loadout operations.
 * Buff loadouts are saved configurations of buffs that can be quickly applied to characters.
 */
@RestController
@RequestMapping("/api/buff-loadouts")
@CrossOrigin(origins = "*")
public class BuffLoadoutController {

    private final BuffLoadoutService buffLoadoutService;

    @Autowired
    public BuffLoadoutController(BuffLoadoutService buffLoadoutService) {
        this.buffLoadoutService = buffLoadoutService;
    }

    /**
     * Get all loadouts for a game
     */
    @GetMapping
    public ResponseEntity<List<BuffLoadoutDTO>> getLoadouts(@RequestParam Long gameId) {
        List<BuffLoadoutDTO> loadouts = buffLoadoutService.getLoadoutDTOsByGame(gameId);
        return ResponseEntity.ok(loadouts);
    }

    /**
     * Get a single loadout by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<BuffLoadoutDTO> getLoadout(@PathVariable Long id) {
        return buffLoadoutService.getLoadoutDTOById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new loadout
     */
    @PostMapping
    public ResponseEntity<BuffLoadoutDTO> createLoadout(@RequestBody BuffLoadoutDTO dto) {
        try {
            BuffLoadout created = buffLoadoutService.createLoadout(dto);
            return ResponseEntity.ok(BuffLoadoutDTO.fromEntity(created));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Update an existing loadout
     */
    @PutMapping("/{id}")
    public ResponseEntity<BuffLoadoutDTO> updateLoadout(
            @PathVariable Long id,
            @RequestBody BuffLoadoutDTO dto) {
        try {
            BuffLoadout updated = buffLoadoutService.updateLoadout(id, dto);
            return ResponseEntity.ok(BuffLoadoutDTO.fromEntity(updated));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Delete a loadout
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLoadout(@PathVariable Long id) {
        try {
            buffLoadoutService.deleteLoadout(id);
            return ResponseEntity.ok().build();
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Apply a loadout to a single character.
     * Enables all buffs in the loadout for the character.
     */
    @PostMapping("/{id}/apply/{characterId}")
    public ResponseEntity<List<CharacterBuffDTO>> applyToCharacter(
            @PathVariable Long id,
            @PathVariable Long characterId) {
        try {
            List<CharacterBuff> applied = buffLoadoutService.applyLoadoutToCharacter(id, characterId);
            List<CharacterBuffDTO> dtos = applied.stream()
                    .map(CharacterBuff::mapToDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Apply a loadout to multiple characters (party).
     */
    @PostMapping("/{id}/apply-to-party")
    public ResponseEntity<List<CharacterBuffDTO>> applyToParty(
            @PathVariable Long id,
            @RequestBody ApplyToPartyRequest request) {
        try {
            List<CharacterBuff> applied = buffLoadoutService.applyLoadoutToCharacters(id, request.characterIds);
            List<CharacterBuffDTO> dtos = applied.stream()
                    .map(CharacterBuff::mapToDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Create a loadout from a character's currently active buffs.
     */
    @PostMapping("/from-character/{characterId}")
    public ResponseEntity<BuffLoadoutDTO> createFromCharacter(
            @PathVariable Long characterId,
            @RequestBody CreateFromCharacterRequest request) {
        try {
            BuffLoadout created = buffLoadoutService.createFromCharacterActiveBuffs(
                    characterId,
                    request.name,
                    request.description,
                    request.gameId
            );
            return ResponseEntity.ok(BuffLoadoutDTO.fromEntity(created));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Check if a loadout name already exists for a game
     */
    @GetMapping("/check-name")
    public ResponseEntity<NameCheckResponse> checkName(
            @RequestParam String name,
            @RequestParam Long gameId) {
        boolean exists = buffLoadoutService.loadoutNameExists(name, gameId);
        return ResponseEntity.ok(new NameCheckResponse(exists));
    }

    // Request/Response DTOs

    public static class ApplyToPartyRequest {
        public List<Long> characterIds;
    }

    public static class CreateFromCharacterRequest {
        public String name;
        public String description;
        public Long gameId;
    }

    public static class NameCheckResponse {
        public final boolean exists;

        public NameCheckResponse(boolean exists) {
            this.exists = exists;
        }
    }
}
