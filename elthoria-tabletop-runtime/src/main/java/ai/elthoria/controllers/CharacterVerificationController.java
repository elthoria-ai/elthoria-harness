package ai.elthoria.controllers;

import ai.elthoria.application.port.CharacterVerificationPort;
import ai.elthoria.contracts.character.CharacterComparisonResult;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import org.slf4j.Logger; // Added for logging
import org.slf4j.LoggerFactory; // Added for logging
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/verification") // Base path for verification endpoints
public class CharacterVerificationController {

    private static final Logger log = LoggerFactory.getLogger(CharacterVerificationController.class); // Added logger

    @Autowired
    private CharacterVerificationPort verificationService;

    @PostMapping("/character")
    public ResponseEntity<CharacterVerificationResult> verifyCharacterStats(
            @RequestBody CharacterVerificationState verificationRequest) {
        log.info("Received verification request for identifier: {}", verificationRequest.characterIdentifier()); // Added logging
        try {
            CharacterVerificationResult result = verificationService.verify(verificationRequest);
            log.info("Verification successful for identifier: {}", verificationRequest.characterIdentifier()); // Added logging
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Verification failed for identifier: {}", verificationRequest.characterIdentifier(), e); // Log the exception properly
            CharacterVerificationResult errorResult = new CharacterVerificationResult(
                    false,
                    verificationRequest.characterIdentifier(),
                    "Verification failed due to server error.",
                    List.of(new CharacterComparisonResult(
                            "Internal Error", false, "N/A", "N/A",
                            "An internal server error occurred. Check logs.")));
            return ResponseEntity.internalServerError().body(errorResult);
        }
    }
}