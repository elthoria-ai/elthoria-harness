package ai.elthoria.controllers;

import ai.elthoria.models.dto.SpellSlotUsageDTO;
import lombok.RequiredArgsConstructor;
import ai.elthoria.services.SpellSlotUsageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/spell-slot-usage")
@RequiredArgsConstructor
public class SpellSlotUsageController {
    private final SpellSlotUsageService spellSlotUsageService;

    @GetMapping("/{characterId}/{spellBookId}")
    public ResponseEntity<SpellSlotUsageDTO> getUsage(
            @PathVariable Long characterId,
            @PathVariable Long spellBookId) {
        return ResponseEntity.ok(spellSlotUsageService.getUsage(characterId, spellBookId));
    }

    @PostMapping
    public ResponseEntity<SpellSlotUsageDTO> saveUsage(@RequestBody SpellSlotUsageDTO usageDTO) {
        return ResponseEntity.ok(spellSlotUsageService.saveUsage(usageDTO));
    }

    @PostMapping("/{characterId}/{spellBookId}/reset")
    public ResponseEntity<SpellSlotUsageDTO> resetUsage(
            @PathVariable Long characterId,
            @PathVariable Long spellBookId) {
        return ResponseEntity.ok(spellSlotUsageService.resetUsage(characterId, spellBookId));
    }
}