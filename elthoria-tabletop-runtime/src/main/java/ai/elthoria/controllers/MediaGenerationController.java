package ai.elthoria.controllers;

import ai.elthoria.application.port.MediaGenerationPort;
import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Provider-neutral media generation and discovery surface for Studio and integrations.
 */
@RestController
@RequestMapping("/api/media")
@CrossOrigin(origins = "*")
public class MediaGenerationController {

    @Autowired
    private MediaGenerationPort mediaGenerationService;

    @GetMapping("/providers")
    public ResponseEntity<List<String>> providers() {
        return ResponseEntity.ok(mediaGenerationService.providerIds());
    }

    @PostMapping("/generate")
    public ResponseEntity<MediaGenerationResult> generate(@RequestBody MediaGenerationRequest request) {
        // Generation failures are represented by the typed result so Play can
        // fall back without treating an optional media cue as a failed scene.
        return ResponseEntity.ok(mediaGenerationService.generate(request));
    }
}
