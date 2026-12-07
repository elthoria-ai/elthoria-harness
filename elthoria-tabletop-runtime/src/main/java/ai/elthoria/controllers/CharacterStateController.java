package ai.elthoria.controllers; // Or a suitable package

import ai.elthoria.application.port.CharacterStatePort;
import ai.elthoria.contracts.character.CharacterVerificationState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/character-state") // Or /api/v1/characters/{id}/verification-state
public class CharacterStateController {

    private static final Logger log = LoggerFactory.getLogger(CharacterStateController.class);

    @Autowired
    private CharacterStatePort characterStateService;

    @GetMapping("/{characterId}/current-verification-request")
    public ResponseEntity<?> getCurrentStateForVerification(@PathVariable Long characterId) {
        log.info("Received request to generate verification state for character ID: {}", characterId);
        try {
            CharacterVerificationState state = characterStateService.current(characterId);
            return ResponseEntity.ok(state);
        } catch (RuntimeException e) { // Catch specific exceptions if needed
            log.error("Error generating verification state for character ID {}: {}", characterId, e.getMessage());
            // Return a more informative error response
            return ResponseEntity.status(404).body(e.getMessage()); // Or a generic error DTO
        } catch (Exception e) {
            log.error("Unexpected error generating verification state for character ID {}", characterId, e);
            return ResponseEntity.internalServerError().body("An unexpected error occurred.");
        }
    }
}