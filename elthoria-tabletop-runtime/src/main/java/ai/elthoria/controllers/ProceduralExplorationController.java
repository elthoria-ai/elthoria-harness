package ai.elthoria.controllers;

import ai.elthoria.models.dto.ProceduralExplorationRequest;
import ai.elthoria.models.dto.ProceduralExplorationResponse;
import ai.elthoria.services.ProceduralExplorationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for procedural exploration generation.
 * Provides AI-free encounter generation using GridGenerator, NPC database, and table roller.
 */
@RestController
@RequestMapping("/api/procedural-exploration")
public class ProceduralExplorationController {

    @Autowired
    private ProceduralExplorationService proceduralExplorationService;

    /**
     * Generate a complete procedural encounter.
     */
    @PostMapping("/generate")
    public ResponseEntity<ProceduralExplorationResponse> generate(@RequestBody ProceduralExplorationRequest request) {
        ProceduralExplorationResponse response = proceduralExplorationService.generateEncounter(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Quick preview - generates suggestions without full grid generation.
     */
    @PostMapping("/preview")
    public ResponseEntity<ProceduralExplorationResponse> preview(@RequestBody ProceduralExplorationRequest request) {
        // Force suggestions mode for preview
        request.setGenerationMode("suggestions");
        ProceduralExplorationResponse response = proceduralExplorationService.generateEncounter(request);
        return ResponseEntity.ok(response);
    }
}
