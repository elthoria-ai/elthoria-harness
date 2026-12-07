package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.dto.ResourcePoolUsageDTO;
import ai.elthoria.services.ResourcePoolUsageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resource-pool-usage")
@RequiredArgsConstructor
@Slf4j
public class ResourcePoolUsageController {
    private final ResourcePoolUsageService resourcePoolUsageService;

    @GetMapping("/{characterId}/{resourcePoolId}")
    public ResponseEntity<ResourcePoolUsageDTO> getUsage(
            @PathVariable Long characterId,
            @PathVariable Long resourcePoolId) {
        log.info("GET request for usage - character: {}, resource pool: {}", characterId, resourcePoolId);
        ResourcePoolUsageDTO usage = resourcePoolUsageService.getUsage(characterId, resourcePoolId);
        return ResponseEntity.ok(usage);
    }

    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<ResourcePoolUsageDTO>> getUsagesByCharacterId(
            @PathVariable Long characterId) {
        log.info("GET request for all usages by character: {}", characterId);
        List<ResourcePoolUsageDTO> usages = resourcePoolUsageService.getUsagesByCharacterId(characterId);
        return ResponseEntity.ok(usages);
    }

    @PostMapping
    public ResponseEntity<ResourcePoolUsageDTO> saveUsage(@RequestBody ResourcePoolUsageDTO usageDTO) {
        log.info("POST request to save usage: {}", usageDTO);
        
        // Log important details to help diagnose issues
        if (usageDTO != null) {
            log.info("Usage details - id: {}, character: {}, resourcePool: {}, usedPoints size: {}",
                usageDTO.getId(),
                (usageDTO.getCharacter() != null ? usageDTO.getCharacter().getId() : "null"),
                (usageDTO.getResourcePool() != null ? usageDTO.getResourcePool().getId() : "null"),
                (usageDTO.getUsedPoints() != null ? usageDTO.getUsedPoints().size() : "null")
            );
        } else {
            log.warn("POST request received a null usageDTO");
        }
        
        ResourcePoolUsageDTO savedUsage = resourcePoolUsageService.saveUsage(usageDTO);
        log.info("Successfully saved usage with id: {}", savedUsage.getId());
        return ResponseEntity.ok(savedUsage);
    }

    @PostMapping("/{characterId}/{resourcePoolId}/reset")
    public ResponseEntity<ResourcePoolUsageDTO> resetUsage(
            @PathVariable Long characterId,
            @PathVariable Long resourcePoolId) {
        log.info("POST request to reset usage - character: {}, resource pool: {}", characterId, resourcePoolId);
        ResourcePoolUsageDTO resetUsage = resourcePoolUsageService.resetUsage(characterId, resourcePoolId);
        return ResponseEntity.ok(resetUsage);
    }

    @PostMapping("/character/{characterId}/reset-all")
    public ResponseEntity<List<ResourcePoolUsageDTO>> resetAllUsagesByCharacterId(
            @PathVariable Long characterId) {
        log.info("POST request to reset all usages for character: {}", characterId);
        List<ResourcePoolUsageDTO> resetUsages = resourcePoolUsageService.resetAllUsagesByCharacterId(characterId);
        return ResponseEntity.ok(resetUsages);
    }
}
