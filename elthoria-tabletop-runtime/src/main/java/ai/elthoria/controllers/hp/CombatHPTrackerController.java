package ai.elthoria.controllers.hp;

import lombok.RequiredArgsConstructor;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;
import ai.elthoria.models.dto.hp.CombatantHPDTO;
import ai.elthoria.services.NPCEncounterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Campaign-scoped HP tracking for encounter entries. Every endpoint takes a
 * {@code gameId} request parameter: a scoped request never mutates a foreign
 * or legacy row, and a legacy request never touches a campaign-owned row.
 */
@RestController
@RequestMapping("/api/hp-tracker")
@RequiredArgsConstructor
public class CombatHPTrackerController {
    private final NPCEncounterService encounterService;

    @PostMapping("/initialize/{encounterEntryId}")
    public ResponseEntity<NPCEncounterEntryDTO> initializeHP(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long encounterEntryId) {
        return ResponseEntity.ok(encounterService.initializeEntryHP(gameId, encounterEntryId));
    }

    @PostMapping("/initialize/encounter/{encounterId}")
    public ResponseEntity<List<NPCEncounterEntryDTO>> initializeEncounterHP(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long encounterId) {
        return ResponseEntity.ok(encounterService.initializeEncounterHP(gameId, encounterId));
    }

    @GetMapping("/state/{encounterEntryId}")
    public ResponseEntity<NPCEncounterEntryDTO> getHPState(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long encounterEntryId) {
        return ResponseEntity.ok(encounterService.initializeEntryHP(gameId, encounterEntryId));
    }

    @PostMapping("/combatant/{entryId}")
    public ResponseEntity<NPCEncounterEntryDTO> updateCombatantHP(
            @RequestParam(required = false) Long gameId,
            @PathVariable Long entryId,
            @RequestBody CombatantHPDTO updates) {
        return ResponseEntity.ok(encounterService.updateEntryHP(gameId, entryId, updates));
    }
}